package br.com.fiap.mcpdev.tools;

import br.com.fiap.mcpdev.dto.CommentSummary;
import br.com.fiap.mcpdev.dto.PostSummary;
import br.com.fiap.mcpdev.dto.UserResponse;
import br.com.fiap.mcpdev.service.JsonPlaceholderClientException;
import br.com.fiap.mcpdev.service.JsonPlaceholderService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Tools registradas como callbacks Spring AI; o starter MCP as expõe ao protocolo automaticamente.
 */
@Service
public class DevUtilityTools {

    private final JsonPlaceholderService jsonPlaceholderService;

    public DevUtilityTools(JsonPlaceholderService jsonPlaceholderService) {
        this.jsonPlaceholderService = jsonPlaceholderService;
    }

    @Tool(
            name = "get_user",
            description = "Busca informações públicas de um usuário na API JSONPlaceholder pelo ID."
    )
    public UserResponse getUser(
            @ToolParam(description = "Identificador numérico do usuário", required = true) Integer userId) {
        try {
            return jsonPlaceholderService.getUser(userId);
        } catch (JsonPlaceholderClientException e) {
            throw toolError(e);
        }
    }

    @Tool(
            name = "get_user_posts",
            description = "Lista posts (id e título) criados por um usuário na API JSONPlaceholder."
    )
    public List<PostSummary> getUserPosts(
            @ToolParam(description = "Identificador numérico do usuário", required = true) Integer userId) {
        try {
            return jsonPlaceholderService.getPostsByUser(userId);
        } catch (JsonPlaceholderClientException e) {
            throw toolError(e);
        }
    }

    @Tool(
            name = "get_post_comments",
            description = "Lista comentários (email e corpo) de um post na API JSONPlaceholder."
    )
    public List<CommentSummary> getPostComments(
            @ToolParam(description = "Identificador numérico do post", required = true) Integer postId) {
        try {
            return jsonPlaceholderService.getCommentsByPost(postId);
        } catch (JsonPlaceholderClientException e) {
            throw toolError(e);
        }
    }

    private static IllegalStateException toolError(JsonPlaceholderClientException e) {
        return new IllegalStateException("[%s] %s".formatted(e.getCode(), e.getMessage()), e);
    }
}
