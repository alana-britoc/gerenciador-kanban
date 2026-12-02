package br.com.kanban.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.estrutural.ItemQuadro;
import br.com.kanban.patterns.estrutural.QuadroFacade;
import br.com.kanban.patterns.estrutural.TipoExtra;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/cartoes")
public class CartaoController {

    private final QuadroFacade quadro;

    public CartaoController(QuadroFacade quadro) {
        this.quadro = quadro;
    }

    public record NovoCartao(@NotNull Long quadroId,
                             @NotNull TipoCartao tipo,
                             @NotBlank @Size(max = Cartao.TAMANHO_TITULO) String titulo,
                             @Size(max = Cartao.TAMANHO_TEXTO) String descricao,
                             @NotBlank @Size(max = Cartao.TAMANHO_TEXTO) String detalhe) {}

    public record EdicaoCartao(@NotBlank @Size(max = Cartao.TAMANHO_TITULO) String titulo,
                               @Size(max = Cartao.TAMANHO_TEXTO) String descricao,
                               @NotBlank @Size(max = Cartao.TAMANHO_TEXTO) String detalhe) {}

    public record Movimento(@NotNull Long colunaId) {}

    public record NovoExtra(@NotNull TipoExtra tipo,
                            @NotBlank @Size(max = Cartao.TAMANHO_TITULO) String valor) {}

    // GET /api/cartoes?quadroId=1: só os cartões desse quadro
    @GetMapping
    public List<ItemQuadro> listar(@RequestParam long quadroId) {
        return quadro.listarCartoes(quadroId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemQuadro criar(@Valid @RequestBody NovoCartao novo) {
        return quadro.criarCartao(novo.quadroId(), novo.tipo(), novo.titulo(), novo.descricao(), novo.detalhe());
    }

    @PatchMapping("/{id}/coluna")
    public ItemQuadro mover(@PathVariable long id, @Valid @RequestBody Movimento movimento) {
        return quadro.moverCartao(id, movimento.colunaId());
    }

    @PostMapping("/{id}/extras")
    public ItemQuadro adicionarExtra(@PathVariable long id, @Valid @RequestBody NovoExtra extra) {
        return quadro.adicionarExtra(id, extra.tipo(), extra.valor());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable long id) {
        quadro.removerCartao(id);
    }

    @PatchMapping("/{id}")
    public ItemQuadro editar(@PathVariable long id, @Valid @RequestBody EdicaoCartao edicao) {
        return quadro.editarCartao(id, edicao.titulo(), edicao.descricao(), edicao.detalhe());
    }

    @DeleteMapping("/{id}/extras/{tipo}")
    public ItemQuadro removerExtra(@PathVariable long id, @PathVariable TipoExtra tipo,
                                   @RequestParam(required = false) String valor) {
        return quadro.removerExtra(id, tipo, valor);
    }
}