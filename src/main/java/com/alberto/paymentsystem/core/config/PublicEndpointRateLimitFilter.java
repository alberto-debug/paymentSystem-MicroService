package com.alberto.paymentsystem.core.config;


import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor
public class PublicEndpointRateLimitFilter extends OncePerRequestFilter {

    private static final URI TOO_MANY_REQUESTS_TYPE = URI.create("https://api.paymentsystem.com/errors/too-many-requests");
    private static final URI SERVICE_UNAVAILABLE_TYPE = URI.create("https://api.paymentsystem.com/errors/service-unavailable");
    private static final String KEY_PREFIX = "payflow:ratelimit:public:";
    private static final int MAX_REQUESTS = 5;
    private static final int WINDOW_SECONDS = 60;
    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT;

    static {
        RATE_LIMIT_SCRIPT = new DefaultRedisScript<>();
        RATE_LIMIT_SCRIPT.setScriptText("""
                local current = redis.call('INCR', KEYS[1])
                if current == 1 then
                    redis.call('EXPIRE', KEYS[1], ARGV[1])
                end
                return current
                """);
        RATE_LIMIT_SCRIPT.setResultType(Long.class);
    }

    private final StringRedisTemplate stringRedisTemplate;
    private final JsonMapper jsonMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/public/")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Long count;
        String key = KEY_PREFIX + request.getRemoteAddr();

        try {
            count = stringRedisTemplate.execute(RATE_LIMIT_SCRIPT, List.of(key), String.valueOf(WINDOW_SECONDS));
        } catch (DataAccessException ex) {
            log.error("Falha ao consultar Redis para rate limiting; requisição recusada (fail-closed)", ex);
            writeProblem(
                    request,
                    response,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    SERVICE_UNAVAILABLE_TYPE,
                    "Serviço temporariamente indisponível",
                    "Não foi possível processar a requisição no momento. Tente novamente em instantes."
            );
            return;
        }

        if (count != null && count > MAX_REQUESTS) {
            long retryAfterSeconds = resolveRetryAfterSeconds(key);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            writeProblem(
                    request,
                    response,
                    HttpStatus.TOO_MANY_REQUESTS,
                    TOO_MANY_REQUESTS_TYPE,
                    "Muitas requisições",
                    "Limite de requisições excedido. Tente novamente em " + retryAfterSeconds + " segundos."
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private long resolveRetryAfterSeconds(String key) {
        try {
            Long expireTime = stringRedisTemplate.getExpire(key, TimeUnit.SECONDS);
            if (expireTime == null || expireTime < 0) {
                return WINDOW_SECONDS;
            }
            return expireTime == 0 ? 1L : expireTime;
        } catch (DataAccessException ex) {
            log.warn("Falha ao consultar TTL no Redis para Retry-After; usando janela padrão", ex);
            return WINDOW_SECONDS;
        }
    }

    private void writeProblem(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            URI type,
            String title,
            String detail
    ) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(type);
        problem.setProperty("timestamp", Instant.now());

        try {
            problem.setInstance(URI.create(request.getRequestURI()));
        } catch (IllegalArgumentException exception) {
            log.debug("Ignorando URI inválido para o campo 'instance' do ProblemDetail");
        }

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}
