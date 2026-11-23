package cl.duoc.rutaexpress.shipments.service;

import cl.duoc.rutaexpress.shipments.dto.DashboardResponse;
import cl.duoc.rutaexpress.shipments.dto.DashboardResponse.CourierPerformance;
import cl.duoc.rutaexpress.shipments.dto.DashboardResponse.DistributionItem;
import cl.duoc.rutaexpress.shipments.dto.DashboardResponse.MonthlyTrend;
import cl.duoc.rutaexpress.shipments.model.Shipment;
import cl.duoc.rutaexpress.shipments.repository.ShipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ShipmentDashboardService {

    private final ShipmentRepository shipmentRepository;

    public ShipmentDashboardService(ShipmentRepository shipmentRepository) {
        this.shipmentRepository = shipmentRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse buildDashboard(LocalDate from, LocalDate to) {
        LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : null;
        LocalDateTime toExclusive = to != null ? to.plusDays(1).atStartOfDay() : null;

        List<Shipment> shipments = shipmentRepository.findAll().stream()
                .filter(shipment -> fromDateTime == null ||
                        !shipment.getCreatedAt().isBefore(fromDateTime))
                .filter(shipment -> toExclusive == null ||
                        shipment.getCreatedAt().isBefore(toExclusive))
                .toList();

        long created = countStatus(shipments, "CREADO");
        long inTransit = countStatus(shipments, "EN_TRANSITO");
        long delivered = countStatus(shipments, "ENTREGADO");
        long unassigned = shipments.stream()
                .filter(shipment -> shipment.getAssignedCourierEmail() == null ||
                        shipment.getAssignedCourierEmail().isBlank())
                .count();

        BigDecimal registeredServiceValue = sumServiceValue(shipments);
        BigDecimal deliveredServiceValue = sumServiceValue(shipments.stream()
                .filter(shipment -> "ENTREGADO".equals(shipment.getStatus()))
                .toList());
        BigDecimal averageTicket = shipments.isEmpty()
                ? BigDecimal.ZERO
                : registeredServiceValue.divide(
                        BigDecimal.valueOf(shipments.size()), 0, RoundingMode.HALF_UP);

        double deliveryRate = percentage(delivered, shipments.size());
        double averageDeliveryHours = averageDeliveryHours(shipments);

        return new DashboardResponse(
                shipments.size(), created, inTransit, delivered, unassigned,
                registeredServiceValue, deliveredServiceValue, averageTicket,
                deliveryRate, averageDeliveryHours,
                monthlyTrend(shipments, from, to),
                distribution(shipments, Shipment::getDestinationRegion, "Sin region"),
                distribution(shipments, Shipment::getServiceType, "Sin modalidad"),
                courierPerformance(shipments));
    }

    private long countStatus(List<Shipment> shipments, String status) {
        return shipments.stream().filter(shipment -> status.equals(shipment.getStatus())).count();
    }

    private BigDecimal sumServiceValue(List<Shipment> shipments) {
        return shipments.stream()
                .map(Shipment::getTotalPrice)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private double averageDeliveryHours(List<Shipment> shipments) {
        List<Long> durations = shipments.stream()
                .filter(shipment -> shipment.getCreatedAt() != null && shipment.getDeliveredAt() != null)
                .map(shipment -> Duration.between(
                        shipment.getCreatedAt(), shipment.getDeliveredAt()).toMinutes())
                .filter(minutes -> minutes >= 0)
                .toList();
        if (durations.isEmpty()) {
            return 0;
        }
        double hours = durations.stream().mapToLong(Long::longValue).average().orElse(0) / 60.0;
        return roundOneDecimal(hours);
    }

    private List<MonthlyTrend> monthlyTrend(
            List<Shipment> shipments,
            LocalDate from,
            LocalDate to) {

        YearMonth endMonth = to != null ? YearMonth.from(to) : YearMonth.now();
        YearMonth startMonth = from != null ? YearMonth.from(from) : endMonth.minusMonths(5);
        if (ChronoUnit.MONTHS.between(startMonth, endMonth) > 11) {
            startMonth = endMonth.minusMonths(11);
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yyyy", new Locale("es", "CL"));
        List<MonthlyTrend> trend = new ArrayList<>();
        for (YearMonth month = startMonth; !month.isAfter(endMonth); month = month.plusMonths(1)) {
            YearMonth currentMonth = month;
            List<Shipment> monthlyShipments = shipments.stream()
                    .filter(shipment -> shipment.getCreatedAt() != null &&
                            YearMonth.from(shipment.getCreatedAt()).equals(currentMonth))
                    .toList();
            String label = currentMonth.format(formatter);
            label = label.substring(0, 1).toUpperCase() + label.substring(1);
            trend.add(new MonthlyTrend(
                    currentMonth.toString(), label, monthlyShipments.size(),
                    sumServiceValue(monthlyShipments)));
        }
        return trend;
    }

    private List<DistributionItem> distribution(
            List<Shipment> shipments,
            Function<Shipment, String> classifier,
            String emptyLabel) {

        Map<String, List<Shipment>> groups = shipments.stream().collect(Collectors.groupingBy(
                shipment -> normalizedLabel(classifier.apply(shipment), emptyLabel)));

        return groups.entrySet().stream()
                .map(entry -> new DistributionItem(
                        entry.getKey(), entry.getValue().size(), sumServiceValue(entry.getValue())))
                .sorted((left, right) -> Long.compare(right.count(), left.count()))
                .toList();
    }

    private List<CourierPerformance> courierPerformance(List<Shipment> shipments) {
        Map<String, List<Shipment>> couriers = shipments.stream()
                .filter(shipment -> shipment.getAssignedCourierEmail() != null &&
                        !shipment.getAssignedCourierEmail().isBlank())
                .collect(Collectors.groupingBy(
                        shipment -> shipment.getAssignedCourierEmail().trim().toLowerCase()));

        return couriers.entrySet().stream()
                .map(entry -> {
                    List<Shipment> assigned = entry.getValue();
                    long pending = countStatus(assigned, "CREADO");
                    long inTransit = countStatus(assigned, "EN_TRANSITO");
                    long delivered = countStatus(assigned, "ENTREGADO");
                    return new CourierPerformance(
                            entry.getKey(), assigned.size(), pending, inTransit, delivered,
                            percentage(delivered, assigned.size()));
                })
                .sorted((left, right) -> Long.compare(right.delivered(), left.delivered()))
                .toList();
    }

    private String normalizedLabel(String value, String emptyLabel) {
        return value == null || value.isBlank() ? emptyLabel : value.trim();
    }

    private double percentage(long value, long total) {
        return total == 0 ? 0 : roundOneDecimal(value * 100.0 / total);
    }

    private double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
