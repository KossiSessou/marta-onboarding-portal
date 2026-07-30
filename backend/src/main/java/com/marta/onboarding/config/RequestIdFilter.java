package com.marta.onboarding.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Correlates a response, its log lines, and the error the caller saw.
 *
 * §7 asks for a consistent error envelope with {@code X-Request-Id}. Neither existed: the handler
 * emitted no request id and {@code handleGeneral} discarded the exception entirely, so a production
 * 500 left nothing to trace it by.
 */
@Component
@Order(0)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Honour an inbound id so a request can be followed across the proxy, but cap the length
        // so a caller cannot inject arbitrary content into our logs.
        String incoming = request.getHeader(HEADER);
        String requestId = (incoming != null && !incoming.isBlank())
            ? incoming.replaceAll("[^A-Za-z0-9-]", "").substring(0, Math.min(incoming.length(), 64))
            : UUID.randomUUID().toString();

        MDC.put(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    /** The current request's id, for inclusion in an error body. */
    public static String current() {
        String id = MDC.get(MDC_KEY);
        return id != null ? id : "unknown";
    }
}
