package com.autocare360.service;

import com.autocare360.dto.ServiceDtos.MechanicResponse;
import com.autocare360.entity.MechanicProfile;
import com.autocare360.entity.ServiceRequest;
import com.autocare360.enums.MechanicSpecialization;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.MechanicProfileRepository;
import com.autocare360.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class MechanicService {

    private final MechanicProfileRepository profileRepository;
    private final ServiceRequestRepository srRepository;

    public MechanicService(MechanicProfileRepository profileRepository, ServiceRequestRepository srRepository) {
        this.profileRepository = profileRepository;
        this.srRepository = srRepository;
    }

    @Transactional(readOnly = true)
    public List<MechanicResponse> listMechanics(boolean onlyAvailable, Long forServiceRequestId) {
        MechanicSpecialization preferredSpec = null;
        if (forServiceRequestId != null) {
            preferredSpec = srRepository.findById(forServiceRequestId)
                    .map(ServiceRequest::getServiceType)
                    .map(st -> st.getRecommendedSpecialization())
                    .orElse(null);
        }
        final MechanicSpecialization targetSpec = preferredSpec;

        List<MechanicProfile> profiles = onlyAvailable
                ? profileRepository.findByAvailableTrue()
                : profileRepository.findAll();

        List<MechanicResponse> mapped = profiles.stream()
                .filter(p -> !onlyAvailable || p.getUser().isActive())
                .map(p -> {
                    long active = srRepository.countByMechanicIdAndStatusIn(
                            p.getUser().getId(), ServiceRequestService.ACTIVE_JOB_STATUSES);
                    boolean hasCapacity = p.isAvailable() && p.getUser().isActive() && active < p.getMaxActiveJobs();
                    boolean specMatch = targetSpec != null && p.getSpecialization() == targetSpec;
                    boolean recommended = hasCapacity && (targetSpec == null || specMatch || active == 0);
                    String reason = !p.getUser().isActive() ? "Account deactivated"
                            : !p.isAvailable() ? "Marked unavailable"
                            : active >= p.getMaxActiveJobs() ? "At max capacity"
                            : specMatch ? "Best match: specialization & capacity"
                            : "Available with open capacity";
                    return new MechanicResponse(
                            p.getId(), p.getUser().getId(), p.getUser().getFullName(),
                            p.getUser().getEmail(), p.getUser().getMobileNumber(),
                            p.getEmployeeId(), p.getSpecialization(), p.getExperienceYears(),
                            p.isAvailable(), p.getUser().isActive(), p.getMaxActiveJobs(),
                            active, recommended, reason
                    );
                })
                .sorted(Comparator
                        .comparing((MechanicResponse m) -> !m.recommended())
                        .thenComparing(m -> targetSpec != null && m.specialization() != targetSpec)
                        .thenComparingLong(MechanicResponse::activeJobCount)
                        .thenComparing(MechanicResponse::fullName))
                .toList();
        return mapped;
    }

    @Transactional(readOnly = true)
    public MechanicResponse getMechanic(Long id) {
        MechanicProfile p = profileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic not found."));
        long active = srRepository.countByMechanicIdAndStatusIn(
                p.getUser().getId(), ServiceRequestService.ACTIVE_JOB_STATUSES);
        return new MechanicResponse(
                p.getId(), p.getUser().getId(), p.getUser().getFullName(),
                p.getUser().getEmail(), p.getUser().getMobileNumber(),
                p.getEmployeeId(), p.getSpecialization(), p.getExperienceYears(),
                p.isAvailable(), p.getUser().isActive(), p.getMaxActiveJobs(),
                active, p.isAvailable() && active < p.getMaxActiveJobs(),
                p.isAvailable() ? "Available" : "Unavailable"
        );
    }

    @Transactional
    public MechanicResponse updateAvailability(Long mechanicProfileId, boolean available) {
        MechanicProfile p = profileRepository.findById(mechanicProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic profile not found."));
        p.setAvailable(available);
        profileRepository.save(p);
        return getMechanic(p.getId());
    }
}
