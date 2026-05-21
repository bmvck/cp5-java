package br.com.fiap.mcpdev.service;

import br.com.fiap.mcpdev.dto.CommentJson;
import br.com.fiap.mcpdev.dto.CommentSummary;
import br.com.fiap.mcpdev.dto.PostJson;
import br.com.fiap.mcpdev.dto.PostSummary;
import br.com.fiap.mcpdev.dto.UserJson;
import br.com.fiap.mcpdev.dto.UserResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Objects;

@Service
public class JsonPlaceholderService {

    private static final ParameterizedTypeReference<List<PostJson>> POST_LIST =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<CommentJson>> COMMENT_LIST =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public JsonPlaceholderService(RestClient jsonPlaceholderRestClient) {
        this.restClient = jsonPlaceholderRestClient;
    }

    public UserResponse getUser(Integer userId) {
        requirePositiveId(userId, "userId");
        try {
            UserJson user = restClient.get()
                    .uri("/users/{id}", userId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode().value() == 404) {
                            throw new JsonPlaceholderClientException(
                                    "USER_NOT_FOUND",
                                    "Usuário não encontrado para o id informado.");
                        }
                        throw new JsonPlaceholderClientException(
                                "CLIENT_ERROR",
                                "A API retornou erro do cliente (HTTP " + response.getStatusCode().value() + ").");
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new JsonPlaceholderClientException(
                                "UPSTREAM_ERROR",
                                "A API externa está indisponível ou retornou erro interno.");
                    })
                    .body(UserJson.class);
            if (user == null || user.id() == null) {
                throw new JsonPlaceholderClientException(
                        "USER_NOT_FOUND",
                        "Usuário não encontrado para o id informado.");
            }
            String city = user.address() != null ? user.address().city() : null;
            return new UserResponse(user.id(), user.name(), user.email(), city);
        } catch (JsonPlaceholderClientException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new JsonPlaceholderClientException(
                    "NETWORK_OR_TIMEOUT",
                    "Falha de conexão ou tempo esgotado ao contatar a API JSONPlaceholder.",
                    e);
        } catch (HttpClientErrorException.NotFound e) {
            throw new JsonPlaceholderClientException(
                    "USER_NOT_FOUND",
                    "Usuário não encontrado para o id informado.",
                    e);
        } catch (HttpClientErrorException e) {
            throw new JsonPlaceholderClientException(
                    "CLIENT_ERROR",
                    "Erro HTTP ao consultar usuário: " + e.getStatusCode().value(),
                    e);
        } catch (HttpServerErrorException e) {
            throw new JsonPlaceholderClientException(
                    "UPSTREAM_ERROR",
                    "A API externa retornou erro no servidor.",
                    e);
        }
    }

    public List<PostSummary> getPostsByUser(Integer userId) {
        requirePositiveId(userId, "userId");
        try {
            List<PostJson> posts = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/posts").queryParam("userId", userId).build())
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new JsonPlaceholderClientException(
                                "UPSTREAM_ERROR",
                                "A API externa está indisponível ou retornou erro interno.");
                    })
                    .body(POST_LIST);
            if (posts == null) {
                return List.of();
            }
            return posts.stream()
                    .filter(Objects::nonNull)
                    .map(p -> new PostSummary(p.id(), p.title()))
                    .toList();
        } catch (JsonPlaceholderClientException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new JsonPlaceholderClientException(
                    "NETWORK_OR_TIMEOUT",
                    "Falha de conexão ou tempo esgotado ao contatar a API JSONPlaceholder.",
                    e);
        } catch (HttpClientErrorException e) {
            throw new JsonPlaceholderClientException(
                    "CLIENT_ERROR",
                    "Erro HTTP ao listar posts: " + e.getStatusCode().value(),
                    e);
        } catch (HttpServerErrorException e) {
            throw new JsonPlaceholderClientException(
                    "UPSTREAM_ERROR",
                    "A API externa retornou erro no servidor.",
                    e);
        }
    }

    public List<CommentSummary> getCommentsByPost(Integer postId) {
        requirePositiveId(postId, "postId");
        try {
            List<CommentJson> comments = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/comments").queryParam("postId", postId).build())
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new JsonPlaceholderClientException(
                                "UPSTREAM_ERROR",
                                "A API externa está indisponível ou retornou erro interno.");
                    })
                    .body(COMMENT_LIST);
            if (comments == null) {
                return List.of();
            }
            return comments.stream()
                    .filter(Objects::nonNull)
                    .map(c -> new CommentSummary(c.email(), c.body()))
                    .toList();
        } catch (JsonPlaceholderClientException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new JsonPlaceholderClientException(
                    "NETWORK_OR_TIMEOUT",
                    "Falha de conexão ou tempo esgotado ao contatar a API JSONPlaceholder.",
                    e);
        } catch (HttpClientErrorException e) {
            throw new JsonPlaceholderClientException(
                    "CLIENT_ERROR",
                    "Erro HTTP ao listar comentários: " + e.getStatusCode().value(),
                    e);
        } catch (HttpServerErrorException e) {
            throw new JsonPlaceholderClientException(
                    "UPSTREAM_ERROR",
                    "A API externa retornou erro no servidor.",
                    e);
        }
    }

    private static void requirePositiveId(Integer id, String field) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(field + " deve ser um inteiro positivo.");
        }
    }
}
