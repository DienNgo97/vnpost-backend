package vn.vnpost.map.mapsvc.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import vn.vnpost.map.common.ratelimit.RateLimitFilter;
import vn.vnpost.map.common.security.JwtAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] DOCS_AND_HEALTH = {
            "/actuator/health/**", "/actuator/info", "/actuator/prometheus",
            "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/api/ping"
    };

    /** Read-only endpoints open to guests. */
    private static final String[] PUBLIC_GET = {"/api/places", "/api/places/**", "/api/search", "/api/provinces", "/api/categories", "/api/media/*"};

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtFilter,
                                                   RateLimitFilter rateLimitFilter,
                                                   ObjectProvider<ClientRegistrationRepository> googleClients)
            throws Exception {
        http
                .cors(Customizer.withDefaults())
                // /api/** is stateless (JWT in the Authorization header), so CSRF tokens do not apply there.
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**", "/internal/**"))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(DOCS_AND_HEALTH).permitAll();
                    auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll();
                    if (PUBLIC_GET.length > 0) {
                        auth.requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), PathPatternRequestMatcher.withDefaults().matcher("/api/**")))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(rateLimitFilter, JwtAuthenticationFilter.class);

        // Google login turns on only when a Google client is configured (profile "google").
        if (googleClients.getIfAvailable() != null) {
            http.oauth2Login(Customizer.withDefaults());
        }
        return http.build();
    }
}
