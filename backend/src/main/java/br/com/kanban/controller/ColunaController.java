package br.com.kanban.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.kanban.domain.Coluna;
import br.com.kanban.service.ColunaService;
import br.com.kanban.service.ColunaService.ResumoColuna;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/colunas")
public class ColunaController {

    private final ColunaService service;

    public ColunaController(ColunaService service) {
        this.service = service;
    }

    /** limite null: a coluna não tem limite de cartões. */
    public record DadosColuna(@NotBlank @Size(max = Coluna.TAMANHO_NOME) String nome, @Positive Integer limite) {}

    public record Ordem(@NotEmpty List<@NotNull Long> ids) {}

    // [{"id":2,"nome":"Fazendo","posicao":1,"conclusao":false,"limite":3,"quantidade":2}, ...], em ordem
    @GetMapping
    public List<ResumoColuna> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResumoColuna criar(@Valid @RequestBody DadosColuna dados) {
        return service.criar(dados.nome(), dados.limite());
    }

    @PatchMapping("/{id}")
    public ResumoColuna editar(@PathVariable long id, @Valid @RequestBody DadosColuna dados) {
        return service.editar(id, dados.nome(), dados.limite());
    }

    @PutMapping("/ordem")
    public List<ResumoColuna> reordenar(@Valid @RequestBody Ordem ordem) {
        return service.reordenar(ordem.ids());
    }

    @PutMapping("/{id}/conclusao")
    public ResumoColuna marcarConclusao(@PathVariable long id) {
        return service.marcarConclusao(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable long id) {
        service.remover(id);
    }
}
