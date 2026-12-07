package it.pw22.museum.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/** Local administrator, session authentication and CSRF for every write. */
@Configuration
public class SecurityConfig {

    @Bean
    UserDetailsService administrator(@Value("${pw22.admin.password}") String password) {
        var encoder = new BCryptPasswordEncoder();
        return new InMemoryUserDetailsManager(User.withUsername("admin")
                .password("{bcrypt}" + encoder.encode(password)).roles("ADMIN").build());
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/visits", "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/bookings").permitAll()
                        .requestMatchers("/api/bookings", "/api/bookings/**", "/api/auth/session",
                                "/prenotazioni", "/prenotazioni/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().permitAll())
                .csrf(csrf -> csrf.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .requestCache(cache -> cache.disable())
                .formLogin(login -> login.loginPage("/backoffice").loginProcessingUrl("/api/auth/login")
                        .successHandler((request, response, authentication) -> response.setStatus(204))
                        .failureHandler((request, response, exception) ->
                                problem(response, 401, "Credenziali non valide.")).permitAll())
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            if (request.getRequestURI().startsWith("/api/")) {
                                problem(response, 401, "Accedi al backoffice per continuare.");
                            } else {
                                response.sendRedirect("/backoffice");
                            }
                        })
                        .accessDeniedHandler((request, response, exception) ->
                                problem(response, 403, "Richiesta non autorizzata. Aggiorna la pagina e riprova.")))
                .build();
    }

    private static void problem(HttpServletResponse response, int status, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Accesso negato\",\"status\":"
                + status + ",\"detail\":\"" + detail + "\",\"code\":\""
                + (status == 401 ? "UNAUTHORIZED" : "FORBIDDEN") + "\"}");
    }
}
