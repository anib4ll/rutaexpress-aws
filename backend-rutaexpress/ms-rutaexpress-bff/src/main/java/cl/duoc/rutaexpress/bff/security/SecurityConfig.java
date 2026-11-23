package cl.duoc.rutaexpress.bff.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import static cl.duoc.rutaexpress.bff.security.ApplicationRoles.ADMIN;
import static cl.duoc.rutaexpress.bff.security.ApplicationRoles.COURIER;
import static cl.duoc.rutaexpress.bff.security.ApplicationRoles.OPERATOR;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String TENANT_ID = "d9ab0be1-7766-4967-8d06-2314dcb17071";
    private static final String CLIENT_ID = "d7a86866-e36e-4142-91cc-aba754562988";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/public/shipments/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/shipments/dashboard").hasRole(ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/shipments/deliveries/**").hasRole(COURIER)
                .requestMatchers(HttpMethod.PATCH, "/api/shipments/deliveries/**").hasRole(COURIER)
                .requestMatchers(HttpMethod.GET, "/api/shipments/**").hasAnyRole(ADMIN, OPERATOR)
                .requestMatchers(HttpMethod.POST, "/api/shipments/**").hasAnyRole(ADMIN, OPERATOR)
                .requestMatchers(HttpMethod.PATCH, "/api/shipments/**").hasRole(ADMIN)
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
            );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of(
            "http://localhost",
            "http://127.0.0.1",
            "http://localhost:4200",
            "http://127.0.0.1:4200",
            "https://*.cloudfront.net",
            "https://*.sslip.io"
        ));
        config.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS", "HEAD"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new JwtRoleConverter());
        return converter;
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        String jwkSetUri = "https://login.microsoftonline.com/" + TENANT_ID + "/discovery/v2.0/keys";
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

        OAuth2TokenValidator<Jwt> issuerValidator = token -> {
            String issuer = token.getClaimAsString(JwtClaimNames.ISS);
            if (issuer != null && issuer.contains(TENANT_ID)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Emisor invalido: " + issuer, null)
            );
        };

        OAuth2TokenValidator<Jwt> audienceValidator = token -> {
            List<String> audiences = token.getAudience();
            if (audiences != null && audiences.stream().anyMatch(aud -> aud.contains(CLIENT_ID))) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Audience no coincide con el recurso: " + audiences, null)
            );
        };

        DelegatingOAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(),
            issuerValidator,
            audienceValidator
        );

        jwtDecoder.setJwtValidator(validator);
        return jwtDecoder;
    }
}
