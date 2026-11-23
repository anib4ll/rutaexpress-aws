package cl.duoc.rutaexpress.shipments.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
public class ShippingPriceService {

    private static final BigDecimal IVA_RATE = new BigDecimal("0.19");
    private static final BigDecimal EXTRA_KG_RATE = new BigDecimal("700");
    private static final Map<String, BigDecimal> BASE_PRICES = Map.of(
            "DOCUMENTOS", new BigDecimal("3500"),
            "PAQUETE", new BigDecimal("5500"),
            "FRAGIL", new BigDecimal("7500"),
            "MUEBLES", new BigDecimal("18000")
    );

    public ShippingPrice calculate(String packageType, BigDecimal weightKg, String serviceType) {
        String normalizedPackage = packageType.toUpperCase();
        String normalizedService = serviceType.toUpperCase();
        BigDecimal basePrice = BASE_PRICES.get(normalizedPackage);
        if (basePrice == null) {
            throw new IllegalArgumentException("Tipo de carga no permitido.");
        }

        BigDecimal extraWeight = weightKg.subtract(BigDecimal.ONE).max(BigDecimal.ZERO);
        BigDecimal net = basePrice.add(extraWeight.multiply(EXTRA_KG_RATE));
        if ("EXPRESS".equals(normalizedService)) {
            net = net.multiply(new BigDecimal("1.40"));
        }

        net = net.setScale(0, RoundingMode.HALF_UP);
        BigDecimal tax = net.multiply(IVA_RATE).setScale(0, RoundingMode.HALF_UP);
        BigDecimal total = net.add(tax);

        return new ShippingPrice(net, tax, total, assignVehicle(normalizedPackage, weightKg));
    }

    private String assignVehicle(String packageType, BigDecimal weightKg) {
        if ("DOCUMENTOS".equals(packageType) && weightKg.compareTo(new BigDecimal("5")) <= 0) {
            return "MOTOCICLETA";
        }
        if (!"MUEBLES".equals(packageType) && weightKg.compareTo(new BigDecimal("30")) <= 0) {
            return "FURGON";
        }
        return "CAMION";
    }

    public record ShippingPrice(
            BigDecimal subtotal,
            BigDecimal tax,
            BigDecimal total,
            String assignedVehicle) {
    }
}
