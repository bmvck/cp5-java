package br.com.fiap.produtosms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record ProdutoRequestDto(
        UUID id,

        @NotBlank @Size(max = 255)
        String nome,

        @Size(max = 1024)
        String descricao,

        @NotNull @DecimalMin(value = "0.0", inclusive = false)
        BigDecimal preco,

        @NotBlank @Size(max = 255)
        String categoria
) {
}
