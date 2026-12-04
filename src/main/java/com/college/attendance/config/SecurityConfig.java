package com.college.attendance.config;

import com.college.attendance.entity.AppUser;
import com.college.attendance.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Session-based security with BCrypt and role-based access:
 *   /admin.html, /api/admin/**     -> ADMIN
 *   /faculty.html, /api/faculty/** -> FACULTY
 *   /student.html, /api/student/** -> STUDENT
 * CSRF protection stays ON; the JavaScript fetches a token from /api/csrf.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Authenticate users against the app_users table in Neon PostgreSQL.
     * DataInitializer creates/synchronizes these accounts; Spring Security must
     * load the same records instead of using its generated in-memory "user".
     */
    @Bean
    public UserDetailsService userDetailsService(UserRepository users) {
        return username -> {
            AppUser appUser = users.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));

            return User.withUsername(appUser.getUsername())
                    .password(appUser.getPassword())
                    .roles(appUser.getRole().name())
                    .disabled(!appUser.isEnabled())
                    .build();
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/login.html", "/css/**", "/js/**", "/api/csrf",
                        "/actuator/health", "/actuator/health/**", "/error").permitAll()
                .requestMatchers("/admin.html", "/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/faculty.html", "/api/faculty/**").hasRole("FACULTY")
                .requestMatchers("/student.html", "/api/student/**").hasRole("STUDENT")
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/login.html")
                .loginProcessingUrl("/api/login")
                .successHandler((req, res, auth) -> {
                    String role = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                            .findFirst().orElse("ROLE_NONE").replace("ROLE_", "");
                    res.setStatus(HttpServletResponse.SC_OK);
                    res.setContentType("application/json");
                    res.getWriter().write("{\"role\":\"" + role + "\"}");
                })
                .failureHandler((req, res, ex) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType("application/json");
                    res.getWriter().write("{\"message\":\"Invalid username or password\"}");
                })
                .permitAll())
            .logout(l -> l
                .logoutUrl("/api/logout")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpServletResponse.SC_OK)))
            .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> {
                if (req.getRequestURI().startsWith("/api/")) {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType("application/json");
                    res.getWriter().write("{\"message\":\"Please log in\"}");
                } else {
                    res.sendRedirect("/login.html");
                }
            }))
            .headers(h -> h
                .frameOptions(fo -> fo.deny())
                .contentTypeOptions(c -> {}));
        return http.build();
    }
}
