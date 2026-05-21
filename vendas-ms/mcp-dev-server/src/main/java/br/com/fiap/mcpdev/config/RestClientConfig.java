package br.com.fiap.mcpdev.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(JsonPlaceholderProperties.class)
public class RestClientConfig {

    @Bean
    public RestClient jsonPlaceholderRestClient(JsonPlaceholderProperties properties) {
        ClientHttpRequestFactory simple = new SimpleClientHttpRequestFactory();
        ((SimpleClientHttpRequestFactory) simple).setConnectTimeout(properties.connectTimeoutMs());
        ((SimpleClientHttpRequestFactory) simple).setReadTimeout(properties.readTimeoutMs());
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(new BufferingClientHttpRequestFactory(simple))
                .build();
    }
}
