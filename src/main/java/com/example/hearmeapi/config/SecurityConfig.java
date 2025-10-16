package com.example.hearmeapi.config;

import com.example.hearmeapi.security.FirebaseAuthenticationFilter; // Crearemos esta clase después
import com.google.firebase.auth.FirebaseAuth; // Para inyectar si es necesario
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer; // Para CSRF
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration // Indica que es una clase de configuración de Spring
@EnableWebSecurity // Habilita la seguridad web de Spring
public class SecurityConfig {

    // Inyecta tu filtro personalizado (lo crearemos en el siguiente paso)
    // Si FirebaseAuthenticationFilter no es un @Component, necesitarás crearlo aquí
    // private final FirebaseAuthenticationFilter firebaseAuthenticationFilter;

    // public SecurityConfig(FirebaseAuthenticationFilter firebaseAuthenticationFilter) {
    //     this.firebaseAuthenticationFilter = firebaseAuthenticationFilter;
    // }
    // Alternativa: Si FirebaseAuthenticationFilter es un @Component:
    @Autowired
    private FirebaseAuthenticationFilter firebaseAuthenticationFilter;


    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // Deshabilitar CSRF porque usaremos tokens (común en APIs REST)
                .csrf(AbstractHttpConfigurer::disable)
                // Configurar la política de creación de sesiones como STATELESS (no se crean sesiones HTTP)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Configurar las reglas de autorización para las rutas
                .authorizeHttpRequests(authorize -> authorize
                        // Permitir acceso sin autenticación al endpoint de health check
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        // Permitir acceso sin autenticación al endpoint de Swagger/OpenAPI si lo usas
                        // .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Todos los demás endpoints bajo /api/** requieren autenticación
                        .requestMatchers("/api/**").authenticated()

                        // Cualquier otra petición no definida explícitamente será denegada (opcional, por defecto es así)
                        .anyRequest().denyAll() // O .authenticated() si quieres que todo por defecto requiera auth
                )
                // Añadir nuestro filtro personalizado ANTES del filtro estándar de autenticación por usuario/contraseña
                .addFilterBefore(firebaseAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}