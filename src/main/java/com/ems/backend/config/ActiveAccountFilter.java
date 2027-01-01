package com.ems.backend.config;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ems.backend.auth.AuthUser;
import com.ems.backend.auth.AuthUserRepository;
import com.ems.backend.auth.AuthenticatedUser;
import com.ems.backend.common.response.ApiResponse;
import com.ems.backend.user.UserStatus;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

final class ActiveAccountFilter extends OncePerRequestFilter {

    private final AuthUserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;
    private final ObjectMapper objectMapper;

    ActiveAccountFilter(
            AuthUserRepository userRepository,
            SecurityContextRepository securityContextRepository,
            ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AuthenticatedUser principal) {
            AuthUser account = userRepository.findById(principal.id()).orElse(null);
            if (account == null || account.getStatus() != UserStatus.ACTIVE
                    || account.getCredentialVersion() != principal.credentialVersion()) {
                SecurityContextHolder.clearContext();
                if (request.getSession(false) != null) {
                    request.getSession(false).invalidate();
                }
                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                objectMapper.writeValue(
                        response.getOutputStream(),
                        ApiResponse.failure("Authentication required.", request.getRequestURI()));
                return;
            }
            if (account.getRole() != principal.role()
                    || !java.util.Objects.equals(account.getEmployeeId(), principal.employeeId())) {
                AuthenticatedUser refreshed = new AuthenticatedUser(
                        account.getId(),
                        account.getFullName(),
                        account.getEmail(),
                        account.getRole(),
                        account.getEmployeeId(), account.getCredentialVersion());
                SecurityContext context = SecurityContextHolder.getContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(
                        refreshed,
                        null,
                        refreshed.getAuthorities()));
                securityContextRepository.saveContext(context, request, response);
            }
        }
        filterChain.doFilter(request, response);
    }
}
