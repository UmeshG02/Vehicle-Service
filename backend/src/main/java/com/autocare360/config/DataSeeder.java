package com.autocare360.config;

import com.autocare360.entity.*;
import com.autocare360.enums.*;
import com.autocare360.repository.*;
import com.autocare360.util.MoneyUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Idempotent development-only seed runner.
 * Strictly disabled in production (autocare.seed.enabled=false).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final AppointmentSlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final ServiceRequestRepository srRepository;
    private final JobCardRepository jobCardRepository;
    private final ServiceEstimateRepository estimateRepository;
    private final ServiceTaskRepository taskRepository;
    private final SupplierRepository supplierRepository;
    private final SparePartRepository partRepository;
    private final PartsUsageRepository usageRepository;
    private final InventoryTransactionRepository invTxRepository;
    private final ServiceStatusHistoryRepository statusHistoryRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final MaintenanceReminderRepository reminderRepository;
    private final NotificationRepository notificationRepository;
    private final FeedbackRepository feedbackRepository;
    private final AuditLogRepository auditLogRepository;
    private final SystemSettingRepository settingRepository;

    public DataSeeder(
            AppProperties properties, PasswordEncoder passwordEncoder,
            UserRepository userRepository, MechanicProfileRepository mechanicProfileRepository,
            VehicleRepository vehicleRepository, ServiceTypeRepository serviceTypeRepository,
            AppointmentSlotRepository slotRepository, AppointmentRepository appointmentRepository,
            ServiceRequestRepository srRepository, JobCardRepository jobCardRepository,
            ServiceEstimateRepository estimateRepository, ServiceTaskRepository taskRepository,
            SupplierRepository supplierRepository, SparePartRepository partRepository,
            PartsUsageRepository usageRepository, InventoryTransactionRepository invTxRepository,
            ServiceStatusHistoryRepository statusHistoryRepository, InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository, MaintenanceReminderRepository reminderRepository,
            NotificationRepository notificationRepository, FeedbackRepository feedbackRepository,
            AuditLogRepository auditLogRepository, SystemSettingRepository settingRepository
    ) {
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.srRepository = srRepository;
        this.jobCardRepository = jobCardRepository;
        this.estimateRepository = estimateRepository;
        this.taskRepository = taskRepository;
        this.supplierRepository = supplierRepository;
        this.partRepository = partRepository;
        this.usageRepository = usageRepository;
        this.invTxRepository = invTxRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.reminderRepository = reminderRepository;
        this.notificationRepository = notificationRepository;
        this.feedbackRepository = feedbackRepository;
        this.auditLogRepository = auditLogRepository;
        this.settingRepository = settingRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!properties.getSeed().isEnabled()) {
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Database already seeded — skipping DataSeeder.");
            return;
        }
        String demoPw = properties.getSeed().getDemoPassword();
        if (demoPw == null || demoPw.isBlank()) {
            log.warn("AUTOCARE_DEMO_PASSWORD is empty — skipping dev seed data.");
            return;
        }

        String encodedPw = passwordEncoder.encode(demoPw);
        log.info("Seeding AutoCare360 development demonstration dataset...");

        // 1. System Settings
        seedSetting("service_center.name", properties.getServiceCenter().getName(), "Display name on invoices & UI");
        seedSetting("service_center.open_hour", "9", "Opening hour (24h format)");
        seedSetting("service_center.close_hour", "18", "Closing hour (24h format)");
        seedSetting("appointment.slot_capacity", "3", "Max simultaneous bookings per hour slot");
        seedSetting("billing.default_tax_rate", "18.00", "Default tax percentage when not overridden");
        seedSetting("reminders.lead_days", "7", "Days prior to due date for upcoming notifications");

        // 2. Users (1 Admin, 2 Advisors, 5 Mechanics, 10 Customers)
        User admin = createUser("Arjun Mehta", "admin@autocare360.example", "+91 9800000001", encodedPw, Role.ADMIN, "Bengaluru HQ");
        User adv1 = createUser("Priya Nair", "advisor@autocare360.example", "+91 9800000002", encodedPw, Role.SERVICE_ADVISOR, "Indiranagar Bay 1");
        User adv2 = createUser("Rohan Kulkarni", "advisor2@autocare360.example", "+91 9800000003", encodedPw, Role.SERVICE_ADVISOR, "Indiranagar Bay 2");

        List<User> mechanics = List.of(
                createMechanic("Vikram Sharma", "mechanic@autocare360.example", "+91 9800000011", encodedPw, "MEC-101", MechanicSpecialization.ENGINE_REPAIR, 8, 4),
                createMechanic("Suresh Babu", "suresh.mec@autocare360.example", "+91 9800000012", encodedPw, "MEC-102", MechanicSpecialization.BRAKE_SYSTEMS, 6, 4),
                createMechanic("Imran Khan", "imran.mec@autocare360.example", "+91 9800000013", encodedPw, "MEC-103", MechanicSpecialization.ELECTRICAL_SYSTEMS, 7, 3),
                createMechanic("Deepak Verma", "deepak.mec@autocare360.example", "+91 9800000014", encodedPw, "MEC-104", MechanicSpecialization.AC_SYSTEMS, 5, 4),
                createMechanic("Karthik Reddy", "karthik.mec@autocare360.example", "+91 9800000015", encodedPw, "MEC-105", MechanicSpecialization.EV_MAINTENANCE, 4, 3)
        );

        List<User> customers = new ArrayList<>();
        String[][] custData = {
                {"Ananya Iyer", "customer@autocare360.example", "+91 9810000001"},
                {"Rahul Deshmukh", "rahul.d@autocare360.example", "+91 9810000002"},
                {"Meera Krishnan", "meera.k@autocare360.example", "+91 9810000003"},
                {"Siddharth Jain", "siddharth.j@autocare360.example", "+91 9810000004"},
                {"Kavitha Rao", "kavitha.r@autocare360.example", "+91 9810000005"},
                {"Nikhil Gupta", "nikhil.g@autocare360.example", "+91 9810000006"},
                {"Divya Menon", "divya.m@autocare360.example", "+91 9810000007"},
                {"Varun Kapoor", "varun.k@autocare360.example", "+91 9810000008"},
                {"Sneha Patel", "sneha.p@autocare360.example", "+91 9810000009"},
                {"Aditya Joshi", "aditya.j@autocare360.example", "+91 9810000010"}
        };
        for (String[] c : custData) {
            customers.add(createUser(c[0], c[1], c[2], encodedPw, Role.CUSTOMER, "Bengaluru, KA"));
        }

        // 3. 13 Service Types
        List<ServiceType> serviceTypes = List.of(
                createServiceType("General Service", "Comprehensive multi-point inspection, fluid top-up, filter cleaning, and road test.", 180, "2499.00", 180, 10000, "18.00", MechanicSpecialization.GENERAL_MAINTENANCE),
                createServiceType("Engine Oil Change", "Full synthetic or mineral oil drain, refill, and oil filter replacement.", 60, "1299.00", 180, 10000, "18.00", MechanicSpecialization.ENGINE_REPAIR),
                createServiceType("Brake Service", "Brake pad inspection, rotor cleaning, caliper lubrication, and fluid check.", 120, "1899.00", 365, 20000, "18.00", MechanicSpecialization.BRAKE_SYSTEMS),
                createServiceType("Battery Replacement", "Battery load test, terminal cleaning, and certified battery replacement.", 45, "799.00", 730, 40000, "18.00", MechanicSpecialization.ELECTRICAL_SYSTEMS),
                createServiceType("Engine Diagnostics", "OBD-II scanning, fault-code tracing, sensor calibration, and compression check.", 90, "1499.00", 365, 15000, "18.00", MechanicSpecialization.ENGINE_REPAIR),
                createServiceType("AC Service", "AC gas recharge, cabin filter replacement, condenser cleaning, and leak check.", 120, "2199.00", 365, 15000, "18.00", MechanicSpecialization.AC_SYSTEMS),
                createServiceType("Wheel Alignment", "Computerized 3D four-wheel alignment and steering center calibration.", 60, "999.00", 180, 10000, "18.00", MechanicSpecialization.GENERAL_MAINTENANCE),
                createServiceType("Tire Replacement", "Tire mounting, balancing, valve stem replacement, and pressure check.", 90, "1199.00", 365, 40000, "18.00", MechanicSpecialization.GENERAL_MAINTENANCE),
                createServiceType("Transmission Service", "Gearbox fluid flush, clutch adjustment, and smooth-shift calibration.", 240, "3999.00", 730, 40000, "18.00", MechanicSpecialization.TRANSMISSION),
                createServiceType("Electrical Repair", "Wiring harness diagnostics, alternator testing, lighting, and fuse repair.", 120, "1699.00", 365, 20000, "18.00", MechanicSpecialization.ELECTRICAL_SYSTEMS),
                createServiceType("Vehicle Inspection", "Pre-purchase or annual safety & emissions readiness inspection.", 90, "1099.00", 365, 15000, "18.00", MechanicSpecialization.GENERAL_MAINTENANCE),
                createServiceType("Washing and Detailing", "Foam wash, underbody rinse, interior vacuum, and dashboard conditioning.", 90, "899.00", 60, 3000, "18.00", MechanicSpecialization.GENERAL_MAINTENANCE),
                createServiceType("Other Repair", "Custom mechanical, EV, or body-fitment diagnostic and repair service.", 180, "1500.00", 180, 10000, "18.00", MechanicSpecialization.EV_MAINTENANCE)
        );

        // 4. 15 Vehicles
        List<Vehicle> vehicles = List.of(
                createVehicle(customers.get(0), "KA01MJ4021", VehicleType.CAR, "Hyundai", "Creta SX", 2023, FuelType.PETROL, TransmissionType.AUTOMATIC, "Polar White", 24500),
                createVehicle(customers.get(0), "KA01AB8812", VehicleType.SCOOTER, "Ather", "450X", 2024, FuelType.ELECTRIC, TransmissionType.SINGLE_SPEED, "Space Grey", 6800),
                createVehicle(customers.get(1), "KA03NN7210", VehicleType.SUV, "Mahindra", "XUV700", 2022, FuelType.DIESEL, TransmissionType.AUTOMATIC, "Midnight Black", 41200),
                createVehicle(customers.get(1), "KA03EE1144", VehicleType.MOTORCYCLE, "Royal Enfield", "Classic 350", 2021, FuelType.PETROL, TransmissionType.MANUAL, "Halcyon Green", 18400),
                createVehicle(customers.get(2), "KA05HG3390", VehicleType.CAR, "Honda", "City ZX", 2020, FuelType.PETROL, TransmissionType.CVT, "Radiant Red", 52300),
                createVehicle(customers.get(3), "KA02KL9045", VehicleType.CAR, "Tata", "Nexon EV", 2024, FuelType.ELECTRIC, TransmissionType.SINGLE_SPEED, "Teal Blue", 11200),
                createVehicle(customers.get(3), "KA02PQ6610", VehicleType.CAR, "Maruti Suzuki", "Baleno", 2019, FuelType.PETROL, TransmissionType.MANUAL, "Nexa Blue", 64800),
                createVehicle(customers.get(4), "KA04TR5521", VehicleType.SUV, "Toyota", "Innova Hycross", 2023, FuelType.HYBRID, TransmissionType.CVT, "Silver", 32900),
                createVehicle(customers.get(5), "KA51DF2201", VehicleType.CAR, "Skoda", "Slavia", 2022, FuelType.PETROL, TransmissionType.DCT, "Crystal Blue", 28700),
                createVehicle(customers.get(5), "KA51WX1098", VehicleType.SCOOTER, "Honda", "Activa 6G", 2021, FuelType.PETROL, TransmissionType.CVT, "Matte Grey", 14100),
                createVehicle(customers.get(6), "KA01ZZ7788", VehicleType.CAR, "Kia", "Seltos GTX", 2023, FuelType.DIESEL, TransmissionType.AUTOMATIC, "Pewter Olive", 19600),
                createVehicle(customers.get(7), "KA09CV3004", VehicleType.COMMERCIAL_VEHICLE, "Tata", "Ace Gold", 2021, FuelType.CNG, TransmissionType.MANUAL, "White", 78500),
                createVehicle(customers.get(8), "KA03MB9920", VehicleType.CAR, "Volkswagen", "Virtus", 2023, FuelType.PETROL, TransmissionType.MANUAL, "Cherry Red", 16300),
                createVehicle(customers.get(9), "KA05RT4412", VehicleType.MOTORCYCLE, "Yamaha", "MT-15", 2022, FuelType.PETROL, TransmissionType.MANUAL, "Cyan Storm", 22900),
                createVehicle(customers.get(9), "KA05YU8123", VehicleType.SUV, "Hyundai", "Tucson", 2024, FuelType.DIESEL, TransmissionType.AUTOMATIC, "Amazon Grey", 9400)
        );

        // 5. Suppliers & 30 Spare Parts
        Supplier s1 = createSupplier("Bosch Auto India", "Ramesh Rao", "+91 80 4100 1001", "orders@bosch.example");
        Supplier s2 = createSupplier("Castrol Lubricants", "Deepa Menon", "+91 80 4100 1002", "supply@castrol.example");
        Supplier s3 = createSupplier("Exide Energy", "Santosh Verma", "+91 80 4100 1003", "fleet@exide.example");
        Supplier s4 = createSupplier("MRF Tyres & Wheels", "Arvind Nair", "+91 80 4100 1004", "b2b@mrf.example");
        Supplier s5 = createSupplier("Denso Thermal Systems", "Pooja Singh", "+91 80 4100 1005", "sales@denso.example");

        List<SparePart> parts = List.of(
                createPart("LUB-5W30-4L", "Synthetic Engine Oil 5W-30 (4L)", PartCategory.LUBRICANTS, "Castrol", s2, "CAR,SUV", "1650.00", "2250.00", 40, 10, "A-01", admin),
                createPart("LUB-5W40-1L", "Engine Oil 5W-40 (1L)", PartCategory.LUBRICANTS, "Castrol", s2, "CAR,SUV,MOTORCYCLE", "480.00", "680.00", 50, 12, "A-02", admin),
                createPart("LUB-DOT4", "Brake Fluid DOT-4 (500ml)", PartCategory.LUBRICANTS, "Bosch", s1, "CAR,SUV,MOTORCYCLE", "220.00", "350.00", 25, 8, "A-03", admin),
                createPart("LUB-COOL-1L", "Radiator Coolant Concentrate (1L)", PartCategory.LUBRICANTS, "Castrol", s2, "CAR,SUV", "290.00", "450.00", 30, 8, "A-04", admin),
                createPart("FLT-OIL-01", "Spin-On Engine Oil Filter", PartCategory.FILTERS, "Bosch", s1, "CAR,SUV", "240.00", "390.00", 35, 10, "B-01", admin),
                createPart("FLT-AIR-01", "Engine Air Filter Element", PartCategory.FILTERS, "Bosch", s1, "CAR,SUV", "320.00", "520.00", 22, 6, "B-02", admin),
                createPart("FLT-CAB-01", "Activated Carbon Cabin Filter", PartCategory.FILTERS, "Denso", s5, "CAR,SUV", "450.00", "750.00", 4, 8, "B-03", admin),
                createPart("FLT-FUEL-01", "Diesel Fuel Filter Cartridge", PartCategory.FILTERS, "Bosch", s1, "SUV,COMMERCIAL_VEHICLE", "680.00", "1050.00", 14, 5, "B-04", admin),
                createPart("BRK-PAD-F01", "Front Ceramic Brake Pads Set", PartCategory.BRAKE_COMPONENTS, "Bosch", s1, "CAR,SUV", "1450.00", "2290.00", 16, 5, "C-01", admin),
                createPart("BRK-PAD-R01", "Rear Brake Pads Set", PartCategory.BRAKE_COMPONENTS, "Bosch", s1, "CAR,SUV", "1100.00", "1790.00", 3, 6, "C-02", admin),
                createPart("BRK-DISC-01", "Ventilated Front Brake Rotor", PartCategory.BRAKE_COMPONENTS, "Bosch", s1, "CAR,SUV", "2400.00", "3600.00", 8, 4, "C-03", admin),
                createPart("BRK-SHOE-01", "Scooter/Bike Rear Brake Shoe", PartCategory.BRAKE_COMPONENTS, "Bosch", s1, "MOTORCYCLE,SCOOTER", "180.00", "320.00", 20, 6, "C-04", admin),
                createPart("BAT-12V-45", "12V 45Ah Maintenance-Free Battery", PartCategory.BATTERIES, "Exide", s3, "CAR", "3800.00", "4950.00", 6, 3, "D-01", admin),
                createPart("BAT-12V-65", "12V 65Ah SUV Battery", PartCategory.BATTERIES, "Exide", s3, "SUV,COMMERCIAL_VEHICLE", "5200.00", "6850.00", 2, 4, "D-02", admin),
                createPart("BAT-2W-5AH", "12V 5Ah Two-Wheeler Battery", PartCategory.BATTERIES, "Exide", s3, "MOTORCYCLE,SCOOTER", "950.00", "1450.00", 12, 4, "D-03", admin),
                createPart("ENG-SPK-IR", "Iridium Spark Plug (Single)", PartCategory.ENGINE_PARTS, "Bosch", s1, "CAR,MOTORCYCLE", "340.00", "550.00", 40, 10, "E-01", admin),
                createPart("ENG-BELT-01", "Serpentine Drive Belt", PartCategory.ENGINE_PARTS, "Bosch", s1, "CAR,SUV", "620.00", "980.00", 10, 4, "E-02", admin),
                createPart("ENG-TIM-KIT", "Timing Belt & Tensioner Kit", PartCategory.ENGINE_PARTS, "Bosch", s1, "CAR,SUV", "3200.00", "4650.00", 5, 3, "E-03", admin),
                createPart("ENG-GSK-01", "Valve Cover Gasket", PartCategory.ENGINE_PARTS, "Bosch", s1, "CAR,SUV", "480.00", "790.00", 0, 5, "E-04", admin),
                createPart("ELC-H4-LED", "H4 LED Headlight Bulb Pair", PartCategory.ELECTRICAL_COMPONENTS, "Bosch", s1, "CAR,SUV,MOTORCYCLE", "1200.00", "1950.00", 15, 5, "F-01", admin),
                createPart("ELC-ALT-01", "Alternator Regulator Module", PartCategory.ELECTRICAL_COMPONENTS, "Denso", s5, "CAR,SUV", "2100.00", "3100.00", 4, 3, "F-02", admin),
                createPart("ELC-FUSE-KIT", "Mini Blade Fuse Assortment Kit", PartCategory.ELECTRICAL_COMPONENTS, "Bosch", s1, "CAR,SUV,MOTORCYCLE", "180.00", "320.00", 28, 8, "F-03", admin),
                createPart("AC-GAS-R134", "AC Refrigerant R134a (450g Can)", PartCategory.AC_COMPONENTS, "Denso", s5, "CAR,SUV", "550.00", "950.00", 18, 6, "G-01", admin),
                createPart("AC-COMP-01", "AC Compressor Clutch Assembly", PartCategory.AC_COMPONENTS, "Denso", s5, "CAR,SUV", "4800.00", "6900.00", 3, 2, "G-02", admin),
                createPart("TIR-16-205", "Tubeless Radial Tire 205/65 R16", PartCategory.TIRES, "MRF", s4, "CAR,SUV", "4900.00", "6450.00", 12, 4, "H-01", admin),
                createPart("TIR-15-185", "Tubeless Radial Tire 185/65 R15", PartCategory.TIRES, "MRF", s4, "CAR", "3600.00", "4850.00", 10, 4, "H-02", admin),
                createPart("TIR-2W-90", "Two-Wheeler Tubeless Tire 90/90-12", PartCategory.TIRES, "MRF", s4, "SCOOTER", "950.00", "1450.00", 8, 3, "H-03", admin),
                createPart("TRN-CLU-01", "Clutch Plate & Pressure Kit", PartCategory.TRANSMISSION_PARTS, "Bosch", s1, "CAR,SUV", "4200.00", "6100.00", 4, 2, "I-01", admin),
                createPart("TRN-OIL-ATF", "Automatic Transmission Fluid (1L)", PartCategory.TRANSMISSION_PARTS, "Castrol", s2, "CAR,SUV", "620.00", "920.00", 20, 6, "I-02", admin),
                createPart("ACC-WIPER-22", "Aerotwin Wiper Blade 22-inch", PartCategory.ACCESSORIES, "Bosch", s1, "CAR,SUV", "380.00", "620.00", 24, 6, "J-01", admin)
        );

        // 6. Appointment Slots for next 14 days
        LocalDate today = LocalDate.now();
        for (int d = 0; d < 14; d++) {
            LocalDate date = today.plusDays(d);
            for (int h = 9; h < 18; h++) {
                AppointmentSlot s = new AppointmentSlot();
                s.setSlotDate(date);
                s.setStartTime(LocalTime.of(h, 0));
                s.setEndTime(LocalTime.of(h + 1, 0));
                s.setMaxCapacity(3);
                s.setBookedCount(0);
                s.setActive(true);
                slotRepository.save(s);
            }
        }

        // 7. Appointments in different statuses
        Appointment aPending = createAppointment("APT-2026-1001", customers.get(2), vehicles.get(4), serviceTypes.get(5), today.plusDays(1), LocalTime.of(10, 0), AppointmentStatus.PENDING, "AC cooling weaker during afternoon traffic.");
        Appointment aConf = createAppointment("APT-2026-1002", customers.get(3), vehicles.get(5), serviceTypes.get(10), today.plusDays(2), LocalTime.of(11, 0), AppointmentStatus.CONFIRMED, "Annual EV safety inspection.");
        Appointment aRej = createAppointment("APT-2026-1003", customers.get(7), vehicles.get(11), serviceTypes.get(8), today.plusDays(1), LocalTime.of(15, 0), AppointmentStatus.REJECTED, "Clutch slipping under load.");
        aRej.setRejectionReason("Heavy commercial bay temporarily booked. Please reschedule.");
        appointmentRepository.save(aRej);

        // 8. Complete Delivered Service #1 (Customer 0 - Hyundai Creta) with Invoice, Payment, Feedback & Reminder
        Appointment aDel1 = createAppointment("APT-2026-0901", customers.get(0), vehicles.get(0), serviceTypes.get(0), today, LocalTime.of(9, 0), AppointmentStatus.CHECKED_IN, "20,000 km periodic service and slight brake squeak.");
        ServiceRequest srDel1 = createSr("SR-2026-0001", aDel1, customers.get(0), vehicles.get(0), serviceTypes.get(0), adv1, mechanics.get(0), ServiceRequestStatus.DELIVERED, ApprovalStatus.APPROVED, 24500, "Slight squeak while braking at low speed.", "Front brake pads at 25% life; oil due.");
        srDel1.setActualStartTime(Instant.now().minus(12, ChronoUnit.DAYS));
        srDel1.setActualCompletionTime(Instant.now().minus(12, ChronoUnit.DAYS).plus(3, ChronoUnit.HOURS));
        srDel1.setDeliveredAt(Instant.now().minus(11, ChronoUnit.DAYS));
        srDel1.setQualityCheckPassed(true);
        srDel1.setQualityCheckNotes("Braking smooth, engine idle steady, fluids verified.");
        srDel1.setFinalServiceNotes("Completed general service, replaced engine oil, oil filter, and front brake pads.");
        srDel1.setNextServiceDate(today.plusDays(170));
        srDel1.setNextServiceOdometer(34500);
        srRepository.save(srDel1);
        createJobCard(srDel1, "General Service + Front Brake Pad Replacement", "Oil 5W-30, Oil Filter, Front Pads");
        createTask(srDel1, "Replace Engine Oil & Filter", true, true, mechanics.get(0));
        createTask(srDel1, "Replace Front Brake Pads & Test", true, true, mechanics.get(0));
        createHistory(srDel1, null, ServiceRequestStatus.CREATED, adv1, "Checked in and job card opened.");
        createHistory(srDel1, ServiceRequestStatus.CREATED, ServiceRequestStatus.APPROVED, customers.get(0), "Estimate approved by customer.");
        createHistory(srDel1, ServiceRequestStatus.APPROVED, ServiceRequestStatus.IN_PROGRESS, mechanics.get(0), "Started work.");
        createHistory(srDel1, ServiceRequestStatus.IN_PROGRESS, ServiceRequestStatus.READY_FOR_DELIVERY, adv1, "QC Passed.");
        createHistory(srDel1, ServiceRequestStatus.READY_FOR_DELIVERY, ServiceRequestStatus.DELIVERED, adv1, "Vehicle delivered to customer.");
        createEstimate(srDel1, 1, EstimateStatus.APPROVED, adv1, customers.get(0), new BigDecimal("2499.00"), new BigDecimal("4930.00"), new BigDecimal("1337.22"));
        recordUsage(srDel1, parts.get(0), 1, mechanics.get(0));
        recordUsage(srDel1, parts.get(4), 1, mechanics.get(0));
        recordUsage(srDel1, parts.get(8), 1, mechanics.get(0));
        Invoice inv1 = createInvoice("INV-2026-0001", srDel1, today.minusDays(11), new BigDecimal("2499.00"), new BigDecimal("4930.00"), PaymentStatus.PAID, new BigDecimal("8766.22"));
        createPayment("PAY-2026-0001", inv1, inv1.getGrandTotal(), PaymentMethod.UPI, adv1, Instant.now().minus(11, ChronoUnit.DAYS), "UPI settled at delivery counter (Simulated).");
        createFeedback(srDel1, customers.get(0), 5, 5, 5, 5, "Transparent pricing and real-time updates made servicing effortless.");

        // 9. Delivered Service #2 (Customer 1 - XUV700) with Partial Payment
        Appointment aDel2 = createAppointment("APT-2026-0902", customers.get(1), vehicles.get(2), serviceTypes.get(2), today, LocalTime.of(10, 0), AppointmentStatus.CHECKED_IN, "Brake pedal feels spongy.");
        ServiceRequest srDel2 = createSr("SR-2026-0002", aDel2, customers.get(1), vehicles.get(2), serviceTypes.get(2), adv2, mechanics.get(1), ServiceRequestStatus.READY_FOR_DELIVERY, ApprovalStatus.APPROVED, 41200, "Spongy brake pedal.", "Bleed brake lines & replace rear pads.");
        srDel2.setActualStartTime(Instant.now().minus(2, ChronoUnit.DAYS));
        srDel2.setActualCompletionTime(Instant.now().minus(2, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS));
        srDel2.setQualityCheckPassed(true);
        srRepository.save(srDel2);
        createJobCard(srDel2, "Brake Bleed & Rear Pad Swap", "Brake Fluid DOT-4, Rear Pads");
        createTask(srDel2, "Bleed Brake Lines", true, true, mechanics.get(1));
        createTask(srDel2, "Replace Rear Brake Pads", true, true, mechanics.get(1));
        createEstimate(srDel2, 1, EstimateStatus.APPROVED, adv2, customers.get(1), new BigDecimal("1899.00"), new BigDecimal("2140.00"), new BigDecimal("727.02"));
        recordUsage(srDel2, parts.get(2), 1, mechanics.get(1));
        recordUsage(srDel2, parts.get(9), 1, mechanics.get(1));
        Invoice inv2 = createInvoice("INV-2026-0002", srDel2, today.minusDays(1), new BigDecimal("1899.00"), new BigDecimal("2140.00"), PaymentStatus.PARTIALLY_PAID, new BigDecimal("2500.00"));
        createPayment("PAY-2026-0002", inv2, new BigDecimal("2500.00"), PaymentMethod.CARD, adv2, Instant.now().minus(1, ChronoUnit.DAYS), "Advance card payment (Simulated).");

        // 10. Active Service IN_PROGRESS (Customer 0 - Ather 450X)
        Appointment aAct = createAppointment("APT-2026-1004", customers.get(0), vehicles.get(1), serviceTypes.get(12), today, LocalTime.of(11, 0), AppointmentStatus.CHECKED_IN, "Brake check and belt tension calibration.");
        ServiceRequest srAct = createSr("SR-2026-0003", aAct, customers.get(0), vehicles.get(1), serviceTypes.get(12), adv1, mechanics.get(4), ServiceRequestStatus.IN_PROGRESS, ApprovalStatus.APPROVED, 6800, "Minor squeak from rear wheel.", "Clean caliper & lubricate belt.");
        srAct.setActualStartTime(Instant.now().minus(90, ChronoUnit.MINUTES));
        srRepository.save(srAct);
        createJobCard(srAct, "EV Belt Calibration & Brake Cleaning", "Brake Shoe if worn");
        createTask(srAct, "Inspect Belt Tension", true, true, mechanics.get(4));
        createTask(srAct, "Clean & Test Rear Brake", true, false, null);
        createHistory(srAct, null, ServiceRequestStatus.CREATED, adv1, "Service request created.");
        createHistory(srAct, ServiceRequestStatus.CREATED, ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL, adv1, "Estimate submitted.");
        createHistory(srAct, ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL, ServiceRequestStatus.APPROVED, customers.get(0), "Customer approved online.");
        createHistory(srAct, ServiceRequestStatus.APPROVED, ServiceRequestStatus.ASSIGNED, adv1, "Assigned to Karthik Reddy (EV Specialist).");
        createHistory(srAct, ServiceRequestStatus.ASSIGNED, ServiceRequestStatus.IN_PROGRESS, mechanics.get(4), "Work started on Bay 4.");
        createEstimate(srAct, 1, EstimateStatus.APPROVED, adv1, customers.get(0), new BigDecimal("1500.00"), new BigDecimal("320.00"), new BigDecimal("327.60"));

        // 11. Awaiting Customer Approval (Customer 4 - Innova Hycross)
        Appointment aWait = createAppointment("APT-2026-1005", customers.get(4), vehicles.get(7), serviceTypes.get(5), today, LocalTime.of(13, 0), AppointmentStatus.CHECKED_IN, "AC not chilling after long drive.");
        ServiceRequest srWait = createSr("SR-2026-0004", aWait, customers.get(4), vehicles.get(7), serviceTypes.get(5), adv1, null, ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL, ApprovalStatus.PENDING, 32900, "Warm air from AC vents.", "Low refrigerant + clogged cabin filter.");
        createJobCard(srWait, "AC Gas Recharge & Cabin Filter Replacement", "R134a Can, Carbon Filter");
        createTask(srWait, "Pressure Test AC Lines", true, false, null);
        createTask(srWait, "Recharge Refrigerant & Replace Filter", true, false, null);
        createHistory(srWait, null, ServiceRequestStatus.CREATED, adv1, "Checked in.");
        createHistory(srWait, ServiceRequestStatus.CREATED, ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL, adv1, "Estimate Rev 1 sent to customer.");
        createEstimate(srWait, 1, EstimateStatus.PENDING, adv1, null, new BigDecimal("2199.00"), new BigDecimal("1700.00"), new BigDecimal("701.82"));

        // 12. Maintenance Reminders
        createReminder(vehicles.get(0), serviceTypes.get(0), "General Service", today.plusDays(170), 34500, ReminderStatus.UPCOMING, srDel1);
        createReminder(vehicles.get(0), serviceTypes.get(1), "Engine Oil Change", today.plusDays(4), 25500, ReminderStatus.UPCOMING, null);
        createReminder(vehicles.get(2), serviceTypes.get(6), "Wheel Alignment", today, 42000, ReminderStatus.DUE, null);
        createReminder(vehicles.get(4), serviceTypes.get(3), "Battery Inspection", today.minusDays(5), 52000, ReminderStatus.OVERDUE, null);
        createReminder(vehicles.get(5), serviceTypes.get(10), "Annual EV Inspection", today.plusDays(25), 15000, ReminderStatus.UPCOMING, null);

        // 13. Notifications & Audit logs
        createNotification(customers.get(0), "SERVICE_STARTED", "Work Started on SR-2026-0003", "Karthik Reddy has begun servicing your Ather 450X (KA01AB8812).", "SERVICE_REQUEST", srAct.getId(), "/customer/track/" + srAct.getId());
        createNotification(customers.get(4), "ESTIMATE_READY", "Estimate Ready: SR-2026-0004", "Please review and approve Estimate Rev 1 for your Innova Hycross.", "SERVICE_REQUEST", srWait.getId(), "/customer/track/" + srWait.getId());
        createNotification(admin, "LOW_STOCK", "Out of Stock: ENG-GSK-01", "Valve Cover Gasket has 0 units available. Restock immediately.", "SPARE_PART", parts.get(18).getId(), "/admin/inventory");
        createNotification(adv1, "APPOINTMENT_BOOKED", "New Pending Booking", "Meera Krishnan requested AC Service (APT-2026-1001).", "APPOINTMENT", aPending.getId(), "/advisor/appointments");

        auditLogRepository.save(audit(admin, "SYSTEM_SEEDED", "SYSTEM", null, "Initial development dataset created with 18 users, 15 vehicles, 30 spare parts."));

        log.info("AutoCare360 dev seed data ready (demo password configured via AUTOCARE_DEMO_PASSWORD).");
    }

    private void seedSetting(String key, String value, String desc) {
        SystemSetting s = new SystemSetting();
        s.setSettingKey(key);
        s.setSettingValue(value);
        s.setDescription(desc);
        settingRepository.save(s);
    }

    private User createUser(String name, String email, String mobile, String hash, Role role, String addr) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setMobileNumber(mobile);
        u.setPasswordHash(hash);
        u.setRole(role);
        u.setActive(true);
        u.setTermsAccepted(true);
        u.setTermsAcceptedAt(Instant.now());
        u.setAddress(addr);
        return userRepository.save(u);
    }

    private User createMechanic(String name, String email, String mobile, String hash,
                                String empId, MechanicSpecialization spec, int exp, int maxJobs) {
        User u = createUser(name, email, mobile, hash, Role.MECHANIC, "Workshop Bay");
        MechanicProfile mp = new MechanicProfile();
        mp.setUser(u);
        mp.setEmployeeId(empId);
        mp.setSpecialization(spec);
        mp.setExperienceYears(exp);
        mp.setMaxActiveJobs(maxJobs);
        mp.setAvailable(true);
        mechanicProfileRepository.save(mp);
        return u;
    }

    private Vehicle createVehicle(User owner, String reg, VehicleType type, String make, String model,
                                  int year, FuelType fuel, TransmissionType trans, String color, int odo) {
        Vehicle v = new Vehicle();
        v.setOwner(owner);
        v.setRegistrationNumber(reg);
        v.setVehicleType(type);
        v.setManufacturer(make);
        v.setModel(model);
        v.setManufacturingYear(year);
        v.setFuelType(fuel);
        v.setTransmissionType(trans);
        v.setColor(color);
        v.setOdometerReading(odo);
        v.setLastServiceDate(LocalDate.now().minusMonths(4));
        return vehicleRepository.save(v);
    }

    private ServiceType createServiceType(String name, String desc, int mins, String price,
                                          int days, int km, String tax, MechanicSpecialization spec) {
        ServiceType st = new ServiceType();
        st.setName(name);
        st.setDescription(desc);
        st.setEstimatedDurationMinutes(mins);
        st.setBasePrice(new BigDecimal(price));
        st.setDefaultIntervalDays(days);
        st.setDefaultIntervalKm(km);
        st.setTaxRate(new BigDecimal(tax));
        st.setRecommendedSpecialization(spec);
        st.setActive(true);
        return serviceTypeRepository.save(st);
    }

    private Supplier createSupplier(String name, String contact, String phone, String email) {
        Supplier s = new Supplier();
        s.setName(name);
        s.setContactPerson(contact);
        s.setPhone(phone);
        s.setEmail(email);
        return supplierRepository.save(s);
    }

    private SparePart createPart(String sku, String name, PartCategory cat, String mfg, Supplier sup,
                                 String compat, String buy, String sell, int qty, int reorder, String loc, User actor) {
        SparePart p = new SparePart();
        p.setSku(sku);
        p.setName(name);
        p.setCategory(cat);
        p.setManufacturer(mfg);
        p.setSupplier(sup);
        p.setCompatibleVehicleTypes(compat);
        p.setPurchasePrice(new BigDecimal(buy));
        p.setSellingPrice(new BigDecimal(sell));
        p.setTaxRate(new BigDecimal("18.00"));
        p.setAvailableQuantity(qty);
        p.setReservedQuantity(0);
        p.setReorderLevel(reorder);
        p.setStorageLocation(loc);
        p.setActive(true);
        p = partRepository.save(p);
        if (qty > 0) {
            InventoryTransaction tx = new InventoryTransaction();
            tx.setSparePart(p);
            tx.setTransactionType(InventoryTransactionType.STOCK_IN);
            tx.setQuantityDelta(qty);
            tx.setPreviousAvailable(0);
            tx.setNewAvailable(qty);
            tx.setPreviousReserved(0);
            tx.setNewReserved(0);
            tx.setUnitPrice(p.getPurchasePrice());
            tx.setPerformedBy(actor);
            tx.setNotes("Initial seeded inventory");
            invTxRepository.save(tx);
        }
        return p;
    }

    private Appointment createAppointment(String ref, User cust, Vehicle v, ServiceType st,
                                          LocalDate date, LocalTime start, AppointmentStatus status, String issue) {
        AppointmentSlot slot = slotRepository.findBySlotDateAndStartTime(date, start).orElseThrow();
        if (status == AppointmentStatus.PENDING || status == AppointmentStatus.CONFIRMED || status == AppointmentStatus.CHECKED_IN) {
            slot.setBookedCount(slot.getBookedCount() + 1);
            slotRepository.save(slot);
        }
        Appointment a = new Appointment();
        a.setBookingReference(ref);
        a.setCustomer(cust);
        a.setVehicle(v);
        a.setServiceType(st);
        a.setSlot(slot);
        a.setAppointmentDate(date);
        a.setStartTime(start);
        a.setEndTime(start.plusHours(1));
        a.setStatus(status);
        a.setIssueDescription(issue);
        if (status == AppointmentStatus.CHECKED_IN) {
            a.setCheckedInAt(Instant.now());
            a.setCheckInMileage(v.getOdometerReading());
            a.setVehicleCondition("Exterior inspected; minor normal wear.");
        }
        return appointmentRepository.save(a);
    }

    private ServiceRequest createSr(String num, Appointment a, User cust, Vehicle v, ServiceType st,
                                    User adv, User mec, ServiceRequestStatus status, ApprovalStatus appStatus,
                                    int mileage, String complaints, String findings) {
        ServiceRequest sr = new ServiceRequest();
        sr.setRequestNumber(num);
        sr.setAppointment(a);
        sr.setCustomer(cust);
        sr.setVehicle(v);
        sr.setServiceType(st);
        sr.setAdvisor(adv);
        sr.setMechanic(mec);
        sr.setStatus(status);
        sr.setPriority(ServicePriority.NORMAL);
        sr.setApprovalStatus(appStatus);
        sr.setCurrentMileage(mileage);
        sr.setCustomerComplaints(complaints);
        sr.setInspectionFindings(findings);
        return srRepository.save(sr);
    }

    private void createJobCard(ServiceRequest sr, String repairs, String partsNotes) {
        JobCard jc = new JobCard();
        jc.setJobCardNumber("JC-" + sr.getRequestNumber().substring(sr.getRequestNumber().length() - 4));
        jc.setServiceRequest(sr);
        jc.setRequiredRepairs(repairs);
        jc.setRequiredPartsNotes(partsNotes);
        jc.setChecklistSummary("Standard multi-point inspection checklist");
        jc.setVehicleConditionNotes("Verified at bay reception.");
        jc.setQrPayload("AUTOCARE360:" + sr.getRequestNumber());
        jobCardRepository.save(jc);
    }

    private void createTask(ServiceRequest sr, String title, boolean mandatory, boolean done, User by) {
        ServiceTask t = new ServiceTask();
        t.setServiceRequest(sr);
        t.setTitle(title);
        t.setMandatory(mandatory);
        t.setCompleted(done);
        t.setCompletedBy(by);
        t.setCompletedAt(done ? Instant.now() : null);
        taskRepository.save(t);
    }

    private void createHistory(ServiceRequest sr, ServiceRequestStatus from, ServiceRequestStatus to, User by, String remarks) {
        ServiceStatusHistory h = new ServiceStatusHistory();
        h.setServiceRequest(sr);
        h.setPreviousStatus(from);
        h.setNewStatus(to);
        h.setUpdatedBy(by);
        h.setRemarks(remarks);
        statusHistoryRepository.save(h);
    }

    private void createEstimate(ServiceRequest sr, int rev, EstimateStatus status, User creator, User decider,
                                BigDecimal labor, BigDecimal parts, BigDecimal tax) {
        ServiceEstimate e = new ServiceEstimate();
        e.setServiceRequest(sr);
        e.setRevisionNumber(rev);
        e.setStatus(status);
        e.setLaborTotal(labor);
        e.setPartsTotal(parts);
        e.setTaxAmount(tax);
        e.setGrandTotal(MoneyUtil.scale(labor.add(parts).add(tax)));
        e.setCreatedBy(creator);
        e.setDecidedBy(decider);
        e.setDecidedAt(decider != null ? Instant.now() : null);

        EstimateItem li = new EstimateItem();
        li.setEstimate(e);
        li.setItemType(EstimateItemType.LABOR);
        li.setDescription(sr.getServiceType().getName());
        li.setQuantity(1);
        li.setUnitPrice(labor);
        li.setTaxRate(new BigDecimal("18.00"));
        li.setLineTotal(MoneyUtil.scale(labor.add(MoneyUtil.taxOf(labor, new BigDecimal("18.00")))));
        e.getItems().add(li);

        if (parts.compareTo(BigDecimal.ZERO) > 0) {
            EstimateItem pi = new EstimateItem();
            pi.setEstimate(e);
            pi.setItemType(EstimateItemType.PART);
            pi.setDescription("Required Spare Parts");
            pi.setQuantity(1);
            pi.setUnitPrice(parts);
            pi.setTaxRate(new BigDecimal("18.00"));
            pi.setLineTotal(MoneyUtil.scale(parts.add(MoneyUtil.taxOf(parts, new BigDecimal("18.00")))));
            e.getItems().add(pi);
        }

        estimateRepository.save(e);
        sr.setEstimatedLaborCharges(labor);
        sr.setEstimatedPartsCharges(parts);
        sr.setEstimatedTotalCost(e.getGrandTotal());
        srRepository.save(sr);
    }

    private void recordUsage(ServiceRequest sr, SparePart part, int qty, User by) {
        PartsUsage u = new PartsUsage();
        u.setServiceRequest(sr);
        u.setSparePart(part);
        u.setStatus(PartUsageStatus.ISSUED);
        u.setQuantity(qty);
        u.setReturnedQuantity(0);
        u.setUnitPriceSnapshot(part.getSellingPrice());
        u.setTaxRateSnapshot(new BigDecimal("18.00"));
        u.setRequestedBy(by);
        usageRepository.save(u);
    }

    private Invoice createInvoice(String num, ServiceRequest sr, LocalDate date, BigDecimal labor, BigDecimal parts,
                                  PaymentStatus payStatus, BigDecimal paid) {
        BigDecimal sub = MoneyUtil.scale(labor.add(parts));
        BigDecimal tax = MoneyUtil.taxOf(sub, new BigDecimal("18.00"));
        BigDecimal grand = MoneyUtil.scale(sub.add(tax));
        BigDecimal actualPaid = payStatus == PaymentStatus.PAID ? grand : MoneyUtil.scale(paid);

        Invoice inv = new Invoice();
        inv.setInvoiceNumber(num);
        inv.setServiceRequest(sr);
        inv.setCustomer(sr.getCustomer());
        inv.setVehicle(sr.getVehicle());
        inv.setInvoiceDate(date);
        inv.setFinalized(true);
        inv.setLaborCharges(labor);
        inv.setPartsCharges(parts);
        inv.setAdditionalCharges(MoneyUtil.ZERO);
        inv.setDiscountAmount(MoneyUtil.ZERO);
        inv.setSubtotal(sub);
        inv.setTaxAmount(tax);
        inv.setGrandTotal(grand);
        inv.setAmountPaid(actualPaid);
        inv.setOutstandingAmount(MoneyUtil.scale(grand.subtract(actualPaid)));
        inv.setPaymentStatus(payStatus);
        inv.setServiceCenterName(properties.getServiceCenter().getName());
        inv.setServiceCenterAddress(properties.getServiceCenter().getAddress());
        inv.setServiceCenterPhone(properties.getServiceCenter().getPhone());
        inv.setServiceCenterTaxId(properties.getServiceCenter().getTaxId());

        InvoiceItem l = new InvoiceItem();
        l.setInvoice(inv);
        l.setItemType("LABOR");
        l.setDescription(sr.getServiceType().getName() + " (Labor)");
        l.setQuantity(1);
        l.setUnitPrice(labor);
        l.setTaxRate(new BigDecimal("18.00"));
        l.setTaxAmount(MoneyUtil.taxOf(labor, new BigDecimal("18.00")));
        l.setLineTotal(labor);
        inv.getItems().add(l);

        InvoiceItem p = new InvoiceItem();
        p.setInvoice(inv);
        p.setItemType("PART");
        p.setDescription("Consumed Spare Parts");
        p.setQuantity(1);
        p.setUnitPrice(parts);
        p.setTaxRate(new BigDecimal("18.00"));
        p.setTaxAmount(MoneyUtil.taxOf(parts, new BigDecimal("18.00")));
        p.setLineTotal(parts);
        inv.getItems().add(p);

        return invoiceRepository.save(inv);
    }

    private void createPayment(String ref, Invoice inv, BigDecimal amt, PaymentMethod method, User by, Instant at, String note) {
        Payment p = new Payment();
        p.setPaymentReference(ref);
        p.setInvoice(inv);
        p.setAmount(MoneyUtil.scale(amt));
        p.setPaymentMethod(method);
        p.setStatus("COMPLETED");
        p.setSimulated(true);
        p.setRecordedBy(by);
        p.setPaidAt(at);
        p.setTransactionNote(note);
        paymentRepository.save(p);
    }

    private void createFeedback(ServiceRequest sr, User cust, int ov, int qual, int beh, int time, String comments) {
        Feedback f = new Feedback();
        f.setServiceRequest(sr);
        f.setCustomer(cust);
        f.setOverallRating(ov);
        f.setServiceQualityRating(qual);
        f.setStaffBehaviorRating(beh);
        f.setTimelinessRating(time);
        f.setComments(comments);
        feedbackRepository.save(f);
    }

    private void createReminder(Vehicle v, ServiceType st, String type, LocalDate due, int odo, ReminderStatus status, ServiceRequest src) {
        MaintenanceReminder r = new MaintenanceReminder();
        r.setVehicle(v);
        r.setCustomer(v.getOwner());
        r.setServiceType(st);
        r.setReminderType(type);
        r.setDueDate(due);
        r.setDueOdometer(odo);
        r.setStatus(status);
        r.setSourceServiceRequest(src);
        reminderRepository.save(r);
    }

    private void createNotification(User u, String type, String title, String msg, String et, Long eid, String link) {
        Notification n = new Notification();
        n.setUser(u);
        n.setEventType(type);
        n.setTitle(title);
        n.setMessage(msg);
        n.setEntityType(et);
        n.setEntityId(eid);
        n.setLinkUrl(link);
        notificationRepository.save(n);
    }

    private AuditLog audit(User actor, String action, String et, Long eid, String details) {
        AuditLog a = new AuditLog();
        a.setActor(actor);
        a.setActorEmail(actor.getEmail());
        a.setAction(action);
        a.setEntityType(et);
        a.setEntityId(eid);
        a.setDetails(details);
        return a;
    }
}
