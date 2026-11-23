package cl.duoc.rutaexpress.bff.security;

/**
 * Nombres de los App Roles declarados en Microsoft Entra ID.
 *
 * Spring agrega internamente el prefijo ROLE_ mediante JwtRoleConverter,
 * por eso estos valores se utilizan sin dicho prefijo en hasRole/hasAnyRole.
 */
public final class ApplicationRoles {

    public static final String ADMIN = "Shipment.Admin";
    public static final String OPERATOR = "Shipment.Operator";
    public static final String COURIER = "Shipment.Courier";

    private ApplicationRoles() {
    }
}
