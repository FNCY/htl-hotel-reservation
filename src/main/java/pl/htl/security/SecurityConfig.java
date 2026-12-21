package pl.htl.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Reguły dostępu do API według ról (US02, US04).
 */
@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRATOR";
    private static final String RECEPTION = "RECEPCJONISTA";
    private static final String CLIENT = "KLIENT";

    /**
     * Łańcuch filtrów bezpieczeństwa: bezstanowe API z tokenem JWT.
     *
     * @param http konfiguracja HTTP
     * @param jwtFilter filtr JWT
     * @return łańcuch filtrów
     * @throws Exception błąd konfiguracji
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        // Odmowa dostępu przechodzi przez /error bez filtra JWT; bez tej reguły 403 zamienia się w 401.
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/auth/**", "/actuator/health/**", "/actuator/prometheus").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/rooms/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole(ADMIN)
                        .requestMatchers("/api/reception/**").hasAnyRole(RECEPTION, ADMIN)
                        .requestMatchers("/api/reservations/**").hasRole(CLIENT)
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * Koder haseł Argon2id (NF03).
     *
     * @return koder haseł
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }
}
