package com.denguard.shared.web;

import com.denguard.shared.error.ApiErrorFactory;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Identificador de correlação: aceita {@code X-Request-Id} do cliente se for seguro, senão gera um UUID.
 * Fica no MDC durante a requisição e volta no cabeçalho da resposta. Roda antes de todos os filtros,
 * inclusive os de segurança, para que até um 401 tenha identificador.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    /** Cabeçalho de correlação aceito na requisição e devolvido na resposta. */
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    private static final Pattern SAFE_ID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String received = request.getHeader(REQUEST_ID_HEADER);
        String requestId = received != null && SAFE_ID.matcher(received).matches()
                ? received
                : UUID.randomUUID().toString();
        MDC.put(ApiErrorFactory.REQUEST_ID_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(ApiErrorFactory.REQUEST_ID_KEY);
        }
    }
}
