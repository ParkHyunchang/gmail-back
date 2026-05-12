package com.hyunchang.gmail.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
public class WebConfig {

    private static final String DEFAULT_ORIGIN_PATTERNS = String.join(",",
            "http://localhost:*",
            "http://127.0.0.1:*",
            "http://125.141.20.218",
            "http://125.141.20.218:*",
            "http://*.synology.me",
            "http://*.synology.me:*",
            "https://*.synology.me",
            "https://*.synology.me:*"
    );

    @Value("${app.cors.allowed-origins:#{null}}")
    private String allowedOriginsOverride;

    @Bean
    public CorsFilter corsFilter() {
        String raw = (allowedOriginsOverride != null && !allowedOriginsOverride.isBlank())
                ? allowedOriginsOverride
                : DEFAULT_ORIGIN_PATTERNS;

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.setAllowedOriginPatterns(Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList()));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}
