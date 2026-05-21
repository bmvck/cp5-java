package br.com.fiap.produtosms.service;

import br.com.fiap.produtosms.dto.ProdutoPublicadoPayload;
import br.com.fiap.produtosms.entities.OutboxEvent;
import br.com.fiap.produtosms.entities.Produto;
import br.com.fiap.produtosms.repositories.ProdutoRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
class ProdutoServiceImpl implements ProdutoService {

    private static final String METRIC_PRODUTO_SALVOS = "produto.salvos";

    private final ProdutoRepository produtoRepository;
    private final EntityManager entityManager;
    private final OutBoxService outBoxService;
    private final ObjectMapper objectMapper;
    private final Tracer tracer;
    private final Propagator propagator;
    private final Counter produtoSalvosCounter;
    private final Logger logger = LoggerFactory.getLogger(ProdutoServiceImpl.class);

    ProdutoServiceImpl(ProdutoRepository produtoRepository,
                       EntityManager entityManager,
                       OutBoxService outBoxService,
                       ObjectMapper objectMapper,
                       Tracer tracer,
                       Propagator propagator,
                       MeterRegistry meterRegistry) {
        this.produtoRepository = produtoRepository;
        this.entityManager = entityManager;
        this.outBoxService = outBoxService;
        this.objectMapper = objectMapper;
        this.tracer = tracer;
        this.propagator = propagator;
        this.produtoSalvosCounter = Counter.builder(METRIC_PRODUTO_SALVOS)
                .description("Salvamentos de produto (criação ou atualização)")
                .register(meterRegistry);
    }

    @Override
    public List<Produto> findAll() {
        return produtoRepository.findAll();
    }

    @Override
    public Produto findById(UUID id) {
        return produtoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Produto não encontrado: " + id));
    }

    @Override
    @Transactional
    public Produto create(Produto incoming) {
        if (incoming.getId() == null) {
            incoming.setId(UUID.randomUUID());
        }
        UUID id = incoming.getId();
        produtoRepository.findById(id).ifPresent(p -> {
            throw new IllegalArgumentException("Produto já existe com id=" + id + "; use PUT para atualizar.");
        });
        entityManager.persist(incoming);
        registrarOutboxENotificar(incoming.getId());
        logger.info("Produto criado: id={}, nome={}, categoria={}", incoming.getId(), incoming.getNome(), incoming.getCategoria());
        return incoming;
    }

    @Override
    @Transactional
    public Produto update(UUID id, Produto dados) {
        Produto existing = produtoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Produto não encontrado: " + id));
        existing.setNome(dados.getNome());
        existing.setDescricao(dados.getDescricao());
        existing.setPreco(dados.getPreco());
        existing.setCategoria(dados.getCategoria());
        registrarOutboxENotificar(id);
        logger.info("Produto atualizado: id={}, nome={}", id, existing.getNome());
        return existing;
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        if (!produtoRepository.existsById(id)) {
            throw new EntityNotFoundException("Produto não encontrado: " + id);
        }
        produtoRepository.deleteById(id);
        logger.debug("Produto removido: id={}", id);
    }

    private void registrarOutboxENotificar(UUID produtoId) {
        try {
            String payload = objectMapper.writeValueAsString(new ProdutoPublicadoPayload(produtoId));
            outBoxService.save(new OutboxEvent(produtoId.toString(), "PRODUTO", "produto.queue", payload,
                    captureTraceContextIfAny()));
            produtoSalvosCounter.increment();
        } catch (JsonProcessingException e) {
            logger.error("Falha ao serializar payload do outbox para produto {}", produtoId, e);
            throw new IllegalStateException("Não foi possível registrar evento de catálogo", e);
        }
    }

    /**
     * Persiste headers de propagação da requisição HTTP atual para o job publicar sob o mesmo traceId no Zipkin.
     */
    private String captureTraceContextIfAny() {
        Span current = tracer.currentSpan();
        if (current == null) {
            return null;
        }
        Map<String, String> carrier = new LinkedHashMap<>();
        propagator.inject(current.context(), carrier, Map::put);
        try {
            return objectMapper.writeValueAsString(carrier);
        } catch (JsonProcessingException e) {
            logger.warn("Falha ao serializar trace_context: {}", e.getMessage());
            return null;
        }
    }
}
