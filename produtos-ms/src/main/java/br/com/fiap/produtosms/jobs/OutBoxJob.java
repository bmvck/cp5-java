package br.com.fiap.produtosms.jobs;

import brave.Tracing;
import brave.propagation.TraceContextOrSamplingFlags;
import io.micrometer.tracing.brave.bridge.BraveTraceContext;
import br.com.fiap.produtosms.entities.OutboxEvent;
import br.com.fiap.produtosms.service.OutBoxService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import jakarta.jms.JMSException;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedRuntimeException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OutBoxJob {

    private final OutBoxService outBoxService;
    private final JmsTemplate jmsTemplate;
    private final Tracer tracer;
    private final Propagator propagator;
    private final Tracing braveTracing;
    private final ObjectMapper objectMapper;
    private final Logger logger = LoggerFactory.getLogger(OutBoxJob.class);

    public OutBoxJob(OutBoxService outBoxService, JmsTemplate jmsTemplate,
                     Tracer tracer, Propagator propagator, Tracing braveTracing,
                     ObjectMapper objectMapper) {
        this.outBoxService = outBoxService;
        this.jmsTemplate = jmsTemplate;
        this.tracer = tracer;
        this.propagator = propagator;
        this.braveTracing = braveTracing;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedRate = 10000)
    public void eventosPendentes() {
        final List<OutboxEvent> pendentes = this.outBoxService.findPedentesToProcess();
        for (OutboxEvent outboxEvent : pendentes) {
            try {
                publish(outboxEvent);
                logger.info("Evento {} pendente processado com sucesso", outboxEvent.getId());
            } catch (Exception e) {
                logger.error("Falha ao publicar outbox {}: {}", outboxEvent.getId(), e.getMessage(), e);
            }
        }
    }

    @Transactional
    void publish(OutboxEvent outboxEvent) throws Exception {
        TraceContext parentTrace = resolveParentTrace(outboxEvent);

        final Span span;
        if (parentTrace != null) {
            try (var ignoredScope = tracer.currentTraceContext().newScope(parentTrace)) {
                span = tracer.nextSpan().name("jms.outbox.publish")
                        .tag("destination", outboxEvent.getDestination())
                        .tag("outbox.event.id", outboxEvent.getId().toString())
                        .start();
            }
        } else {
            span = tracer.nextSpan().name("jms.outbox.publish")
                    .tag("destination", outboxEvent.getDestination())
                    .tag("outbox.event.id", outboxEvent.getId().toString())
                    .start();
        }

        try (var ignored = tracer.withSpan(span)) {
            outboxEvent.marcarComoEnviado();
            this.outBoxService.save(outboxEvent);

            this.jmsTemplate.send(outboxEvent.getDestination(), session -> {
                var message = session.createTextMessage(outboxEvent.getPayload());

                propagator.inject(span.context(), message, (msg, key, value) -> {
                    try {
                        msg.setStringProperty(key.replace("-", "_"), value);
                    } catch (JMSException e) {
                        logger.warn("Falha ao injetar header de trace: {}", key, e);
                    }
                });
                return message;
            });

        } catch (NestedRuntimeException e) {
            span.error(e);
            throw new Exception("Falha ao processar outbox: " + outboxEvent.getId());
        } finally {
            span.end();
        }
    }

    private TraceContext resolveParentTrace(OutboxEvent outboxEvent) {
        String raw = outboxEvent.getTraceContext();
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            Map<String, String> headers = objectMapper.readValue(raw, new TypeReference<LinkedHashMap<String, String>>() {
            });
            TraceContextOrSamplingFlags extracted =
                    braveTracing.propagation().extractor((Map<String, String> m, String k) -> m.get(k)).extract(headers);
            brave.propagation.TraceContext braveTc = extracted.context();
            return braveTc != null ? BraveTraceContext.fromBrave(braveTc) : null;
        } catch (Exception e) {
            logger.warn("trace_context inválido no outbox {}: {}", outboxEvent.getId(), e.getMessage());
            return null;
        }
    }
}
