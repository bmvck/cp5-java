package br.com.fiap.produtosms.dto;

import java.util.UUID;

/**
 * JSON enviado na fila {@code produto.queue}; deve permanecer alinhado ao consumidor em vendas-ms.
 */
public record ProdutoPublicadoPayload(UUID id) {
}
