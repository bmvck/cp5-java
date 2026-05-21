package br.com.fiap.produtosms.api;

import br.com.fiap.produtosms.dto.ProdutoRequestDto;
import br.com.fiap.produtosms.dto.ProdutoResponseDto;
import br.com.fiap.produtosms.entities.Produto;
import br.com.fiap.produtosms.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoRestController {

    private final ProdutoService produtoService;

    public ProdutoRestController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @GetMapping
    public List<ProdutoResponseDto> listar() {
        return produtoService.findAll().stream().map(ProdutoResponseDto::from).toList();
    }

    @GetMapping("/{id}")
    public ProdutoResponseDto obter(@PathVariable UUID id) {
        return ProdutoResponseDto.from(produtoService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponseDto criar(@Valid @RequestBody ProdutoRequestDto dto) {
        Produto p = new Produto(dto.id(), dto.nome(), dto.descricao(), dto.preco(), dto.categoria());
        return ProdutoResponseDto.from(produtoService.create(p));
    }

    @PutMapping("/{id}")
    public ProdutoResponseDto atualizar(@PathVariable UUID id, @Valid @RequestBody ProdutoRequestDto dto) {
        Produto dados = new Produto(id, dto.nome(), dto.descricao(), dto.preco(), dto.categoria());
        return ProdutoResponseDto.from(produtoService.update(id, dados));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable UUID id) {
        produtoService.deleteById(id);
    }
}
