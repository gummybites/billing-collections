package com.kberdensen.billing.config;

import com.kberdensen.billing.mapper.UserMapper;
import com.kberdensen.billing.model.AppUser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/app.css").permitAll()
                .requestMatchers(HttpMethod.POST, "/customers", "/invoices").hasAnyRole("ADMIN", "BILLING")
                .requestMatchers(HttpMethod.POST, "/invoices/*/payments").hasAnyRole("ADMIN", "CASHIER")
                .requestMatchers(HttpMethod.POST, "/invoices/*/void").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserMapper users) {
        return username -> {
            AppUser user = users.findByUsername(username);
            if (user == null) throw new UsernameNotFoundException(username);
            return User.withUsername(user.username()).password(user.passwordHash()).roles(user.role()).build();
        };
    }
}
