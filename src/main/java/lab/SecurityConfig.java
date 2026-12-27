package lab;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
class SecurityConfig {
    @Bean UserDetailsService users() {
        // Public local-only fixture passwords; no real credentials belong here.
        return new InMemoryUserDetailsManager(
            User.withUsername("alice").password("{noop}alice-demo").roles("USER").build(),
            User.withUsername("bob").password("{noop}bob-demo").roles("USER").build());
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http
            .csrf(c -> c.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
            .authorizeHttpRequests(a -> a.requestMatchers("/", "/index.html", "/shop.css", "/shop.js", "/api/csrf","/api/products").permitAll().anyRequest().authenticated())
            .formLogin(f -> f.loginProcessingUrl("/api/login").permitAll()
                .successHandler((q,s,a) -> s.setStatus(204))
                .failureHandler((q,s,e) -> s.sendError(401)))
            .logout(l -> l.logoutUrl("/api/logout").logoutSuccessHandler((q,s,a) -> s.setStatus(204)))
            .exceptionHandling(e -> e.authenticationEntryPoint((q,s,x) -> s.sendError(401))
                .accessDeniedHandler((q,s,x) -> s.sendError(403)))
            .build();
    }
}
