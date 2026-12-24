package com.example.elearningbackend.security.filter;

import com.example.elearningbackend.security.service.BlockedUserRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/** Runs after the token has been verified. A valid token of a blocked user is refused with 401. */
public class BlockedUserFilter extends OncePerRequestFilter {

    private final BlockedUserRegistry registry;

    public BlockedUserFilter(BlockedUserRegistry registry) {
        this.registry = registry;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            try {
                long userId = Long.parseLong(jwtAuth.getToken().getSubject());
                if (registry.isBlocked(userId)) {
                    SecurityContextHolder.clearContext();
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.getWriter().write("{\"status\":401,\"message\":\"Account is not active\"}");
                    return;
                }
            } catch (NumberFormatException ignored) {
                // not one of our tokens: let the normal rules decide
            }
        }
        chain.doFilter(request, response);
    }
}