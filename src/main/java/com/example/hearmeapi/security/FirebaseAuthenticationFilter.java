package com.example.hearmeapi.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User; // User de Spring Security
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component; // Marca como componente de Spring
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;

@Component // Para que Spring lo detecte y se pueda inyectar en SecurityConfig
public class FirebaseAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String idToken = authorizationHeader.substring(7); // Extrae el token después de "Bearer "
            try {
                // Verifica el ID Token usando Firebase Admin SDK
                FirebaseToken decodedToken = FirebaseAuth.getInstance().verifyIdToken(idToken);
                String uid = decodedToken.getUid();
                String email = decodedToken.getEmail();

                // Si el token es válido, crea un objeto de autenticación de Spring Security
                // Usamos el email como "username" para Spring Security y el UID como "password" (no se usa para validar)
                // El tercer argumento son las autoridades/roles, por ahora una lista vacía.
                UserDetails userDetails = User.builder()
                        .username(uid) // <-- ¡UID aquí!
                        .password("")
                        .authorities(new ArrayList<>())
                        .build();

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                // Establece la autenticación en el contexto de seguridad de Spring
                SecurityContextHolder.getContext().setAuthentication(authentication);

                // Imprime log de éxito (opcional)
                System.out.println("Firebase Token verificado para UID: " + uid + ", Email: " + email);

            } catch (Exception e) {
                // Si el token no es válido o hay un error, limpia el contexto de seguridad
                SecurityContextHolder.clearContext();
                System.err.println("Error al verificar Firebase ID Token: " + e.getMessage());
                // Puedes enviar una respuesta 401/403 aquí directamente si quieres,
                // pero Spring Security también lo hará si la autenticación no se establece.
                // response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                // return;
            }
        } else {
            System.out.println("No se encontró cabecera Authorization con Bearer token.");
        }

        // Continúa con la cadena de filtros
        filterChain.doFilter(request, response);
    }
}
