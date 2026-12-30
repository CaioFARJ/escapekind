package org.escapekind.config;

import org.escapekind.model.Admin;
import org.escapekind.repository.AdminRepository;
import org.escapekind.service.AdminUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/en.html", "/demo.html", "/admin.html",
                    "/css/**", "/js/**", "/img/**", "/narrative.json").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/sessions", "/api/sessions/*/finish",
                    "/api/events").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/ranking", "/api/sessions/*").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(AdminUserDetailsService userDetailsService) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public CommandLineRunner initAdmin(AdminRepository adminRepository) {
        return args -> {
            // A new database has no administrator unless both values are supplied.
            if (adminUsername.isBlank() && adminPassword.isBlank()) {
                return;
            }
            if (adminUsername.isBlank() || adminPassword.isBlank()) {
                throw new IllegalStateException("Set both administrator settings or omit both.");
            }
            if (adminRepository.findByUsername(adminUsername).isEmpty()) {
                String hash = passwordEncoder().encode(adminPassword);
                adminRepository.save(new Admin(adminUsername, hash));
            }
        };
    }
}
