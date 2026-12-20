package com.drivewise.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Role-based access control:
 * <ul>
 *   <li>/admin/** - administrators</li>
 *   <li>/manage/** and uploading/deleting study material - instructors and administrators</li>
 *   <li>/tests/**, /progress, /lessons, enrolling - students</li>
 *   <li>everything else - any signed-in user</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/about", "/login", "/signup", "/error", "/error/**",
                                "/css/**", "/js/**", "/images/**", "/favicon.ico", "/favicon.svg").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/manage/**").hasAnyRole("ADMIN", "INSTRUCTOR")
                        .requestMatchers(HttpMethod.POST, "/documents", "/documents/**").hasAnyRole("ADMIN", "INSTRUCTOR")
                        .requestMatchers("/tests/**", "/progress", "/lessons").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/courses/*/enroll").hasRole("STUDENT")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("username")
                        .defaultSuccessUrl("/home", true)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                .exceptionHandling(ex -> ex.accessDeniedPage("/error/403"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
