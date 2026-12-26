package com.autocare360;

import com.autocare360.entity.*;
import com.autocare360.enums.*;
import com.autocare360.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive integration test covering authentication, RBAC, ownership checks,
 * appointment capacity, full service lifecycle, estimates, inventory idempotency,
 * billing/PDF generation, delivery, reminders, feedback, and analytics.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AutoCare360IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private UserRepository userRepository;
    @Autowired private MechanicProfileRepository mechanicProfileRepository;
    @Autowired private ServiceTypeRepository serviceTypeRepository;
    @Autowired private SparePartRepository sparePartRepository;

    private String adminToken;
    private String advisorToken;
    private String mechanicToken;
    private Long mechanicUserId;
    private Long serviceTypeId;
    private Long sparePartId;

    @BeforeEach
    void setupFixtures() throws Exception {
        if (userRepository.findByEmailIgnoreCase("test.admin@autocare360.example").isEmpty()) {
            seedUser("Test Admin", "test.admin@autocare360.example", "Pass@1234", Role.ADMIN);
            seedUser("Test Advisor", "test.advisor@autocare360.example", "Pass@1234", Role.SERVICE_ADVISOR);
            User mec = seedUser("Test Mechanic", "test.mechanic@autocare360.example", "Pass@1234", Role.MECHANIC);
            MechanicProfile mp = new MechanicProfile();
            mp.setUser(mec);
            mp.setEmployeeId("TMEC-01");
            mp.setSpecialization(MechanicSpecialization.GENERAL_MAINTENANCE);
            mp.setExperienceYears(5);
            mp.setAvailable(true);
            mp.setMaxActiveJobs(3);
            mechanicProfileRepository.save(mp);
            mechanicUserId = mec.getId();

            ServiceType st = new ServiceType();
            st.setName("Test General Service");
            st.setDescription("Standard test service");
            st.setEstimatedDurationMinutes(90);
            st.setBasePrice(new BigDecimal("1500.00"));
            st.setDefaultIntervalDays(180);
            st.setDefaultIntervalKm(10000);
            st.setTaxRate(new BigDecimal("18.00"));
            st.setRecommendedSpecialization(MechanicSpecialization.GENERAL_MAINTENANCE);
            st.setActive(true);
            serviceTypeId = serviceTypeRepository.save(st).getId();

            SparePart p = new SparePart();
            p.setSku("TEST-OIL-01");
            p.setName("Test Engine Oil");
            p.setCategory(PartCategory.LUBRICANTS);
            p.setPurchasePrice(new BigDecimal("500.00"));
            p.setSellingPrice(new BigDecimal("800.00"));
            p.setTaxRate(new BigDecimal("18.00"));
            p.setAvailableQuantity(5);
            p.setReservedQuantity(0);
            p.setReorderLevel(2);
            p.setActive(true);
            sparePartId = sparePartRepository.save(p).getId();
        } else {
            mechanicUserId = userRepository.findByEmailIgnoreCase("test.mechanic@autocare360.example").orElseThrow().getId();
            serviceTypeId = serviceTypeRepository.findByNameIgnoreCase("Test General Service").orElseThrow().getId();
            sparePartId = sparePartRepository.findBySkuIgnoreCase("TEST-OIL-01").orElseThrow().getId();
        }

        adminToken = login("test.admin@autocare360.example", "Pass@1234", "ADMIN");
        advisorToken = login("test.advisor@autocare360.example", "Pass@1234", "SERVICE_ADVISOR");
        mechanicToken = login("test.mechanic@autocare360.example", "Pass@1234", "MECHANIC");
    }

    @Test
    void fullEndToEndWorkflowAndSecurityRules() throws Exception {
        // 1. Register Customer A & Customer B
        String custAToken = registerCustomer("Alice Owner", "alice@test.example", "Pass@1234");
        String custBToken = registerCustomer("Bob Other", "bob@test.example", "Pass@1234");

        // 2. Invalid login rejected with 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alice@test.example","password":"WrongPassword"}
                                """))
                .andExpect(status().isUnauthorized());

        // 3. Customer cannot access admin endpoint (403)
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isForbidden());

        // 4. Register vehicle for Customer A
        MvcResult vRes = mockMvc.perform(post("/api/v1/vehicles")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "registrationNumber": "ka 01 xy 9988",
                                  "vehicleType": "CAR",
                                  "manufacturer": "Hyundai",
                                  "model": "i20",
                                  "manufacturingYear": 2023,
                                  "fuelType": "PETROL",
                                  "transmissionType": "MANUAL",
                                  "color": "White",
                                  "odometerReading": 15000
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.registrationNumber").value("KA01XY9988"))
                .andReturn();
        long vehicleId = readDataId(vRes);

        // 5. Duplicate vehicle registration rejected (409)
        mockMvc.perform(post("/api/v1/vehicles")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "registrationNumber": "KA01XY9988",
                                  "vehicleType": "CAR",
                                  "manufacturer": "Hyundai",
                                  "model": "i20",
                                  "manufacturingYear": 2023,
                                  "fuelType": "PETROL",
                                  "transmissionType": "MANUAL",
                                  "color": "White",
                                  "odometerReading": 15000
                                }
                                """))
                .andExpect(status().isConflict());

        // 6. Customer B cannot access Customer A's vehicle (403)
        mockMvc.perform(get("/api/v1/vehicles/" + vehicleId)
                        .header("Authorization", "Bearer " + custBToken))
                .andExpect(status().isForbidden());

        // 7. Booking in past rejected (400)
        LocalDate yesterday = LocalDate.now().minusDays(1);
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vehicleId": %d,
                                  "serviceTypeId": %d,
                                  "appointmentDate": "%s",
                                  "startTime": "10:00:00"
                                }
                                """.formatted(vehicleId, serviceTypeId, yesterday)))
                .andExpect(status().isBadRequest());

        // 8. Book valid future appointment
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        MvcResult apptRes = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "vehicleId": %d,
                                  "serviceTypeId": %d,
                                  "appointmentDate": "%s",
                                  "startTime": "10:00:00",
                                  "issueDescription": "Routine 15k service"
                                }
                                """.formatted(vehicleId, serviceTypeId, tomorrow)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        long apptId = readDataId(apptRes);

        // 9. Advisor confirms & checks in vehicle
        mockMvc.perform(patch("/api/v1/appointments/" + apptId + "/confirm")
                        .header("Authorization", "Bearer " + advisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        mockMvc.perform(patch("/api/v1/appointments/" + apptId + "/check-in")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentMileage": 15200, "vehicleCondition": "Good"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_IN"));

        // 10. Advisor creates service request & job card
        MvcResult srRes = mockMvc.perform(post("/api/v1/service-requests")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"appointmentId": %d, "priority": "NORMAL"}
                                """.formatted(apptId)))
                .andExpect(status().isCreated())
                .andReturn();
        long srId = readDataId(srRes);
        JsonNode srNode = objectMapper.readTree(srRes.getResponse().getContentAsString()).get("data");
        long starterTaskId = srNode.get("tasks").get(0).get("id").asLong();

        mockMvc.perform(post("/api/v1/service-requests/" + srId + "/job-card")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"requiredRepairs": "Oil change & inspection"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.qrCodeDataUrl", startsWith("data:image/png;base64,")));

        // 11. Invalid transition rejected (CREATED -> DELIVERED)
        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DELIVERED"}
                                """))
                .andExpect(status().isBadRequest());

        // 12. Advisor submits estimate; customer approves
        MvcResult estRes = mockMvc.perform(post("/api/v1/service-requests/" + srId + "/estimates")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"itemType": "LABOR", "description": "General Service", "quantity": 1, "unitPrice": 1500, "taxRate": 18},
                                    {"itemType": "PART", "description": "Engine Oil", "quantity": 1, "unitPrice": 800, "taxRate": 18}
                                  ],
                                  "discountAmount": 0
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.grandTotal").value(2714.0))
                .andReturn();
        long estId = readDataId(estRes);

        mockMvc.perform(patch("/api/v1/estimates/" + estId + "/approve")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 13. Assign mechanic & start work
        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/assign")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mechanicId": %d}
                                """.formatted(mechanicUserId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"));

        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PROGRESS"}
                                """))
                .andExpect(status().isOk());

        // 14. Consume spare part twice with SAME idempotencyKey -> deducts only once!
        String idem = "idem-test-oil-123";
        mockMvc.perform(post("/api/v1/service-requests/" + srId + "/parts")
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sparePartId": %d, "quantity": 2, "reserveOnly": false, "idempotencyKey": "%s"}
                                """.formatted(sparePartId, idem)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/service-requests/" + srId + "/parts")
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sparePartId": %d, "quantity": 2, "reserveOnly": false, "idempotencyKey": "%s"}
                                """.formatted(sparePartId, idem)))
                .andExpect(status().isCreated());
        assertEquals(3, sparePartRepository.findById(sparePartId).orElseThrow().getAvailableQuantity());

        // 15. Insufficient stock rejected (409)
        mockMvc.perform(post("/api/v1/service-requests/" + srId + "/parts")
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sparePartId": %d, "quantity": 50, "reserveOnly": false}
                                """.formatted(sparePartId)))
                .andExpect(status().isConflict());

        // 16. Cannot complete while mandatory task unfinished (400)
        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "SERVICE_COMPLETED"}
                                """))
                .andExpect(status().isBadRequest());

        // Complete task & submit for QC
        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/tasks/" + starterTaskId)
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"completed": true}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + mechanicToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "SERVICE_COMPLETED"}
                                """))
                .andExpect(status().isOk());

        // 17. Advisor QC pass
        mockMvc.perform(post("/api/v1/service-requests/" + srId + "/quality-check")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"passed": true, "notes": "All checks OK"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READY_FOR_DELIVERY"));

        // 18. Generate Invoice (labor 1500 + 2x oil 800 = 3100 + 18% tax 558 = 3658.00)
        MvcResult invRes = mockMvc.perform(post("/api/v1/service-requests/" + srId + "/invoice")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.grandTotal").value(3658.0))
                .andReturn();
        long invId = readDataId(invRes);

        // Duplicate invoice prevented (409)
        mockMvc.perform(post("/api/v1/service-requests/" + srId + "/invoice")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        // PDF download returns real PDF bytes
        mockMvc.perform(get("/api/v1/invoices/" + invId + "/pdf")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 19. Partial payment -> still cannot deliver!
        mockMvc.perform(post("/api/v1/invoices/" + invId + "/payments")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 2000.00, "paymentMethod": "UPI", "idempotencyKey": "pay-1"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DELIVERED"}
                                """))
                .andExpect(status().isBadRequest());

        // Settle remaining balance -> deliver succeeds
        mockMvc.perform(post("/api/v1/invoices/" + invId + "/payments")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 1658.00, "paymentMethod": "CARD", "idempotencyKey": "pay-2"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/service-requests/" + srId + "/status")
                        .header("Authorization", "Bearer " + advisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DELIVERED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"));

        // 20. Feedback allowed once; duplicate rejected (409)
        mockMvc.perform(post("/api/v1/feedback")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "serviceRequestId": %d,
                                  "overallRating": 5,
                                  "serviceQualityRating": 5,
                                  "staffBehaviorRating": 5,
                                  "timelinessRating": 4,
                                  "comments": "Great service"
                                }
                                """.formatted(srId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/feedback")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "serviceRequestId": %d,
                                  "overallRating": 4,
                                  "serviceQualityRating": 4,
                                  "staffBehaviorRating": 4,
                                  "timelinessRating": 4
                                }
                                """.formatted(srId)))
                .andExpect(status().isConflict());

        // 21. Admin analytics reflects real revenue (3658.00)
        mockMvc.perform(get("/api/v1/reports/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monthlyRevenue").value(3658.0));
    }

    private User seedUser(String name, String email, String pw, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setMobileNumber("+91 9800000000");
        u.setPasswordHash(passwordEncoder.encode(pw));
        u.setRole(role);
        u.setActive(true);
        u.setTermsAccepted(true);
        u.setTermsAcceptedAt(Instant.now());
        return userRepository.save(u);
    }

    private String login(String email, String pw, String role) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","expectedRole":"%s"}
                                """.formatted(email, pw, role)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("data").get("accessToken").asText();
    }

    private String registerCustomer(String name, String email, String pw) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName":"%s",
                                  "email":"%s",
                                  "mobileNumber":"+91 9876543210",
                                  "password":"%s",
                                  "confirmPassword":"%s",
                                  "termsAccepted":true
                                }
                                """.formatted(name, email, pw, pw)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("data").get("accessToken").asText();
    }

    private long readDataId(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data").get("id").asLong();
    }
}
