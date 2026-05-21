package br.com.fiap.produtosms.dto;

import br.com.fiap.produtosms.entities.Produto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProdutoResponseDto(
        UUID id,
        String nome,
        String descricao,
        BigDecimal preco,
        String categoria
) {
    public static ProdutoResponseDto from(Produto p) {
        return new ProdutoResponseDto(p.getId(), p.getNome(), p.getDescricao(), p.getPreco(), p.getCategoria());
    }
}
