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
import br.com.kanban.patterns.estrutural.QuadroFacade;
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

    private final QuadroFacade quadro;

    public ColunaController(QuadroFacade quadro) {
        this.quadro = quadro;
    }

    /** limite null: a coluna não tem limite de cartões. */
    public record DadosColuna(@NotBlank @Size(max = Coluna.TAMANHO_NOME) String nome, @Positive Integer limite) {}

    public record Ordem(@NotEmpty List<@NotNull Long> ids) {}

    // [{"id":2,"nome":"Fazendo","posicao":1,"conclusao":false,"limite":3,"quantidade":2}, ...], em ordem
    @GetMapping
    public List<ResumoColuna> listar() {
        return quadro.listarColunas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResumoColuna criar(@Valid @RequestBody DadosColuna dados) {
        return quadro.criarColuna(dados.nome(), dados.limite());
    }

    @PatchMapping("/{id}")
    public ResumoColuna editar(@PathVariable long id, @Valid @RequestBody DadosColuna dados) {
        return quadro.editarColuna(id, dados.nome(), dados.limite());
    }

    @PutMapping("/ordem")
    public List<ResumoColuna> reordenar(@Valid @RequestBody Ordem ordem) {
        return quadro.reordenarColunas(ordem.ids());
    }

    @PutMapping("/{id}/conclusao")
    public ResumoColuna marcarConclusao(@PathVariable long id) {
        return quadro.marcarConclusao(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable long id) {
        quadro.removerColuna(id);
    }
}
