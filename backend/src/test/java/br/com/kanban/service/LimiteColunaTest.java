package br.com.kanban.service;
import br.com.kanban.service.QuadroService;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.kanban.repository.ColunaRepository;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.estrutural.ItemQuadro;

@DataJpaTest
@Import({CartaoService.class, ColunaService.class, QuadroService.class})
class LimiteColunaTest {

    @Autowired
    private QuadroService quadroService;

    private long quadroId() {
        return quadroService.padrao().getId();
    }

    @Autowired
    private ColunaService colunaService;

    // no @DataJpaTest o ApplicationRunner não roda, então as colunas são criadas aqui
    @BeforeEach
    void criarColunas() {
        colunaService.criarColunasIniciais();
    }

    @Autowired
    private ColunaRepository colunaRepositorio;

    /** Id da coluna pelo nome; as colunas iniciais são "A fazer", "Fazendo" e "Feito". */
    private long coluna(String nome) {
        return colunaRepositorio.findByNomeIgnoreCase(nome).orElseThrow().getId();
    }

    private void limitar(String nome, int limite) {
        colunaService.editar(coluna(nome), nome, limite);
    }

    @Autowired
    private CartaoService service;

    private ItemQuadro novo(String titulo) {
        return service.criar(quadroId(), TipoCartao.TAREFA, titulo, "", "detalhe");
    }

    @Test
    void colunaCheiaRecusaOMovimentoEMantemOCartaoOndeEstava() {
        limitar("Fazendo", 2);
        service.mover(novo("a").getId(), coluna("Fazendo"));
        service.mover(novo("b").getId(), coluna("Fazendo"));
        ItemQuadro c = novo("c");

        ColunaCheiaException e = assertThrows(ColunaCheiaException.class,
                () -> service.mover(c.getId(), coluna("Fazendo")));

        assertTrue(e.getMessage().contains("Fazendo"));
        assertTrue(e.getMessage().contains("2"));
        assertEquals(coluna("A fazer"), service.item(c.getId()).getColunaId());
    }

    @Test
    void semLimiteAColunaAceitaQuantosCartoesForem() {
        for (int i = 0; i < 5; i++) {
            service.mover(novo("c" + i).getId(), coluna("Feito"));
        }

        assertEquals(5, colunaService.listar().get(2).quantidade());
    }

    @Test
    void liberarUmaVagaPermiteMoverDeNovo() {
        limitar("Fazendo", 1);
        ItemQuadro a = novo("a");
        ItemQuadro b = novo("b");
        service.mover(a.getId(), coluna("Fazendo"));
        assertThrows(ColunaCheiaException.class, () -> service.mover(b.getId(), coluna("Fazendo")));

        service.mover(a.getId(), coluna("Feito"));

        assertEquals(coluna("Fazendo"), service.mover(b.getId(), coluna("Fazendo")).getColunaId());
    }

    @Test
    void moverParaAColunaEmQueJaEstaNaoContaComoEntrada() {
        limitar("Fazendo", 1);
        ItemQuadro a = novo("a");
        service.mover(a.getId(), coluna("Fazendo"));

        assertDoesNotThrow(() -> service.mover(a.getId(), coluna("Fazendo")));
    }

    @Test
    void resumoMostraQuantidadeELimiteDeCadaColuna() {
        limitar("Fazendo", 3);
        service.mover(novo("a").getId(), coluna("Fazendo"));
        service.mover(novo("b").getId(), coluna("Fazendo"));

        ColunaService.ResumoColuna fazendo = colunaService.listar().get(1);
        assertEquals(2, fazendo.quantidade());
        assertEquals(3, fazendo.limite());
        assertNull(colunaService.listar().get(0).limite());
    }
}