package com.autocare360.dto;

import com.autocare360.enums.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class CoreDtos {

    private CoreDtos() {}

    public record VehicleRequest(
            @NotBlank @Size(min = 4, max = 30) String registrationNumber,
            @NotNull VehicleType vehicleType,
            @NotBlank @Size(max = 80) String manufacturer,
            @NotBlank @Size(max = 80) String model,
            @NotNull @Min(1950) @Max(2030) Integer manufacturingYear,
            @NotNull FuelType fuelType,
            @NotNull TransmissionType transmissionType,
            @NotBlank @Size(max = 40) String color,
            @NotNull @Min(0) Integer odometerReading,
            @Size(max = 40) String vin,
            LocalDate lastServiceDate,
            @Size(max = 500) String imageUrl
    ) {}

    public record VehicleResponse(
            Long id,
            Long ownerId,
            String ownerName,
            String ownerEmail,
            String registrationNumber,
            VehicleType vehicleType,
            String manufacturer,
            String model,
            int manufacturingYear,
            FuelType fuelType,
            TransmissionType transmissionType,
            String color,
            int odometerReading,
            String vin,
            LocalDate lastServiceDate,
            String imageUrl,
            boolean archived,
            Instant createdAt
    ) {}

    public record ServiceTypeRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @NotNull @Min(15) @Max(1440) Integer estimatedDurationMinutes,
            @NotNull @DecimalMin("0.00") BigDecimal basePrice,
            @NotNull @Min(7) @Max(730) Integer defaultIntervalDays,
            @NotNull @Min(500) @Max(100000) Integer defaultIntervalKm,
            @DecimalMin("0.00") @DecimalMax("50.00") BigDecimal taxRate,
            MechanicSpecialization recommendedSpecialization
    ) {}

    public record ServiceTypeResponse(
            Long id,
            String name,
            String description,
            int estimatedDurationMinutes,
            BigDecimal basePrice,
            int defaultIntervalDays,
            int defaultIntervalKm,
            BigDecimal taxRate,
            MechanicSpecialization recommendedSpecialization,
            boolean active
    ) {}

    public record AvailableSlotResponse(
            Long id,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            int maxCapacity,
            int bookedCount,
            int remainingCapacity,
            boolean available
    ) {}

    public record CreateAppointmentRequest(
            @NotNull Long vehicleId,
            @NotNull Long serviceTypeId,
            @NotNull LocalDate appointmentDate,
            @NotNull LocalTime startTime,
            @Size(max = 1000) String issueDescription,
            @Size(max = 500) String additionalRequirements
    ) {}

    public record RescheduleAppointmentRequest(
            @NotNull LocalDate appointmentDate,
            @NotNull LocalTime startTime,
            @Size(max = 500) String remarks
    ) {}

    public record AppointmentDecisionRequest(
            @Size(max = 500) String remarks
    ) {}

    public record CheckInRequest(
            @NotNull @Min(0) Integer currentMileage,
            @Size(max = 500) String vehicleCondition,
            @Size(max = 500) String remarks
    ) {}

    public record AppointmentResponse(
            Long id,
            String bookingReference,
            Long customerId,
            String customerName,
            String customerEmail,
            String customerMobile,
            Long vehicleId,
            String vehicleRegistration,
            String vehicleLabel,
            Long serviceTypeId,
            String serviceTypeName,
            BigDecimal serviceBasePrice,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            AppointmentStatus status,
            String issueDescription,
            String additionalRequirements,
            String advisorRemarks,
            String rejectionReason,
            Instant checkedInAt,
            Integer checkInMileage,
            String vehicleCondition,
            Long serviceRequestId,
            Instant createdAt
    ) {}

    public record UpdateStatusRequest(@NotNull Boolean active) {}
}
