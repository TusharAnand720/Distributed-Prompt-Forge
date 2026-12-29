package com.promptforge.api_gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.promptforge.api_gateway.config.SecurityProperties;
import com.promptforge.api_gateway.error.ApiError;
import com.promptforge.api_gateway.service.JwtGatewayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
public class GatewayJwtAuthFilter implements GlobalFilter, Ordered {

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final SecurityProperties securityProperties;
    private final JwtGatewayService jwtGatewayService;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        log.info("Requested path: {}", path);

        String internalToken = request.getHeaders().getFirst("X-Internal-Token");
        if (internalToken != null && internalToken.startsWith("Bearer ")) {
            try {
                jwtGatewayService.validateServiceToken(internalToken.substring(7));
                log.info("Internal service token validated for path : {}", path);
                return chain.filter(exchange);
            } catch (Exception e) {
                log.error("Internal service token validation failed for path : {}", path);
                return sendErrorResponse(exchange, HttpStatus.UNAUTHORIZED, e.getMessage());
            }
        }

        boolean isPublic = securityProperties.getPublicRoutes()
                .stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));

        if (isPublic) {
            return chain.filter(exchange);
        }

        String authorization = request.getHeaders().getFirst("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            String info = "Missing or Invalid Authorization header";
            log.error(info);
            return sendErrorResponse(exchange, HttpStatus.UNAUTHORIZED, info);
        }

        String token = authorization.substring(7);
        try {
            jwtGatewayService.validateToken(token);
            log.info("Jwt token validated for path : {}", path);
        } catch (Exception e) {
            log.error("Jwt validation failed for path : {}", path);
            return sendErrorResponse(exchange, HttpStatus.UNAUTHORIZED, e.getMessage());
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -1;
    }

    private Mono<Void> sendErrorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

        ApiError apiError = new ApiError(status, message);

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(apiError);
            DataBuffer dataBuffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(dataBuffer));
        } catch (Exception e) {
            log.error("Error serializing gateway error");
            return exchange.getResponse().setComplete();
        }
    }
}
