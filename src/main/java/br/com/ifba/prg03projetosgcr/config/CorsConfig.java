package br.com.ifba.prg03projetosgcr.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuração global de CORS para permitir requisições do front-end Web (SPA React),
 * integrada tanto ao Spring MVC quanto ao Spring Security (SEC-06).
 *
 * @author João Luis
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private static final List<String> ORIGENS_PERMITIDAS = List.of(
            "http://localhost:5173",
            "http://localhost:3000",
            "https://sgcr-gamma.vercel.app"
    );

    private static final List<String> METODOS_PERMITIDOS = List.of(
            "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
    );

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(ORIGENS_PERMITIDAS.toArray(String[]::new))
                .allowedMethods(METODOS_PERMITIDOS.toArray(String[]::new))
                .allowedHeaders("*");
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(ORIGENS_PERMITIDAS);
        config.setAllowedMethods(METODOS_PERMITIDOS);
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
