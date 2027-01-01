package com.relay.backend.security;

import com.relay.backend.entity.AppSettings;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Component
public class ApiTokenAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private AppSettings appSettings;
    @Autowired
    private AuthenticationEntryPoint authenticationEntryPoint;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        // No token: continue. Protected endpoints will be rejected
        // by Spring Security's authorization mechanism.
        // Only accept Bearer authentication.
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Token received
        String token = header.substring(7);
        // Token to match with
        String configureToken = appSettings.getApiToken();

        boolean validToken = !token.isBlank() &&
                MessageDigest.isEqual(
                        token.getBytes(StandardCharsets.UTF_8),
                        configureToken.getBytes(StandardCharsets.UTF_8)
                );

        // If token is invalid
        if (!validToken) {
            SecurityContextHolder.clearContext();

            authenticationEntryPoint.commence(
                    request,
                    response,
                    new BadCredentialsException("Invalid Api Token")
            );
            return;
        }

        // If valid, grant authority. No credentials because no login yet
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "api-token-client",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_API_CLIENT"))
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    // Webhooks will have their own authentication mechanism
    @Override
    protected boolean shouldNotFilter (HttpServletRequest request) {
        return request.getServletPath().startsWith("/webhooks/");
    }
}
