package com.utn.chapterone.config;

import com.utn.chapterone.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter
    ) throws Exception {
        String[] catalogo = {
                "/api/libros/**",
                "/api/autores/**",
                "/api/generos/**",
                "/api/sagas/**"
        };

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            String path = request.getRequestURI() != null
                                    ? request.getRequestURI().replace("\"", "\\\"")
                                    : "";
                            response.getWriter().write(
                                    "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Tu sesión expiró o no estás autenticado. Iniciá sesión nuevamente.\",\"path\":\""
                                            + path
                                            + "\"}"
                            );
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            String path = request.getRequestURI() != null
                                    ? request.getRequestURI().replace("\"", "\\\"")
                                    : "";
                            response.getWriter().write(
                                    "{\"status\":403,\"error\":\"Forbidden\",\"message\":\"No tienes permisos suficientes para realizar esta acción.\",\"path\":\""
                                            + path
                                            + "\"}"
                            );
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        // Nivel 1: Invitados y público general
                        .requestMatchers("/api/auth/**", "/images/**", "/uploads/**", "/error").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, catalogo).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/clubes").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/clubes/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/resenas/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/posteos").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/posteos/club/*", "/api/posteos/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/historiales").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/historiales/club/*", "/api/historiales/*").permitAll()
                        // Nivel 3: Modificación del catálogo restringida a Administradores
                        .requestMatchers(HttpMethod.POST, catalogo).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, catalogo).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, catalogo).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, catalogo).hasRole("ADMIN")
                        // Nivel 2: Cualquier otra petición requiere autenticación
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:5173}") List<String> allowedOrigins
    ) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
