# mcp-dev-server

Servidor **MCP (Model Context Protocol)** com três tools que consultam a API pública [JSONPlaceholder](https://jsonplaceholder.typicode.com).

Stack: **Java 21+**, **Spring Boot 3.4.x**, **Spring AI 1.0.0**, **Maven**, transporte **SSE** (`/sse`, mensagens em `/mcp/message`) — único modo exposto pelo starter WebMVC nesta versão.

## Requisitos

- JDK **21** (conforme enunciado da atividade). Se você estiver temporariamente em JDK 17, é possível compilar com:  
  `mvn -Djava.version=17 clean verify`  
  (o `pom.xml` permanece com `java.version` **21** como referência didática.)

## Instalação

```bash
cd mcp-dev-server
mvn clean install
```

## Execução

```bash
mvn spring-boot:run
```

Servidor HTTP padrão: `http://localhost:8080`

- Metadados úteis: `GET http://localhost:8080/api/info`
- MCP (**SSE**): no **MCP Inspector** use transporte **SSE** e URL **`http://localhost:8080/sse`** (Spring AI MCP **1.0.0** WebMVC não registra Streamable HTTP em `/mcp`). Detalhes em `/api/info`.

## Tools expostas

Os nomes abaixo são os identificadores MCP (registro via Spring AI + protocolo).

### 1. `get_user`

- **Entrada (argumentos da tool):** `userId` (inteiro positivo)
- **Comportamento:** `GET /users/{id}` na JSONPlaceholder
- **Saída (JSON):** `{ "id", "name", "email", "city" }`  
  (`city` vem de `address.city` na API.)

### 2. `get_user_posts`

- **Entrada:** `userId`
- **Comportamento:** `GET /posts?userId={id}`
- **Saída:** lista de `{ "id", "title" }`

### 3. `get_post_comments`

- **Entrada:** `postId`
- **Comportamento:** `GET /comments?postId={id}`
- **Saída:** lista de `{ "email", "body" }`

## Tratamento de erros

- Parâmetros inválidos (`null` ou `<= 0`): mensagem clara (`IllegalArgumentException`).
- Usuário inexistente / erro 4xx específico na busca de usuário: código e mensagem via exceção padronizada interna.
- Timeout / falha de rede: código `NETWORK_OR_TIMEOUT`.
- Respostas 5xx da API externa: código `UPSTREAM_ERROR`.

As falhas são propagadas à execução da tool com mensagem incluindo código quando aplicável.

## Arquitetura (camadas)

- **`config`:** propriedades da JSONPlaceholder, `RestClient` com timeouts, registro `MethodToolCallbackProvider` para publicar as `@Tool` no MCP.
- **`dto`:** modelos de entrada/saída e tipos espelho do JSON da API.
- **`service`:** chamadas HTTP e mapeamento para DTOs de resposta; tratamento de erros de rede/HTTP.
- **`tools`:** métodos anotados com `@Tool` (Spring AI **1.0.x**); o starter MCP converte esses callbacks em tools do protocolo.
- **`controller`:** endpoint REST auxiliar `/api/info` (não confundir com o transporte MCP).

### Nota sobre `@McpTool` vs `@Tool`

O enunciado cita `@Tool` de exemplo; a documentação mais recente do Spring AI também apresenta `@McpTool`. Na versão **1.0.0** usada aqui, a integração estável com o starter MCP segue o padrão **`@Tool` + `MethodToolCallbackProvider`**, gerando as mesmas três tools com os nomes exigidos.

## Documentação Spring AI (MCP Server)

[Spring AI — MCP Server Boot Starter](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-server-boot-starter-docs.html)

## Apresentação e demonstração em sala

Para roteiro de fala, checklist antes da demo, comandos e matriz de testes, use **[`APRESENTACAO_E_DEMO.md`](APRESENTACAO_E_DEMO.md)**.
