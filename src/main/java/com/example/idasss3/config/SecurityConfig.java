package com.example.idasss3.config;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configures HTTP security for the application. All endpoints require JWT-based
 * authentication, except for a basic health check. The JWT is validated
 * automatically using the issuer-uri property defined in application.properties.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String CONSULTA_ROLE_CLAIM = "extension_consultaRole";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for simplicity; API Gateway or other layers should
            // provide CSRF protection for browser-based clients.
            .csrf(csrf -> csrf.disable())
            // Authorize HTTP requests
            .authorizeHttpRequests(auth -> auth
                // Allow unauthenticated access to health endpoint
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                // Only users with extension_consultaRole=profesor can query S3
                .requestMatchers(HttpMethod.GET, "/s3/files").hasRole("profesor")
                // All other endpoints require authentication
                .anyRequest().authenticated())
            // Configure the application as an OAuth2 resource server using JWT
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        // Indica a Spring Security que los permisos se obtienen desde nuestro claim personalizado.
        converter.setJwtGrantedAuthoritiesConverter(this::extractAuthoritiesFromConsultaRole);
        return converter;
    }

    private Collection<GrantedAuthority> extractAuthoritiesFromConsultaRole(Jwt jwt) {
        // Lee el claim creado en Azure AD B2C, por ejemplo: extension_consultaRole=profesor.
        Object claim = jwt.getClaim(CONSULTA_ROLE_CLAIM);

        if (claim instanceof String role && !role.isBlank()) {
            // Convierte "profesor" en "ROLE_profesor" para poder usar hasRole("profesor").
            return List.of(new SimpleGrantedAuthority("ROLE_" + role.trim().toLowerCase()));
        }

        if (claim instanceof Collection<?> roles) {
            // Soporta el caso en que Azure envie varios roles dentro del mismo claim.
            return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(role -> !role.isBlank())
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.trim().toLowerCase()))
                .collect(Collectors.toList());
        }

        // Si el token no trae el claim, el usuario queda autenticado pero sin rol de aplicacion.
        return List.of();
    }
}
