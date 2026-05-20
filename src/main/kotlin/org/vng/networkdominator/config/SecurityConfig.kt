package org.vng.networkdominator.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.provisioning.InMemoryUserDetailsManager
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig(
    @Value("\${admin.password-hash}") private val adminPasswordHash: String
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .cors { it.disable() }
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // Public endpoints
                    .requestMatchers(
                        "/api/auth/login",
                        "/api/auth/status",
                        "/api/folders/contents",
                        "/api/folders/tree",
                        "/api/folders/stats",
                        "/api/files/*/metadata",
                        "/api/stream",
                        "/api/media/**",
                        "/api/thumbnail",
                        "/api/artwork",
                        "/api/search/**",
                        "/api/preview/**",
                        "/api/devices/**",
                        "/api/system/**",
                        "/actuator/health",
                        "/",
                        "/index.html",
                        "/player.html",
                        "/device-info.html",
                        "/css/**",
                        "/js/**",
                        "/assets/**"
                    ).permitAll()
                    // Admin endpoints
                    .requestMatchers(
                        "/api/files/upload",
                        "/api/files/*",
                        "/api/files/move",
                        "/api/files/copy",
                        "/api/files/rename",
                        "/api/folders",
                        "/api/folders/*",
                        "/api/folders/move",
                        "/api/folders/rename",
                        "/api/batch/**",
                        "/actuator/metrics"
                    ).authenticated()
                    .anyRequest().authenticated()
            }
            .httpBasic { it.realmName("Network Dominator") }

        return http.build()
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun userDetailsService(): UserDetailsService {
        val admin = User.builder()
            .username("admin")
            .password(adminPasswordHash)
            .roles("ADMIN")
            .build()
        return InMemoryUserDetailsManager(admin)
    }
}