package br.com.ifba.prg03projetosgcr.config;

import br.com.ifba.prg03projetosgcr.infrastructure.security.JwtAuthenticationFilter;
import br.com.ifba.prg03projetosgcr.infrastructure.security.RestAccessDeniedHandler;
import br.com.ifba.prg03projetosgcr.infrastructure.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuração de segurança stateless baseada em JWT, BCrypt e matriz RBAC (ADMIN vs. CAIXA).
 *
 * @author João Luis
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_CAIXA = "CAIXA";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    private final RestAccessDeniedHandler restAccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/funcionarios/autenticar").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/funcionarios/alterar-senha").hasAnyRole(ROLE_ADMIN, ROLE_CAIXA)
                        .requestMatchers("/funcionarios/**").hasRole(ROLE_ADMIN)
                        .requestMatchers(HttpMethod.GET,
                                "/dashboard/**",
                                "/categorias/**",
                                "/produtos/**",
                                "/vendas/**",
                                "/pagamentos/**"
                        ).hasAnyRole(ROLE_ADMIN, ROLE_CAIXA)
                        .requestMatchers("/clientes/**").hasAnyRole(ROLE_ADMIN, ROLE_CAIXA)
                        .requestMatchers("/lembretes/**").hasAnyRole(ROLE_ADMIN, ROLE_CAIXA)
                        .requestMatchers(HttpMethod.POST, "/vendas/save", "/pagamentos/save").hasAnyRole(ROLE_ADMIN, ROLE_CAIXA)
                        .requestMatchers(HttpMethod.POST, "/categorias/**", "/produtos/**").hasRole(ROLE_ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/categorias/**", "/produtos/**", "/pagamentos/update/**").hasRole(ROLE_ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/categorias/**", "/produtos/**", "/pagamentos/delete/**").hasRole(ROLE_ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/vendas/cancelar/**").hasRole(ROLE_ADMIN)
                        .requestMatchers("/relatorios/**").hasRole(ROLE_ADMIN)
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
