package br.com.fiap.produtosms.service;

import br.com.fiap.produtosms.entities.Produto;

import java.util.List;
import java.util.UUID;

public interface ProdutoService {

    List<Produto> findAll();

    Produto findById(UUID id);

    Produto create(Produto produto);

    Produto update(UUID id, Produto dados);

    void deleteById(UUID id);
}
