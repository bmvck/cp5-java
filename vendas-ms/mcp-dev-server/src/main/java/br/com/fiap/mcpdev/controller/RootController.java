package br.com.fiap.mcpdev.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(path = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
public class RootController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${spring.ai.mcp.server.name}")
    private String mcpServerName;

    @Value("${spring.ai.mcp.server.sse-endpoint:/sse}")
    private String sseEndpoint;

    @Value("${spring.ai.mcp.server.sse-message-endpoint:/mcp/message}")
    private String sseMessageEndpoint;

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of(
                "application", applicationName,
                "mcpServer", mcpServerName,
                "mcpTransport", "SSE",
                "inspectorTransportHint", "No MCP Inspector escolha transporte SSE (Spring AI MCP 1.0.0 WebMVC).",
                "inspectorUrlHint", "URL típica: http://localhost:8080" + sseEndpoint,
                "mcpSseEndpoint", sseEndpoint,
                "mcpMessageEndpoint", sseMessageEndpoint,
                "docs", "https://docs.spring.io/spring-ai/reference/api/mcp/mcp-stdio-sse-server-boot-starter-docs.html"
        );
    }
}
