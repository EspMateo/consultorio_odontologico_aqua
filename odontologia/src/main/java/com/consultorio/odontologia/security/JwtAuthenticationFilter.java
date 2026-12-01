package com.consultorio.odontologia.security;

import com.consultorio.odontologia.entity.Usuario;
import com.consultorio.odontologia.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Lee el header "Authorization: Bearer <token>" de cada request y valida el JWT.
 * Además de la firma, verifica contra la base que el usuario siga existiendo y
 * que no haya cerrado sesión después de emitido el token (tokenVersion). El rol
 * se toma de la base, así un cambio de rol aplica en el siguiente request.
 * Un usuario dado de baja (activo=false) no queda autenticado aunque su token sea válido.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            Claims claims = jwtUtil.validarYExtraer(authHeader.substring(7));

            if (claims != null) {
                Long userId = claims.get("userId", Long.class);
                Integer ver = claims.get("ver", Integer.class);
                Optional<Usuario> usuario = userId == null ? Optional.empty() : usuarioRepository.findById(userId);

                if (usuario.isPresent() && ver != null && ver == usuario.get().getTokenVersionEfectiva()
                        && usuario.get().isActivoEfectivo()) {
                    // Contraseña temporal (alta manual o reseteo): solo puede usar /api/auth/** hasta cambiarla
                    if (usuario.get().isDebeCambiarPasswordEfectivo()
                            && !request.getRequestURI().startsWith("/api/auth/")) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"error\":\"Tenés que cambiar la contraseña\",\"debeCambiarPassword\":true}");
                        return;
                    }
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    usuario.get().getEmail(),
                                    null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + usuario.get().getRolEfectivo().name()))
                            );
                    authentication.setDetails(userId);

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
