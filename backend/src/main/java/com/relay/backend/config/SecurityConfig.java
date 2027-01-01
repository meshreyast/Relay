package com.relay.backend.config;

import com.relay.backend.entity.AppSettings;
import com.relay.backend.security.ApiAuthenticationEntryPoint;
import com.relay.backend.security.ApiTokenAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private AppSettings appSettings;

    @Autowired
    private ApiAuthenticationEntryPoint apiAuthenticationEntryPoint;

    @Autowired
    private  ApiTokenAuthenticationFilter apiTokenAuthenticationFilter;

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:3000"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain httpSecurityFilterChain(HttpSecurity httpSecurity) throws Exception {

        httpSecurity
                // Disable CSRF for stateless Bearer-token authentication.
                .csrf(csrf -> csrf.disable())

                // Enable CORS
                .cors(cors -> {})

                // Don't create or use HTTP sessions.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Disabling form login. No basic authentication
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                // handle authentication failures consistently
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(
                                apiAuthenticationEntryPoint
                        )
                )

                // Configure endpoint access
                .authorizeHttpRequests(authorizeRequests -> authorizeRequests

                        // Reserved for future webhook authentication.
                        .requestMatchers("/webhooks/**").permitAll()
                        .anyRequest()
                        .authenticated()
                )
                // Validate the API token before authorization.
                .addFilterBefore(apiTokenAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return httpSecurity.build();
    }
}
