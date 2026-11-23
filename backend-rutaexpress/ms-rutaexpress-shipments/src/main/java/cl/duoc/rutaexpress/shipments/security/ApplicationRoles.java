package cl.duoc.rutaexpress.shipments.security;

/**
 * Nombres de los App Roles declarados en Microsoft Entra ID.
 */
public final class ApplicationRoles {

    public static final String ADMIN = "Shipment.Admin";
    public static final String OPERATOR = "Shipment.Operator";
    public static final String COURIER = "Shipment.Courier";

    private ApplicationRoles() {
    }
}
