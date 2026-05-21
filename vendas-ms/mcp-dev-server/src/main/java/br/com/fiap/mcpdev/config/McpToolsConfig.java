package br.com.fiap.mcpdev.config;

import br.com.fiap.mcpdev.tools.DevUtilityTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolsConfig {

    @Bean
    public ToolCallbackProvider devUtilityToolCallbacks(DevUtilityTools devUtilityTools) {
        return MethodToolCallbackProvider.builder().toolObjects(devUtilityTools).build();
    }
}
