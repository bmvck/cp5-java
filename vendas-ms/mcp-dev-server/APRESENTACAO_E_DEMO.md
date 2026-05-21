# Apresentação da atividade — MCP Dev Utility Server

Documentação **extra** para apresentar ao professor e conduzir uma **demonstração de teste** com segurança e clareza.

**Projeto:** [`mcp-dev-server`](.) (Maven, pasta irmã do `vendas-ms`)  
**Enunciado de referência:** [`materiaisDeSuporte/260607_ATIVIDADE_EM_SALA.md`](../materiaisDeSuporte/260607_ATIVIDADE_EM_SALA.md)

---

## 1. Intro


1. **Contexto:** O trabalho implementa um **servidor MCP** (Model Context Protocol) em Java, permitindo que um **cliente compatível com MCP** descubra e **invogue ferramentas (tools)** que, por sua vez, consomem uma **API REST pública** (JSONPlaceholder).
2. **Objetivo pedagógico:** Mostrar **integração LLM ↔ MCP ↔ Spring Boot ↔ API externa**, com **JSON estruturado**, **validação** e **tratamento de erros** (parâmetro inválido, 404, timeout/rede, 5xx).
3. **O que foi entregue:** Três tools com nomes fixos do enunciado — `get_user`, `get_user_posts`, `get_post_comments` — expostas pelo **Spring AI MCP Server (WebMVC)** com transporte **SSE** (`/sse` + `/mcp/message`). **Streamable HTTP em `/mcp` não está disponível no Spring AI MCP 1.0.0** (auto-config só registra `WebMvcSseServerTransportProvider`).
4. **Stack:** Java 21+ (configurado no `pom.xml`), Spring Boot 3.4.x, Spring AI 1.0.0, Maven. Integração HTTP com **`RestClient`**.
5. **Arquitetura em uma frase:** As **tools** delegam a um **serviço** que chama a JSONPlaceholder; **DTOs** isolam o formato da API do contrato retornado ao cliente MCP.
6. **Nota técnica honesta:** Na versão 1.0.0 utilizada, as tools são declaradas com **`@Tool` / `@ToolParam`** e registradas via **`MethodToolCallbackProvider`**, padrão suportado pelo starter; o efeito no protocolo MCP é o mesmo: três tools com metad dados (nome, descrição, parâmetros).

---

## 2. Diagrama 

```
Cliente MCP (IDE, MCP Inspector, outro host)
        |  SSE: /sse , mensagens: /mcp/message
        v
   mcp-dev-server (Spring Boot + Spring AI)
        |  RestClient (HTTP)
        v
   https://jsonplaceholder.typicode.com
```

---

## 3. Checklist

- [ ] **JDK:** ideal JDK **21** (`java -version`). Se só houver 17, use `mvn -Djava.version=17 ...` conforme o [`README.md`](README.md).
- [ ] **Rede:** máquina com acesso à internet (JSONPlaceholder é externa).
- [ ] **Porta 8080 livre:** nada rodando em `localhost:8080` (ou altere `server.port` no `application.yml`).
- [ ] **Terminal aberto** na pasta do projeto: `.../vendas-ms/mcp-dev-server`.
- [ ] (Opcional) **Segundo terminal** ou navegador para comparar respostas diretas da API (seção 6).

---

## 4. Roteiro

### Passo A — Construir o projeto (prova de que compila)

No diretório `mcp-dev-server`:

```bash
mvn clean install
```

Se o seu JDK local for 17 e o build reclamar de release 21:

```bash
mvn -Djava.version=17 clean install
```

**O que dizer:** “Aqui validamos dependências Maven e a compilação do módulo.”

### Passo B — Subir o servidor

```bash
mvn spring-boot:run
```

Com JDK 17:

```bash
mvn -Djava.version=17 spring-boot:run
```

**O que dizer:** “O Spring Boot sobe o Tomcat e o auto-config do MCP registra as tools na camada MCP.”

### Passo C — Provar que a aplicação está viva (HTTP auxiliar)

Em outro terminal (PowerShell):

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/info" -Method Get | ConvertTo-Json
```

Ou com `curl` (Git Bash / WSL):

```bash
curl -s http://localhost:8080/api/info
```

**Resultado esperado (campos principais):** `application`, `mcpServer`, `mcpTransport` (`SSE`), `mcpSseEndpoint`, `mcpMessageEndpoint`, `inspectorUrlHint`, `docs`.

**O que dizer:** “O servidor MCP nesta versão do Spring AI usa **SSE**. No Inspector, escolha **SSE** e a URL **`http://localhost:8080/sse`**.”

### Passo D — MCP Inspector (conectar)

1. Suba o servidor (`mvn spring-boot:run`).
2. Abra o **MCP Inspector** (ex.: `http://localhost:6274` com o token que o `npx` mostrar).
3. Configure:
   - **Transport:** **SSE** (não Streamable HTTP — **404 em `/mcp`** é esperado com Spring AI MCP **1.0.0** WebMVC).
   - **URL:** **`http://localhost:8080/sse`**
   - **Conexão:** **Direct** para servidor local.
4. Clique em **Connect**. Deve listar **3 tools**.
5. CORS para **`/sse`** e **`/mcp/message`** está em `McpInspectorCorsConfig` para o Inspector em outra porta não falhar por origem cruzada.

### Passo E — Outras formas de demonstrar o protocolo MCP

| Opção | Quando usar | Ideia |
|--------|-------------|--------|
| **E1 — Cliente MCP da IDE** | Cursor / VS Code com MCP | Transporte **SSE** e URL **`http://localhost:8080/sse`** (ajuste ao cliente). |
| **E2 — Inspector** | Demo guiada | Como no Passo D. |
| **E3 — Logs + código** | Sem cliente MCP | Log `Registered tools: 3` na subida + código em [`DevUtilityTools.java`](src/main/java/br/com/fiap/mcpdev/tools/DevUtilityTools.java). |

**O que dizer em E3:** “O servidor registra três tools; o cliente MCP é opcional para provar o requisito de integração REST.”

---

## 5. Matriz de testes 


| # | Tool | Entrada de exemplo | Resultado esperado (ideia) | API externa equivalente |
|---|------|-------------------|----------------------------|-------------------------|
| 1 | `get_user` | `userId = 1` | JSON com `id`, `name`, `email`, `city` | `GET https://jsonplaceholder.typicode.com/users/1` |
| 2 | `get_user_posts` | `userId = 1` | Lista de objetos `{ id, title }` | `GET https://jsonplaceholder.typicode.com/posts?userId=1` |
| 3 | `get_post_comments` | `postId = 1` | Lista de `{ email, body }` | `GET https://jsonplaceholder.typicode.com/comments?postId=1` |
| 4 | Validação | `userId = 0` ou negativo | Erro claro (parâmetro inválido) | (não chama a API com ID inválido) |
| 5 | Erro de domínio | `userId = 99999` (se a API responder 404) | Mensagem/código tratados (não “quebrar silenciosamente”) | Depende do comportamento da API no momento |

---

## 6. Comparação “API direta” vs “nosso papel” 

Abrir no navegador ou via `curl` as mesmas URLs da tabela acima e mostre que **os dados** batem com o que as tools retornam (o **formato** pode estar enxuto nos DTOs, como no enunciado).

 “O MCP não substitui a API; ele **padroniza o acesso** para um agente ou IDE invocar essas capacidades com nomes e esquemas estáveis.”

---

## 7. Mapa rápido de pastas (se pedirem “onde está cada coisa”)

| Pacote / pasta | Responsabilidade |
|----------------|------------------|
| `config` | `RestClient`, propriedades, registro `MethodToolCallbackProvider` |
| `dto` | Contratos de leitura/escrita e espelho do JSON da API |
| `service` | HTTP, regras de erro, mapeamento |
| `tools` | Três métodos `@Tool` (nomes do enunciado) |
| `controller` | `GET /api/info` apenas para facilitar a demo |

---

## 8. Perguntas frequentes

**P: Por que projeto separado do `vendas-ms`?**  
R: Para não misturar OAuth2, JPA e regras de negócio do microserviço com o escopo “servidor MCP + API pública” da atividade.

**P: Onde está o tratamento de timeout?**  
R: Timeouts do `RestClient` em [`RestClientConfig`](src/main/java/br/com/fiap/mcpdev/config/RestClientConfig.java) e mapeamento de falhas em [`JsonPlaceholderService`](src/main/java/br/com/fiap/mcpdev/service/JsonPlaceholderService.java).

**P: Isso substitui REST?**  
R: Não. MCP é **camada de orquestração** para clientes que falam o protocolo; internamente seguimos usando REST normal.

---

## 9. Referências oficiais 

- [Spring AI — MCP Server Boot Starter](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-server-boot-starter-docs.html)
- [JSONPlaceholder](https://jsonplaceholder.typicode.com/)
- [Guia JSONPlaceholder](https://jsonplaceholder.typicode.com/guide/)

