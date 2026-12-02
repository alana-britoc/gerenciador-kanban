package br.com.kanban.patterns.estrutural;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.Coluna;
import br.com.kanban.domain.Prioridade;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.comportamental.HistoricoObserver;
import br.com.kanban.patterns.comportamental.NotificacaoObserver;
import br.com.kanban.service.CartaoService;
import br.com.kanban.service.ColunaCheiaException;
import br.com.kanban.service.ColunaService;
import br.com.kanban.service.ColunaService.ResumoColuna;

/** O Facade só repassa e junta resultados: os pedaços de verdade são simulados aqui. */
class QuadroFacadeTest {

    private final CartaoService cartoes = mock(CartaoService.class);
    private final ColunaService colunas = mock(ColunaService.class);
    private final HistoricoObserver historico = mock(HistoricoObserver.class);
    private final NotificacaoObserver notificacoes = mock(NotificacaoObserver.class);
    private final QuadroFacade quadro = new QuadroFacade(cartoes, colunas, historico, notificacoes);

    private final ItemQuadro cartao = new Cartao(TipoCartao.TAREFA, "Tela", "", "Quadro aparece");

    @Test
    void visaoGeralJuntaCartoesColunasHistoricoENotificacoes() {
        ResumoColuna fazendo = new ResumoColuna(2, "Fazendo", 1, false, 3, 1);
        var registro = new HistoricoObserver.Registro(1, "Tela", 1, "A fazer", 2, "Fazendo", LocalDateTime.now());
        var notificacao = new NotificacaoObserver.Notificacao(1, "Cartão \"Tela\" chegou em Feito", LocalDateTime.now());
        when(cartoes.listar(5)).thenReturn(List.of(cartao));
        when(colunas.listar(5)).thenReturn(List.of(fazendo));
        when(historico.registros()).thenReturn(List.of(registro));
        when(notificacoes.notificacoes()).thenReturn(List.of(notificacao));

        QuadroFacade.VisaoQuadro visao = quadro.visaoGeral(5);

        assertEquals(List.of(cartao), visao.cartoes());
        assertEquals(List.of(fazendo), visao.colunas());
        assertEquals(List.of(registro), visao.historico());
        assertEquals(List.of(notificacao), visao.notificacoes());
    }

    @Test
    void moverCartaoMoveEDevolveOCartaoDecorado() {
        ItemQuadro decorado = new ComPrioridade(cartao, Prioridade.ALTA);
        when(cartoes.item(7)).thenReturn(decorado);

        ItemQuadro devolvido = quadro.moverCartao(7, 2);

        // primeiro move, depois busca a versão com os extras: é essa a orquestração que saiu do controller
        InOrder ordem = inOrder(cartoes);
        ordem.verify(cartoes).mover(7, 2);
        ordem.verify(cartoes).item(7);
        assertSame(decorado, devolvido);
    }

    @Test
    void regraDeNegocioContinuaNoService() {
        // o limite é verificado no CartaoService; o Facade só deixa a exceção passar
        when(cartoes.mover(7, 2)).thenThrow(new ColunaCheiaException(new Coluna("Fazendo", 1, false, 3), 3));

        assertThrows(ColunaCheiaException.class, () -> quadro.moverCartao(7, 2));
        verify(cartoes, never()).item(anyLong());
    }

    @Test
    void operacoesDeCartaoVaoParaOCartaoService() {
        quadro.criarCartao(5, TipoCartao.BUG, "Falha", "", "Abrir o quadro");
        quadro.editarCartao(1, "Novo título", null, "detalhe");
        quadro.adicionarExtra(1, TipoExtra.ETIQUETA, "front");
        quadro.removerExtra(1, TipoExtra.ETIQUETA, "front");
        quadro.removerCartao(1);
        quadro.listarCartoes(5);

        verify(cartoes).criar(5, TipoCartao.BUG, "Falha", "", "Abrir o quadro");
        verify(cartoes).editar(1, "Novo título", null, "detalhe");
        verify(cartoes).adicionarExtra(1, TipoExtra.ETIQUETA, "front");
        verify(cartoes).removerExtra(1, TipoExtra.ETIQUETA, "front");
        verify(cartoes).remover(1);
        verify(cartoes).listar(5);
        verifyNoInteractions(colunas, historico, notificacoes);
    }

    @Test
    void operacoesDeColunaVaoParaOColunaService() {
        quadro.criarColuna("Revisão", 2);
        quadro.editarColuna(4, "Em revisão", null);
        quadro.reordenarColunas(List.of(3L, 1L, 2L));
        quadro.marcarConclusao(4);
        quadro.removerColuna(4);
        quadro.listarColunas();

        verify(colunas).criar("Revisão", 2);
        verify(colunas).editar(4, "Em revisão", null);
        verify(colunas).reordenar(List.of(3L, 1L, 2L));
        verify(colunas).marcarConclusao(4);
        verify(colunas).remover(4);
        verify(colunas).listar();
        verifyNoInteractions(cartoes, historico, notificacoes);
    }

    @Test
    void atividadeVemDosObservers() {
        quadro.historico();
        quadro.notificacoes();

        verify(historico).registros();
        verify(notificacoes).notificacoes();
        verifyNoInteractions(cartoes, colunas);
    }
}
