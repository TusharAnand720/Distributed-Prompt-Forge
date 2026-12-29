package com.promptforge.common_lib.security;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.Collection;

@AutoConfiguration
public class SharedSecurityAutoConfig {

    @Bean
    public AuthUtil authUtil() {
        return new AuthUtil();
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter(AuthUtil authUtil, @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        return new JwtAuthFilter(authUtil, handlerExceptionResolver);
    }

    @Bean
    public JwtInternalServiceAuthFilter jwtInternalServiceAuthFilter(AuthUtil authUtil, @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        return new JwtInternalServiceAuthFilter(authUtil, handlerExceptionResolver);
    }

    @Bean
    public RequestInterceptor requestInterceptor(AuthUtil authUtil, @Value("${spring.application.name}") String serviceName) {
        return requestTemplate -> {
            Long actingUserId = extractLongHeader(requestTemplate, "X-Acting-User-Id");
            if (actingUserId != null) {
                requestTemplate.removeHeader("X-Acting-User-Id");
            }

            requestTemplate.header("X-Internal-Token", "Bearer " + authUtil.generateServiceToken(serviceName, actingUserId));
        };
    }

    private Long extractLongHeader(RequestTemplate requestTemplate, String headerName) {
        Collection<String> values = requestTemplate.headers().get(headerName);
        if (values == null || values.isEmpty()) {
            return null;
        }
        return Long.parseLong(values.iterator().next());
    }
}
