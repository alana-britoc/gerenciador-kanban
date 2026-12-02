package br.com.kanban.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.kanban.domain.Quadro;
import br.com.kanban.service.QuadroResumo;
import br.com.kanban.service.QuadroService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/quadros")
public class QuadrosController {

    private final QuadroService service;

    public QuadrosController(QuadroService service) {
        this.service = service;
    }

    public record NovoQuadro(@NotBlank @Size(max = Quadro.TAMANHO_NOME) String nome) {}

    @GetMapping
    public List<QuadroResumo> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuadroResumo criar(@Valid @RequestBody NovoQuadro novo) {
        return service.criar(novo.nome());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable long id) {
        service.remover(id);
    }
}