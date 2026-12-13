package com.alberto.paymentsystem.core.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProblemAuthEntryPoint implements AuthenticationEntryPoint {

    private static final URI UNAUTHORIZED_TYPE = URI.create("https://api.paymentsystem.com/errors/unauthorized");
    private final JsonMapper jsonMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED, "Autenticação necessária ou inválida.");
        problem.setTitle("Não autorizado");
        problem.setType(UNAUTHORIZED_TYPE);
        problem.setProperty("timestamp", Instant.now());

        try {
            problem.setInstance(URI.create(request.getRequestURI()));
        } catch (IllegalArgumentException exception){
            log.debug("Ignorando URI inválido para o campo 'instance' do ProblemDetail");
        }

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);

    }
}
