package br.com.fiap.mcpdev.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jsonplaceholder")
public record JsonPlaceholderProperties(
        String baseUrl,
        int connectTimeoutMs,
        int readTimeoutMs
) {
}
