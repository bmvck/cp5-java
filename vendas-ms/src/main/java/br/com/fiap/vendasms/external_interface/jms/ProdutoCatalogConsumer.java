package br.com.fiap.vendasms.external_interface.jms;

import brave.Tracing;
import brave.propagation.TraceContextOrSamplingFlags;
import io.micrometer.tracing.brave.bridge.BraveTraceContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ProdutoCatalogConsumer {

    private static final Logger logger = LoggerFactory.getLogger(ProdutoCatalogConsumer.class);

    private final ObjectMapper objectMapper;
    private final Tracer tracer;
    private final Tracing braveTracing;

    public ProdutoCatalogConsumer(ObjectMapper objectMapper, Tracer tracer, Tracing braveTracing) {
        this.objectMapper = objectMapper;
        this.tracer = tracer;
        this.braveTracing = braveTracing;
    }

    /**
     * Payload alinhado ao JSON publicado pelo produtos-ms ({@code ProdutoPublicadoPayload}).
     */
    public record ProdutoPublicadoPayload(UUID id) {
    }

    @JmsListener(destination = "produto.queue")
    public void onMessage(Message message) throws JMSException {
        TraceContextOrSamplingFlags extracted =
                braveTracing.propagation().extractor(this::readStringProperty).extract(message);
        brave.propagation.TraceContext braveParent = extracted.context();

        TraceContext parentTrace = braveParent != null ? BraveTraceContext.fromBrave(braveParent) : null;

        final Span span;
        if (parentTrace != null) {
            try (var ignoredScope = tracer.currentTraceContext().newScope(parentTrace)) {
                span = tracer.nextSpan().name("jms.produto.consume").start();
            }
        } else {
            span = tracer.nextSpan().name("jms.produto.consume").start();
        }

        try (var ignored = tracer.withSpan(span)) {
            String body = message instanceof TextMessage tm ? tm.getText() : "";
            ProdutoPublicadoPayload payload = objectMapper.readValue(body, ProdutoPublicadoPayload.class);
            logger.info("Catálogo atualizado — produto recebido: codigo={}", payload.id());
        } catch (Exception e) {
            span.error(e);
            logger.error("Erro ao processar produto.queue: {}", e.getMessage(), e);
        } finally {
            span.end();
        }
    }

    private String readStringProperty(Message carrier, String key) {
        try {
            return carrier.getStringProperty(key.replace('-', '_'));
        } catch (JMSException e) {
            return null;
        }
    }
}
