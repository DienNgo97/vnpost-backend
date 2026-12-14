package vn.vnpost.map.common;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

import vn.vnpost.map.common.ratelimit.RateLimitFilter;
import vn.vnpost.map.common.security.AppSecurityProperties;
import vn.vnpost.map.common.security.JwtAuthenticationFilter;
import vn.vnpost.map.common.security.JwtService;
import vn.vnpost.map.common.web.GlobalExceptionHandler;

/**
 * Beans every service gets by depending on the common module. The JWT and rate-limit filters
 * are not registered as servlet filters here: each service adds them to its own security chain.
 */
@AutoConfiguration
@EnableConfigurationProperties(AppSecurityProperties.class)
@Import(GlobalExceptionHandler.class)
public class CommonAutoConfiguration {

    @Bean
    public JwtService jwtService(AppSecurityProperties props) {
        return new JwtService(props.getJwt());
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService) {
        return new JwtAuthenticationFilter(jwtService);
    }

    @Bean
    public RateLimitFilter rateLimitFilter(AppSecurityProperties props) {
        return new RateLimitFilter(props.getRateLimit());
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppSecurityProperties props) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(props.getCors().getAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        config.setExposedHeaders(List.of("X-RateLimit-Remaining", "Retry-After", "Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(Duration.ofHours(1));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
