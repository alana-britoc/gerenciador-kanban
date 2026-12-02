package br.com.kanban.service;
import br.com.kanban.service.QuadroService;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.estrutural.ItemQuadro;
import br.com.kanban.service.ColunaService.ResumoColuna;

@DataJpaTest
@Import({CartaoService.class, ColunaService.class, QuadroService.class})
class ColunaServiceTest {

    @Autowired
    private QuadroService quadroService;

    private long quadroId() {
        return quadroService.padrao().getId();
    }

    @Autowired
    private ColunaService colunas;

    @Autowired
    private CartaoService cartoes;

    @BeforeEach
    void criarColunas() {
        colunas.criarColunasIniciais();
    }

    private List<String> nomes() {
        return colunas.listar().stream().map(ResumoColuna::nome).toList();
    }

    private ResumoColuna porNome(String nome) {
        return colunas.listar().stream().filter(c -> c.nome().equals(nome)).findFirst().orElseThrow();
    }

    private ItemQuadro novoCartao() {
        return cartoes.criar(quadroId(), TipoCartao.TAREFA, "Cartão", "", "detalhe");
    }

    @Test
    void comecaComAsTresColunasIniciaisEFeitoComoConclusao() {
        assertEquals(List.of("A fazer", "Fazendo", "Feito"), nomes());
        assertTrue(porNome("Feito").conclusao());
        assertEquals(1, colunas.listar().stream().filter(ResumoColuna::conclusao).count());
    }

    @Test
    void colunasIniciaisNaoSaoCriadasDeNovo() {
        colunas.criarColunasIniciais();
        assertEquals(3, colunas.listar().size());
    }

    @Test
    void colunaNovaEntraNoFimSemLimiteENaoEDeConclusao() {
        ResumoColuna revisao = colunas.criar("  Revisão  ", null);

        assertEquals("Revisão", revisao.nome());
        assertEquals(3, revisao.posicao());
        assertNull(revisao.limite());
        assertFalse(revisao.conclusao());
        assertEquals(List.of("A fazer", "Fazendo", "Feito", "Revisão"), nomes());
    }

    @Test
    void nomeRepetidoOuVazioERecusado() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> colunas.criar("fazendo", null));
        assertTrue(e.getMessage().contains("Fazendo"));
        assertThrows(IllegalArgumentException.class, () -> colunas.criar("  ", null));
        assertThrows(IllegalArgumentException.class, () -> colunas.criar("x".repeat(61), null));
    }

    @Test
    void renomearEMudarOLimite() {
        long id = porNome("Fazendo").id();

        ResumoColuna editada = colunas.editar(id, "Em andamento", 2);

        assertEquals("Em andamento", editada.nome());
        assertEquals(2, editada.limite());
        assertNull(colunas.editar(id, "Em andamento", null).limite());
        // renomear para o próprio nome, mudando só maiúsculas, não conta como repetido
        assertEquals("EM ANDAMENTO", colunas.editar(id, "EM ANDAMENTO", null).nome());
        assertThrows(IllegalArgumentException.class, () -> colunas.editar(id, "Feito", null));
        assertThrows(IllegalArgumentException.class, () -> colunas.editar(id, "Em andamento", 0));
    }

    @Test
    void reordenarRecebeTodasAsColunas() {
        List<Long> ids = colunas.listar().stream().map(ResumoColuna::id).toList();

        colunas.reordenar(List.of(ids.get(2), ids.get(0), ids.get(1)));

        assertEquals(List.of("Feito", "A fazer", "Fazendo"), nomes());
        assertEquals(List.of(0, 1, 2), colunas.listar().stream().map(ResumoColuna::posicao).toList());
        assertThrows(IllegalArgumentException.class, () -> colunas.reordenar(List.of(ids.get(0), ids.get(1))));
        assertThrows(IllegalArgumentException.class,
                () -> colunas.reordenar(List.of(ids.get(0), ids.get(0), ids.get(1))));
        assertThrows(IllegalArgumentException.class, () -> colunas.reordenar(List.of(ids.get(0), ids.get(1), 999L)));
    }

    @Test
    void cartaoNovoEntraNaPrimeiraColunaDaOrdemAtual() {
        List<Long> ids = colunas.listar().stream().map(ResumoColuna::id).toList();
        colunas.reordenar(List.of(ids.get(1), ids.get(0), ids.get(2)));

        assertEquals(ids.get(1), novoCartao().getColunaId());
    }

    @Test
    void soUmaColunaEDeConclusao() {
        long revisao = colunas.criar("Revisão", null).id();

        colunas.marcarConclusao(revisao);

        assertTrue(porNome("Revisão").conclusao());
        assertFalse(porNome("Feito").conclusao());
        assertEquals(1, colunas.listar().stream().filter(ResumoColuna::conclusao).count());
    }

    @Test
    void removerColunaVaziaFechaAsPosicoes() {
        long fazendo = porNome("Fazendo").id();

        colunas.remover(fazendo);

        assertEquals(List.of("A fazer", "Feito"), nomes());
        assertEquals(List.of(0, 1), colunas.listar().stream().map(ResumoColuna::posicao).toList());
        assertThrows(NoSuchElementException.class, () -> colunas.buscar(fazendo));
    }

    @Test
    void naoRemoveColunaComCartoes() {
        novoCartao();

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> colunas.remover(porNome("A fazer").id()));

        assertTrue(e.getMessage().contains("1 cartão"));
        assertEquals(3, colunas.listar().size());
    }

    @Test
    void naoRemoveAColunaDeConclusao() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> colunas.remover(porNome("Feito").id()));

        assertTrue(e.getMessage().contains("conclusão"));
    }

    @Test
    void naoRemoveAUltimaColuna() {
        colunas.remover(porNome("A fazer").id());
        colunas.remover(porNome("Fazendo").id());

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> colunas.remover(porNome("Feito").id()));

        assertTrue(e.getMessage().contains("pelo menos uma coluna"));
    }

    @Test
    void limiteValeParaColunaCriadaPeloUsuario() {
        long revisao = colunas.criar("Revisão", 1).id();
        cartoes.mover(novoCartao().getId(), revisao);
        long outro = novoCartao().getId();

        ColunaCheiaException e = assertThrows(ColunaCheiaException.class, () -> cartoes.mover(outro, revisao));

        assertEquals("A coluna Revisão está cheia (limite de 1 cartão)", e.getMessage());
        assertEquals(1, porNome("Revisão").quantidade());
    }

    @Test
    void moverParaColunaInexistenteFalha() {
        long id = novoCartao().getId();
        assertThrows(NoSuchElementException.class, () -> cartoes.mover(id, 999));
    }

    @Test
    void quantidadePodeSerContadaPorQuadro() {
        long ia = quadroService.criar("Projeto IA").id();
        long estudos = quadroService.criar("Estudos").id();
        cartoes.criar(ia, TipoCartao.TAREFA, "a", "", "detalhe");
        cartoes.criar(ia, TipoCartao.TAREFA, "b", "", "detalhe");
        cartoes.criar(estudos, TipoCartao.TAREFA, "c", "", "detalhe");

        assertEquals(2, colunas.listar(ia).get(0).quantidade());
        assertEquals(1, colunas.listar(estudos).get(0).quantidade());
        assertEquals(3, colunas.listar().get(0).quantidade());
    }
}
