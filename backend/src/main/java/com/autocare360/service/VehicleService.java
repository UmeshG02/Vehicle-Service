package com.autocare360.service;

import com.autocare360.dto.CoreDtos.VehicleRequest;
import com.autocare360.dto.CoreDtos.VehicleResponse;
import com.autocare360.dto.PageResponse;
import com.autocare360.dto.ServiceDtos.ServiceHistoryEntryResponse;
import com.autocare360.entity.*;
import com.autocare360.enums.Role;
import com.autocare360.enums.VehicleType;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.*;
import com.autocare360.security.CustomUserDetails;
import com.autocare360.util.MoneyUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final PartsUsageRepository partsUsageRepository;
    private final InvoiceRepository invoiceRepository;
    private final DtoMapper mapper;

    public VehicleService(
            VehicleRepository vehicleRepository,
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            ServiceRequestRepository serviceRequestRepository,
            PartsUsageRepository partsUsageRepository,
            InvoiceRepository invoiceRepository,
            DtoMapper mapper
    ) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.partsUsageRepository = partsUsageRepository;
        this.invoiceRepository = invoiceRepository;
        this.mapper = mapper;
    }

    @Transactional
    public VehicleResponse createVehicle(CustomUserDetails user, VehicleRequest req) {
        String normalizedReg = MoneyUtil.normalizeRegistration(req.registrationNumber());
        if (normalizedReg.length() < 4) {
            throw new BadRequestException("Registration number is invalid.");
        }
        if (vehicleRepository.existsByRegistrationNumber(normalizedReg)) {
            throw new ConflictException("A vehicle with registration number " + normalizedReg + " is already registered.");
        }
        User owner = userRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Owner account not found."));

        Vehicle v = new Vehicle();
        v.setOwner(owner);
        applyRequest(v, req, normalizedReg);
        v = vehicleRepository.save(v);
        return mapper.toVehicleResponse(v);
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> listVehicles(CustomUserDetails user, VehicleType type,
                                                      String search, boolean includeArchived, Pageable pageable) {
        Long ownerFilter = user.getRole() == Role.CUSTOMER ? user.getId() : null;
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Vehicle> page = vehicleRepository.searchVehicles(ownerFilter, includeArchived, type, cleanSearch, pageable);
        return PageResponse.from(page.map(mapper::toVehicleResponse));
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicle(CustomUserDetails user, Long id) {
        Vehicle v = findAndAuthorize(user, id);
        return mapper.toVehicleResponse(v);
    }

    @Transactional
    public VehicleResponse updateVehicle(CustomUserDetails user, Long id, VehicleRequest req) {
        Vehicle v = findAndAuthorize(user, id);
        String normalizedReg = MoneyUtil.normalizeRegistration(req.registrationNumber());
        if (!v.getRegistrationNumber().equals(normalizedReg) && vehicleRepository.existsByRegistrationNumber(normalizedReg)) {
            throw new ConflictException("Another vehicle is already registered with number " + normalizedReg + ".");
        }
        if (req.odometerReading() < v.getOdometerReading() && user.getRole() == Role.CUSTOMER) {
            throw new BadRequestException("Odometer reading cannot be lower than the last recorded value ("
                    + v.getOdometerReading() + " km).");
        }
        applyRequest(v, req, normalizedReg);
        v = vehicleRepository.save(v);
        return mapper.toVehicleResponse(v);
    }

    @Transactional
    public void archiveOrDeleteVehicle(CustomUserDetails user, Long id) {
        Vehicle v = findAndAuthorize(user, id);
        boolean hasHistory = appointmentRepository.existsByVehicleId(id) || serviceRequestRepository.existsByVehicleId(id);
        if (hasHistory) {
            // Preserve relational integrity and digital service history via archival.
            v.setArchived(true);
            vehicleRepository.save(v);
        } else {
            vehicleRepository.delete(v);
        }
    }

    @Transactional(readOnly = true)
    public List<ServiceHistoryEntryResponse> getVehicleHistory(CustomUserDetails user, Long id) {
        findAndAuthorize(user, id);
        List<ServiceRequest> requests = serviceRequestRepository.findByVehicleIdOrderByCreatedAtDesc(id);
        return requests.stream().map(sr -> {
            Invoice inv = invoiceRepository.findByServiceRequestId(sr.getId()).orElse(null);
            List<String> parts = partsUsageRepository.findByServiceRequestIdOrderByCreatedAtAsc(sr.getId()).stream()
                    .filter(p -> p.getNetQuantity() > 0)
                    .map(p -> p.getSparePart().getName() + " (x" + p.getNetQuantity() + ")")
                    .toList();
            LocalDate date = sr.getActualCompletionTime() != null
                    ? sr.getActualCompletionTime().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
                    : sr.getCreatedAt().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate();
            BigDecimal cost = inv != null ? inv.getGrandTotal() : sr.getEstimatedTotalCost();
            return new ServiceHistoryEntryResponse(
                    sr.getId(), sr.getRequestNumber(), sr.getServiceType().getName(),
                    sr.getStatus(), sr.getCurrentMileage(),
                    sr.getMechanic() != null ? sr.getMechanic().getFullName() : "Unassigned",
                    sr.getFinalServiceNotes(), date, sr.getNextServiceDate(), sr.getNextServiceOdometer(),
                    cost, inv != null ? inv.getId() : null, inv != null ? inv.getInvoiceNumber() : null,
                    inv != null ? inv.getPaymentStatus() : null, parts
            );
        }).toList();
    }

    public Vehicle findAndAuthorize(CustomUserDetails user, Long id) {
        Vehicle v = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
        if (user.getRole() == Role.CUSTOMER && !v.getOwner().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to access this vehicle.");
        }
        return v;
    }

    private void applyRequest(Vehicle v, VehicleRequest req, String normalizedReg) {
        v.setRegistrationNumber(normalizedReg);
        v.setVehicleType(req.vehicleType());
        v.setManufacturer(req.manufacturer().trim());
        v.setModel(req.model().trim());
        v.setManufacturingYear(req.manufacturingYear());
        v.setFuelType(req.fuelType());
        v.setTransmissionType(req.transmissionType());
        v.setColor(req.color().trim());
        v.setOdometerReading(req.odometerReading());
        v.setVin(req.vin() != null && !req.vin().isBlank() ? req.vin().trim().toUpperCase() : null);
        v.setLastServiceDate(req.lastServiceDate());
        v.setImageUrl(req.imageUrl() != null && !req.imageUrl().isBlank() ? req.imageUrl().trim() : null);
    }
}
