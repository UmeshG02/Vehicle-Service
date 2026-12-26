package com.autocare360.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ReportDtos {

    private ReportDtos() {}

    public record CustomerDashboardSummary(
            long totalVehicles,
            long upcomingAppointments,
            long activeServiceRequests,
            long completedServices,
            long pendingInvoices,
            long upcomingReminders,
            List<ServiceDtos.ServiceRequestResponse> recentActivities
    ) {}

    public record AdminDashboardSummary(
            long totalCustomers,
            long totalVehicles,
            long todaysAppointments,
            long activeServiceRequests,
            long completedServices,
            long pendingServices,
            long availableMechanics,
            BigDecimal monthlyRevenue,
            BigDecimal outstandingPayments,
            long lowStockParts,
            double averageRating,
            double averageCompletionHours
    ) {}

    public record NameValuePoint(String name, long count) {}
    public record RevenuePoint(String period, BigDecimal collectedRevenue, BigDecimal invoicedRevenue) {}
    public record MechanicMetric(String mechanicName, String specialization, long activeJobs, long completedJobs, boolean available) {}
    public record PartConsumptionPoint(Long partId, String sku, String name, long consumedQuantity) {}

    public record RevenueReport(
            BigDecimal totalCollected,
            BigDecimal totalInvoiced,
            BigDecimal totalOutstanding,
            List<RevenuePoint> series,
            Map<String, Long> paymentStatusDistribution
    ) {}

    public record ServiceReport(
            long totalRequests,
            List<NameValuePoint> byStatus,
            List<NameValuePoint> byServiceType,
            List<NameValuePoint> appointmentTrends
    ) {}

    public record InventoryReport(
            long totalParts,
            long lowStockCount,
            long outOfStockCount,
            BigDecimal totalValuationPurchase,
            BigDecimal totalValuationRetail,
            List<PartConsumptionPoint> topConsumed
    ) {}

    public record FeedbackReport(
            long totalReviews,
            double averageOverall,
            double averageQuality,
            double averageBehavior,
            double averageTimeliness,
            List<NameValuePoint> ratingDistribution
    ) {}
}
