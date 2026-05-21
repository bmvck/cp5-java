package br.com.fiap.mcpdev.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS para o MCP Inspector (origem em outra porta, ex.: localhost:6274) falar com o servidor MCP.
 * Spring AI MCP 1.0.0 WebMVC usa transporte SSE: {@code /sse} + {@code /mcp/message}.
 */
@Configuration
public class McpInspectorCorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/sse")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "OPTIONS", "HEAD")
                .allowedHeaders("*")
                .allowCredentials(false);
        registry.addMapping("/mcp/message")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "OPTIONS", "HEAD")
                .allowedHeaders("*")
                .allowCredentials(false);
        registry.addMapping("/mcp/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "OPTIONS", "DELETE", "HEAD")
                .allowedHeaders("*")
                .allowCredentials(false);
    }
}
