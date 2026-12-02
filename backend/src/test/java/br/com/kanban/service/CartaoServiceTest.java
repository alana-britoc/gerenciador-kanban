package br.com.kanban.service;
import br.com.kanban.service.QuadroService;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import br.com.kanban.repository.ColunaRepository;
import br.com.kanban.domain.Extras;
import br.com.kanban.domain.Prioridade;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.estrutural.ItemQuadro;
import br.com.kanban.patterns.estrutural.TipoExtra;

@DataJpaTest
@Import({CartaoService.class, ColunaService.class, QuadroService.class})
class CartaoServiceTest {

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

    @Autowired
    private CartaoService service;

    @Autowired
    private TestEntityManager em;

    /** Grava no banco e descarta o cache do JPA, para a próxima leitura vir do banco. */
    private void recarregarDoBanco() {
        em.flush();
        em.clear();
    }

    @Test
    void cartaoNovoComecaEmAFazer() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "teste", "", "Concluído");
        assertEquals(coluna("A fazer"), c.getColunaId());
    }

    @Test
    void moverTrocaAColuna() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.BUG, "teste", "", "Abrir o quadro");
        assertEquals(coluna("Fazendo"), service.mover(c.getId(), coluna("Fazendo")).getColunaId());
    }

    @Test
    void criarDelegaAsRegrasEListarRemoverContinuamFuncionando() {
        int quantidade = service.listar(quadroId()).size();

        assertThrows(IllegalArgumentException.class,
                () -> service.criar(quadroId(), TipoCartao.MELHORIA, "Busca", "", " "));
        assertEquals(quantidade, service.listar(quadroId()).size());

        ItemQuadro cartao = service.criar(quadroId(), TipoCartao.MELHORIA, "Busca", "", "Facilita encontrar cartões");
        assertEquals(TipoCartao.MELHORIA, cartao.getTipo());
        assertEquals("Facilita encontrar cartões", cartao.getDetalhe());
        assertEquals(quantidade + 1, service.listar(quadroId()).size());
        service.remover(cartao.getId());
        assertEquals(quantidade, service.listar(quadroId()).size());
    }

    @Test
    void extrasSeMantemAoMoverEAparecemNaListagem() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "Tela", "", "Quadro aparece");

        service.adicionarExtra(c.getId(), TipoExtra.PRIORIDADE, "ALTA");
        service.adicionarExtra(c.getId(), TipoExtra.ETIQUETA, "front");
        service.mover(c.getId(), coluna("Fazendo"));

        ItemQuadro item = service.item(c.getId());
        assertEquals(coluna("Fazendo"), item.getColunaId());
        assertEquals(Prioridade.ALTA, item.getExtras().prioridade());
        assertEquals(List.of("front"), item.getExtras().etiquetas());

        ItemQuadro listado = service.listar(quadroId()).stream()
                .filter(i -> i.getId() == c.getId()).findFirst().orElseThrow();
        assertEquals(item.getExtras(), listado.getExtras());
    }

    @Test
    void extraEmCartaoInexistenteFalha() {
        assertThrows(NoSuchElementException.class,
                () -> service.adicionarExtra(999, TipoExtra.ETIQUETA, "front"));
    }

    @Test
    void bugNasceComPrioridadeAltaEPermiteSubstituir() {
        ItemQuadro bug = service.criar(quadroId(), TipoCartao.BUG, "Falha", "", "Abrir o quadro");

        assertEquals(Prioridade.ALTA, bug.getExtras().prioridade());
        assertEquals(Prioridade.ALTA, service.item(bug.getId()).getExtras().prioridade());
        assertEquals(Prioridade.ALTA, service.listar(quadroId()).stream()
                .filter(item -> item.getId() == bug.getId()).findFirst().orElseThrow().getExtras().prioridade());

        service.adicionarExtra(bug.getId(), TipoExtra.PRIORIDADE, "BAIXA");
        assertEquals(Prioridade.BAIXA, service.item(bug.getId()).getExtras().prioridade());
        service.mover(bug.getId(), coluna("Fazendo"));
        assertEquals(coluna("Fazendo"), service.item(bug.getId()).getColunaId());
    }

    @Test
    void cartaoEExtrasSaoLidosDoBanco() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "Persistir", "Descrição", "Dados voltam");
        service.adicionarExtra(c.getId(), TipoExtra.PRAZO, "2026-12-01");
        service.adicionarExtra(c.getId(), TipoExtra.PRIORIDADE, "BAIXA");
        service.adicionarExtra(c.getId(), TipoExtra.ETIQUETA, "back");
        service.adicionarExtra(c.getId(), TipoExtra.PRIORIDADE, "MEDIA");
        service.mover(c.getId(), coluna("Feito"));
        recarregarDoBanco();

        ItemQuadro lido = service.item(c.getId());
        assertEquals("Persistir", lido.getTitulo());
        assertEquals("Dados voltam", lido.getDetalhe());
        assertEquals(coluna("Feito"), lido.getColunaId());
        // a ordem salva é respeitada: a prioridade aplicada por último vale
        assertEquals(new Extras(LocalDate.of(2026, 12, 1), Prioridade.MEDIA, List.of("back")), lido.getExtras());
    }

    @Test
    void bugLidoDoBancoMantemPrioridadeInicial() {
        ItemQuadro bug = service.criar(quadroId(), TipoCartao.BUG, "Falha", "", "Abrir o quadro");
        recarregarDoBanco();

        assertEquals(Prioridade.ALTA, service.item(bug.getId()).getExtras().prioridade());
    }

    @Test
    void editarTrocaOsTextosEMantemTipoColunaEExtras() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "Antigo", "Descrição antiga", "Critério antigo");
        service.adicionarExtra(c.getId(), TipoExtra.ETIQUETA, "front");
        service.mover(c.getId(), coluna("Fazendo"));

        service.editar(c.getId(), "  Novo título ", " ", " Critério novo ");
        recarregarDoBanco();

        ItemQuadro lido = service.item(c.getId());
        assertEquals("Novo título", lido.getTitulo());
        assertEquals("", lido.getDescricao());
        assertEquals("Critério novo", lido.getDetalhe());
        assertEquals(TipoCartao.TAREFA, lido.getTipo());
        assertEquals(coluna("Fazendo"), lido.getColunaId());
        assertEquals(List.of("front"), lido.getExtras().etiquetas());
    }

    @Test
    void removerPrazoEEtiquetaTiraSoOExtraPedido() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "Tela", "", "Quadro aparece");
        service.adicionarExtra(c.getId(), TipoExtra.PRAZO, "2026-12-01");
        service.adicionarExtra(c.getId(), TipoExtra.ETIQUETA, "front");
        service.adicionarExtra(c.getId(), TipoExtra.ETIQUETA, "urgente");

        service.removerExtra(c.getId(), TipoExtra.PRAZO, null);
        ItemQuadro item = service.removerExtra(c.getId(), TipoExtra.ETIQUETA, " front ");
        recarregarDoBanco();

        assertEquals(new Extras(null, null, List.of("urgente")), item.getExtras());
        assertEquals(item.getExtras(), service.item(c.getId()).getExtras());
    }

    @Test
    void removerPrioridadeDeBugVoltaParaAPrioridadeInicial() {
        ItemQuadro bug = service.criar(quadroId(), TipoCartao.BUG, "Falha", "", "Abrir o quadro");
        service.adicionarExtra(bug.getId(), TipoExtra.PRIORIDADE, "BAIXA");

        ItemQuadro item = service.removerExtra(bug.getId(), TipoExtra.PRIORIDADE, null);

        assertEquals(Prioridade.ALTA, item.getExtras().prioridade());
    }

    @Test
    void removerExtraQueNaoExisteFalha() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "Tela", "", "Quadro aparece");

        assertThrows(NoSuchElementException.class, () -> service.removerExtra(c.getId(), TipoExtra.PRAZO, null));
        assertThrows(NoSuchElementException.class, () -> service.removerExtra(c.getId(), TipoExtra.ETIQUETA, "front"));
        assertThrows(IllegalArgumentException.class, () -> service.removerExtra(c.getId(), TipoExtra.ETIQUETA, " "));
    }

    @Test
    void extraInvalidoNaoESalvo() {
        ItemQuadro c = service.criar(quadroId(), TipoCartao.TAREFA, "Tela", "", "Quadro aparece");

        assertThrows(IllegalArgumentException.class,
                () -> service.adicionarExtra(c.getId(), TipoExtra.PRAZO, "amanha"));
        recarregarDoBanco();

        assertEquals(Extras.NENHUM, service.item(c.getId()).getExtras());
    }

    @Test
    void listarSoDevolveOsCartoesDoQuadro() {
        long ia = quadroService.criar("Projeto IA").id();
        long estudos = quadroService.criar("Estudos").id();
        service.criar(ia, TipoCartao.TAREFA, "Treinar", "", "Modelo treinado");
        service.criar(estudos, TipoCartao.TAREFA, "Ler", "", "Capítulo lido");
        service.criar(estudos, TipoCartao.BUG, "Resumo errado", "", "Abrir o resumo");

        assertEquals(List.of("Treinar"), service.listar(ia).stream().map(ItemQuadro::getTitulo).toList());
        assertEquals(List.of("Ler", "Resumo errado"),
                service.listar(estudos).stream().map(ItemQuadro::getTitulo).toList());
    }

    @Test
    void quadroInexistenteFalhaAoCriarEAoListar() {
        assertThrows(NoSuchElementException.class,
                () -> service.criar(999, TipoCartao.TAREFA, "Ler", "", "Capítulo lido"));
        assertThrows(NoSuchElementException.class, () -> service.listar(999));
    }

    @Test
    void limiteDaColunaContaPorQuadro() {
        colunaService.editar(coluna("Fazendo"), "Fazendo", 1);
        long ia = quadroService.criar("Projeto IA").id();
        long estudos = quadroService.criar("Estudos").id();
        ItemQuadro a1 = service.criar(ia, TipoCartao.TAREFA, "a1", "", "ok");
        ItemQuadro a2 = service.criar(ia, TipoCartao.TAREFA, "a2", "", "ok");
        ItemQuadro e1 = service.criar(estudos, TipoCartao.TAREFA, "e1", "", "ok");

        service.mover(a1.getId(), coluna("Fazendo"));

        assertThrows(ColunaCheiaException.class, () -> service.mover(a2.getId(), coluna("Fazendo")));
        assertDoesNotThrow(() -> service.mover(e1.getId(), coluna("Fazendo")));
    }
}
