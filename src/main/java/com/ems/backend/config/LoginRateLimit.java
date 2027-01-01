package com.ems.backend.config;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import com.ems.backend.common.response.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class LoginRateLimit extends OncePerRequestFilter {
    private final ObjectMapper mapper;
    private final int limit;
    private final Map<String, Integer> attempts = new HashMap<>();
    private long minute;

    LoginRateLimit(ObjectMapper mapper, @Value("${EMS_AUTH_REQUESTS_PER_MINUTE:60}") int limit) {
        this.mapper = mapper;
        this.limit = limit;
    }

    private synchronized boolean allow(String address) {
        long now = System.currentTimeMillis() / 60000;
        if (minute != now) {
            attempts.clear();
            minute = now;
        }
        if (attempts.size() >= 10000 && !attempts.containsKey(address)) return false;
        return attempts.merge(address, 1, Integer::sum) <= limit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (request.getMethod().equals("POST") && path.matches(".*/auth/(login|refresh)/?")
                && !allow(request.getRemoteAddr())) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType("application/json");
            mapper.writeValue(response.getOutputStream(),
                    ApiResponse.failure("Too many attempts. Please try again in a minute.", path));
            return;
        }
        chain.doFilter(request, response);
    }
}
