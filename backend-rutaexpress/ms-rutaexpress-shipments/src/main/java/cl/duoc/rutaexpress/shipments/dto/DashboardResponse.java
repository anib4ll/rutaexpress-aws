package cl.duoc.rutaexpress.shipments.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        long totalShipments,
        long createdShipments,
        long inTransitShipments,
        long deliveredShipments,
        long unassignedShipments,
        BigDecimal registeredServiceValue,
        BigDecimal deliveredServiceValue,
        BigDecimal averageTicket,
        double deliveryRate,
        double averageDeliveryHours,
        List<MonthlyTrend> monthlyTrend,
        List<DistributionItem> byRegion,
        List<DistributionItem> byServiceType,
        List<CourierPerformance> courierPerformance) {

    public record DistributionItem(String label, long count, BigDecimal registeredValue) { }

    public record MonthlyTrend(
            String period,
            String label,
            long count,
            BigDecimal registeredValue) { }

    public record CourierPerformance(
            String email,
            long assigned,
            long pending,
            long inTransit,
            long delivered,
            double completionRate) { }
}
