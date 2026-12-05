package com.proyectogrado.plataforma.auth.Config;

import com.proyectogrado.plataforma.auth.Jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationProvider authenticationProvider;
    private final CorsConfigurationSource corsConfigurationSource; // Inyecta la configuración de CORS

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource)) // Usa la configuración de CORS personalizada
                .authorizeHttpRequests(authRequest -> authRequest
                        .requestMatchers("/auth/**", "/api/v1/demo").permitAll() // Permite acceso sin autenticación a estas rutas
                        .requestMatchers(HttpMethod.GET, "/media/experiences/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/media/files/**").permitAll()
                        .requestMatchers("/api/study-dashboard/**").hasAnyAuthority("ADMIN", "TEACHER")
                        .anyRequest().authenticated() // El resto de las rutas requieren autenticación
                )
                .headers(headers -> headers.frameOptions().disable())
                .sessionManagement(sessionManager -> sessionManager
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}