# produtos-ms

Microsserviço **Spring Boot 3.4** responsável pelo **catálogo de produtos** no contexto do checkpoint **CP5** (Fiap — Java Advanced). Expõe uma **API REST** (JSON), persiste dados em **MySQL** (`produtosdb`), publica eventos de catálogo na fila JMS **`produto.queue`** usando o **Outbox Pattern**, e envia **métricas**, **logs estruturados** e **traces** para **Zipkin**, de forma integrada ao projeto irmão **`vendas-ms`**.

---

## Sumário

1. [Visão geral e objetivos](#1-visão-geral-e-objetivos)  
2. [Stack tecnológica](#2-stack-tecnológica)  
3. [Pré-requisitos](#3-pré-requisitos)  
4. [Infraestrutura compartilhada com o vendas-ms](#4-infraestrutura-compartilhada-com-o-vendas-ms)  
5. [Configuração e variáveis de ambiente](#5-configuração-e-variáveis-de-ambiente)  
6. [Como executar](#6-como-executar)  
7. [Banco de dados e Flyway](#7-banco-de-dados-e-flyway)  
8. [API REST](#8-api-rest)  
9. [Domínio, camadas e arquivos principais](#9-domínio-camadas-e-arquivos-principais)  
10. [Outbox Pattern e mensageria](#10-outbox-pattern-e-mensageria)  
11. [Observabilidade](#11-observabilidade)  
12. [Integração com o vendas-ms](#12-integração-com-o-vendas-ms)  
13. [Testes](#13-testes)  
14. [Problemas conhecidos e soluções](#14-problemas-conhecidos-e-soluções)  
15. [Histórico do projeto](#15-histórico-do-projeto)  
16. [Manutenibilidade e próximos passos](#16-manutenibilidade-e-próximos-passos)

---

## 1. Visão geral e objetivos

| Aspecto | Descrição |
|---------|-----------|
| **Função** | Catálogo central de produtos (nome, descrição, preço, categoria). |
| **API** | REST JSON na porta **8082** (evita conflito com `vendas-ms` na **8080**). |
| **Eventos** | Ao **criar** ou **atualizar** produto, grava um registro na tabela **`outbox_event`** na mesma transação; um **job agendado** publica na fila **`produto.queue`**. |
| **Integração** | O **`vendas-ms`** consome `produto.queue` e registra em log que o catálogo foi atualizado (CP5). |
| **Observabilidade** | Logs com **traceId/spanId** (MDC), **métrica customizada** `produto.salvos`, **Actuator**, exportação **Zipkin** com amostragem **100%** em desenvolvimento. |

Este serviço foi derivado da pasta legada **`vendas-ms-cp1`**, fatiado apenas para o domínio de produtos (sem Thymeleaf, OAuth, clientes ou pedidos).

---

## 2. Stack tecnológica

| Tecnologia | Uso |
|------------|-----|
| Java **17** | Linguagem (definido no `pom.xml`; alinhar com o JDK da sua máquina). |
| Spring Boot **3.4.5** | Container da aplicação. |
| Spring Web | REST controllers. |
| Spring Data JPA + Hibernate | Persistência. |
| Spring Security | Liberação de `/api/**` e `/actuator/**` em desenvolvimento (configuração mínima). |
| Flyway | Migrações versionadas em `src/main/resources/db/migration/`. |
| MySQL 8 | Banco **`produtosdb`**. |
| ActiveMQ (Classic) | Broker JMS (`tcp://localhost:61616`). |
| Micrometer + Brave + Zipkin | Métricas e rastreamento distribuído. |
| dotenv-java | Carrega variáveis opcionais de arquivo `.env` na inicialização. |

---

## 3. Pré-requisitos

- **JDK 17** (ou superior compatível com o `release` do `pom.xml`).
- **Maven 3.8+**.
- **Docker / Docker Compose** (recomendado), para subir MySQL, ActiveMQ e Zipkin a partir do repositório **`vendas-ms`**.
- Opcional: cliente HTTP (**curl**, Postman, VS Code REST Client).

---

## 4. Infraestrutura compartilhada com o vendas-ms

O **`produtos-ms`** não inclui um `compose.yaml` próprio. Utilize o arquivo na raiz do projeto **`vendas-ms`**:

```powershell
Set-Location "caminho\para\vendas-ms"
docker compose up -d mysql zipkin activemq
```

Serviços relevantes para este microsserviço:

| Serviço | Porta (host) | Função |
|---------|----------------|--------|
| MySQL | **3306** | Banco `produtosdb` (além de `vendasdb`). |
| ActiveMQ | **61616** (JMS), **8161** (console web, admin/admin) | Fila `produto.queue`. |
| Zipkin | **9411** | Visualização de traces (`http://localhost:9411`). |

### Criação do banco `produtosdb`

No **`vendas-ms`**, o diretório **`mysql/init/`** é montado em `/docker-entrypoint-initdb.d`. O script `01-databases.sql` executa:

```sql
CREATE DATABASE IF NOT EXISTS produtosdb;
```

**Importante:** esse script roda apenas na **primeira inicialização** do volume MySQL. Se o volume já existia antes dessa configuração, crie o banco manualmente ou recrie o volume:

```powershell
docker compose exec mysql mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS produtosdb;"
```

(Ajuste o nome do container se for diferente; use `docker ps` para conferir.)

---

## 5. Configuração e variáveis de ambiente

Principais propriedades estão em **`src/main/resources/application.properties`**.

| Propriedade | Valor padrão / observação |
|-------------|---------------------------|
| `spring.application.name` | `produtos-ms` |
| `server.port` | **8082** |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/produtosdb` |
| `spring.datasource.username` | `${MYSQL_USER:root}` |
| `spring.datasource.password` | `${MYSQL_PASSWORD:root}` |
| `spring.activemq.broker-url` | `tcp://localhost:61616` |
| `spring.activemq.user` / `password` | `${ACTIVEMQ_USER:admin}` / `${ACTIVEMQ_PASSWORD:admin}` |
| `management.tracing.sampling.probability` | `1.0` |
| `management.zipkin.tracing.endpoint` | `http://localhost:9411/api/v2/spans` |

Variáveis podem ser definidas no sistema ou em arquivo **`.env`** na raiz do **`produtos-ms`** (veja **`.env.example`**). O arquivo **`.env`** não deve ser commitado (mantenha no `.gitignore`). O carregamento é feito na classe **`ProdutosMsApplication`** via **dotenv-java** (`ignoreIfMissing()`).

---

## 6. Como executar

### Compilar e testar

```powershell
Set-Location "caminho\para\produtos-ms"
mvn clean test
```

### Subir a aplicação

```powershell
mvn spring-boot:run
```

Ou gerar e executar o JAR:

```powershell
mvn -DskipTests package
java -jar target/produtos-ms-0.0.1-SNAPSHOT.jar
```

Aguarde no log uma linha equivalente a **`Started ProdutosMsApplication`**. O Tomcat escuta na porta **8082**.

---

## 7. Banco de dados e Flyway

`spring.jpa.hibernate.ddl-auto=none`: o schema é exclusivamente controlado pelo **Flyway**.

| Migração | Descrição |
|----------|-------------|
| `V1__create_produto.sql` | Tabela **`produto`** (`id` BINARY(16), nome, descrição, preço, categoria). |
| `V2__create_outbox_event.sql` | Tabela **`outbox_event`** (estrutura alinhada ao `vendas-ms`). |
| `V3__outbox_trace_context.sql` | Coluna **`trace_context`** (TEXT): JSON com headers de propagação da requisição HTTP para manter o mesmo **traceId** no job assíncrono (Zipkin). |
| `V4__fix_outbox_event_id_uuid_binary.sql` | Corrige a PK **`id`** para **`BINARY(16)`**. O Hibernate 6 persiste **`UUID`** dessa forma no MySQL; manter apenas **CHAR(36)** na PK causava erro **SQL 1366** (`Incorrect string value`) na inserção. |

Em bases já criadas antes da **V4**, o Flyway aplica **V4** automaticamente na próxima subida (há `DELETE FROM outbox_event` antes do `ALTER` para evitar lixo de testes).

---

## 8. API REST

Base path: **`/api/produtos`**.

| Método | Caminho | Descrição |
|--------|---------|-----------|
| GET | `/api/produtos` | Lista todos os produtos. |
| GET | `/api/produtos/{id}` | Detalhe por UUID. |
| POST | `/api/produtos` | Cria produto (**201**). Corpo JSON abaixo. |
| PUT | `/api/produtos/{id}` | Atualiza produto existente. |
| DELETE | `/api/produtos/{id}` | Remove (**204**). |

### Corpo JSON (POST / PUT)

| Campo | Obrigatório | Observação |
|-------|-------------|------------|
| `id` | Não (POST) | Se omitido, um UUID é gerado. |
| `nome` | Sim | Máx. 255 caracteres. |
| `descricao` | Não | Máx. 1024 caracteres. |
| `preco` | Sim | Numérico **> 0** (`@DecimalMin`). |
| `categoria` | Sim | Máx. 255 caracteres. |

### Exemplo `POST` (PowerShell)

```powershell
$body = @{
  nome = "Notebook"
  descricao = "16GB RAM"
  preco = 3500.00
  categoria = "Informática"
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://localhost:8082/api/produtos" -Method Post -Body $body -ContentType "application/json; charset=utf-8"
```

### Exemplo `curl`

```bash
curl -s -X POST "http://localhost:8082/api/produtos" -H "Content-Type: application/json" -d "{\"nome\":\"Teste\",\"descricao\":\"item\",\"preco\":99.99,\"categoria\":\"teste\"}"
```

---

## 9. Domínio, camadas e arquivos principais

```
src/main/java/br/com/fiap/produtosms/
├── ProdutosMsApplication.java          # @SpringBootApplication, @EnableScheduling, carrega .env
├── api/
│   ├── ProdutoRestController.java      # Endpoints REST /api/produtos
│   └── ApiExceptionHandler.java        # 404 (EntityNotFound), 400 (validação / IllegalArgumentException)
├── configs/
│   └── SecurityConfig.java             # CSRF desabilitado; /api/** e Actuator liberados
├── dto/
│   ├── ProdutoRequestDto.java          # Entrada validada (Bean Validation)
│   ├── ProdutoResponseDto.java         # Saída JSON
│   └── ProdutoPublicadoPayload.java    # JSON da mensagem JMS {"id":"<uuid>"}
├── entities/
│   ├── Produto.java
│   └── OutboxEvent.java                # Outbox (tipo, destination, payload, status, trace_context, ...)
├── jobs/
│   └── OutBoxJob.java                  # @Scheduled(fixedRate = 10000) — publica fila + injeta B3 na mensagem
├── repositories/
│   ├── ProdutoRepository.java
│   └── OutboxEventRepository.java      # Consulta nativa dos eventos PENDENTE (LIMIT 10)
└── service/
    ├── ProdutoService.java / ProdutoServiceImpl.java   # Transação + outbox + métrica + logs
    ├── OutBoxService.java / OutBoxServiceImpl.java
```

**Recursos:**

- `src/main/resources/application.properties` — configuração.
- `src/main/resources/logback-spring.xml` — padrão de log com **traceId** e **spanId** no MDC.
- `src/main/resources/db/migration/` — scripts Flyway.

**Testes:**

- `src/test/java/.../ProdutoRestControllerTest.java` — `@WebMvcTest` do controller com serviço mockado.

---

## 10. Outbox Pattern e mensageria

1. **`ProdutoServiceImpl`** (camada de serviço), ao **criar** ou **atualizar** produto na mesma **`@Transactional`**:
   - Persiste o **produto**.
   - Serializa o payload do evento: **`ProdutoPublicadoPayload`** → JSON `{"id":"<uuid>"}`.
   - Captura o contexto de trace da requisição (`Tracer` + `Propagator.inject` em um `Map` → JSON na coluna **`trace_context`**).
   - Insere **`OutboxEvent`** com `destination = produto.queue`, `type = PRODUTO`, `status = PENDENTE`.

2. **`OutBoxJob`** (a cada **10 segundos**):
   - Busca eventos pendentes.
   - Reidrata o trace pai a partir de **`trace_context`** (Brave **`Tracing.propagation().extractor`** sobre o `Map`).
   - Abre escopo com **`Tracer.currentTraceContext().newScope(...)`** e cria o span **`jms.outbox.publish`** com **`tracer.nextSpan().name(...).start()`**, mantendo vínculo com o trace HTTP no Zipkin.
   - Marca o evento como **ENVIADO**, persiste, envia via **`JmsTemplate.send`**, injetando headers B3 nas **propriedades JMS** (nomes com **underscore** em vez de **hyphen**, limitação JMS).

**Fila:** **`produto.queue`** (point-to-point no ActiveMQ).

---

## 11. Observabilidade

### Logs

- **SLF4J** com placeholders `{}` (sem concatenação de strings).
- Níveis: **INFO** para operações de negócio concluídas; **WARN** / **ERROR** para falhas.
- **`logback-spring.xml`**: padrão inclui `%X{traceId}` e `%X{spanId}` quando o rastreamento está ativo.

### Métricas

- Contador Micrometer **`produto.salvos`** — incrementado a cada salvamento que registra outbox com sucesso.
- Consulta: `GET http://localhost:8082/actuator/metrics/produto.salvos`

### Actuator

Endpoints expostos (ver `application.properties`): entre outros **health**, **info**, **metrics**, **prometheus**, **httpexchanges**.

Exemplos:

- `GET http://localhost:8082/actuator/health`
- `GET http://localhost:8082/actuator/metrics`

### Zipkin

- Taxa de amostragem **100%** (`management.tracing.sampling.probability=1.0`).
- Endpoint de envio: **`http://localhost:9411/api/v2/spans`** (servidor Zipkin do compose do `vendas-ms`).

Para evidência de CP5 (trace único ligando HTTP → job → consumidor no **`vendas-ms`**), use a UI do Zipkin após disparar um **POST** e aguardar o job (~10 s + consumo).

---

## 12. Integração com o vendas-ms

| Item | Detalhe |
|------|---------|
| **Fila** | `produto.queue` |
| **Consumidor** | Classe **`ProdutoCatalogConsumer`** no projeto **`vendas-ms`** (`external_interface/jms/`). |
| **Contrato JSON** | Mesmo formato que **`ProdutoPublicadoPayload`**: campo **`id`** (UUID). |
| **Trace** | Headers B3 nas propriedades JMS; o consumidor usa **`Tracing`** (Brave) para extrair o contexto da **`Message`** e continuar o span **`jms.produto.consume`**. |

Fluxo resumido:

1. Cliente → **POST** `produtos-ms:8082` → trace iniciado.  
2. Job → publica mensagem com contexto propagado.  
3. **`vendas-ms`** → consome → log **INFO** com código do produto.

---

## 13. Testes

- **`mvn test`** executa testes unitários / slice (`ProdutoRestControllerTest`).
- Não há necessidade de MySQL nos testes padrão do controller (serviço mockado).

---

## 14. Problemas conhecidos e soluções

| Sintoma | Causa provável | Ação |
|---------|----------------|------|
| **release version X not supported** | JDK inferior ao `java.version` do `pom.xml`. | Instalar JDK compatível ou alinhar `<java.version>`. |
| Conexão recusada MySQL / ActiveMQ | Compose parado ou porta ocupada. | `docker compose up -d` no `vendas-ms`; conferir `docker ps`. |
| Banco `produtosdb` não existe | Volume MySQL antigo sem script init. | `CREATE DATABASE produtosdb` manualmente (ver [§4](#4-infraestrutura-compartilhada-com-o-vendas-ms)). |
| **SQL 1366** ao salvar produto / outbox | PK `outbox_event.id` incompatível com UUID Hibernate. | Garantir que a migração **V4** foi aplicada (`flyway_schema_history`). |
| **400 Bad Request** no POST | JSON inválido ou validação (`preco` ≤ 0, campos obrigatórios). | Validar corpo e **charset UTF-8**. |
| Zipkin sem trace completo | Zipkin ou apps parados; job ainda não rodou. | Subir Zipkin, aguardar até ~10 s após salvar produto; conferir **`vendas-ms`** na mesma rede ActiveMQ. |

---

## 15. Histórico do projeto

- Origem: cópia de trabalho **`vendas-ms-cp1`** (CP1 com módulo de produtos embutido).

---

## 16. Manutenibilidade e próximos passos

O desenho segue o **Outbox Pattern** já usado no **`vendas-ms`**, o que facilita revisão acadêmica e evolução (novas filas gravando apenas novos registros na mesma tabela `outbox_event`). A coluna **`trace_context`** é um acréscimo pontual para unir o span HTTP ao job **sem** depender do mesmo thread — aceitável para laboratório; em produção avalie armazenamento de contexto W3C/B3 padronizado e políticas de retenção.

Melhorias opcionais: fila **DLQ**, **idempotência** no consumidor, perfil **`prod`** com amostragem de trace reduzida, **OpenAPI/Swagger**, testes de integração com **Testcontainers** (MySQL + ActiveMQ).

---
