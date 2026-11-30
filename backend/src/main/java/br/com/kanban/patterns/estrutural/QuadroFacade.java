package br.com.kanban.patterns.estrutural;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.comportamental.HistoricoObserver;
import br.com.kanban.patterns.comportamental.NotificacaoObserver;
import br.com.kanban.service.CartaoService;
import br.com.kanban.service.ColunaService;
import br.com.kanban.service.ColunaService.ResumoColuna;

/**
 * Facade: uma porta de entrada única para o quadro. Os controllers falam só com ele, sem
 * precisar saber como os pedaços se encaixam (CartaoService com o Factory Method e o
 * Decorator, ColunaService com o limite, os observers com o histórico e as notificações).
 *
 * Ele só repassa e junta resultados: validação, limite e qualquer outra regra de negócio
 * continuam nos services.
 */
@Component
public class QuadroFacade {

    /** A tela inteira de um quadro numa resposta só. */
    public record VisaoQuadro(
            List<ItemQuadro> cartoes,
            List<ResumoColuna> colunas,
            List<HistoricoObserver.Registro> historico,
            List<NotificacaoObserver.Notificacao> notificacoes) {}

    private final CartaoService cartoes;
    private final ColunaService colunas;
    private final HistoricoObserver historico;
    private final NotificacaoObserver notificacoes;

    public QuadroFacade(CartaoService cartoes, ColunaService colunas,
                        HistoricoObserver historico, NotificacaoObserver notificacoes) {
        this.cartoes = cartoes;
        this.colunas = colunas;
        this.historico = historico;
        this.notificacoes = notificacoes;
    }

    // numa transação só, para os cartões e a contagem das colunas virem do mesmo momento;
    // cartões e contagem são do quadro pedido, histórico e notificações são de todos
    @Transactional(readOnly = true)
    public VisaoQuadro visaoGeral(long quadroId) {
        return new VisaoQuadro(cartoes.listar(quadroId), colunas.listar(quadroId), historico.registros(),
                notificacoes.notificacoes());
    }

    // ---- cartões

    public List<ItemQuadro> listarCartoes(long quadroId) {
        return cartoes.listar(quadroId);
    }

    public ItemQuadro criarCartao(long quadroId, TipoCartao tipo, String titulo, String descricao, String detalhe) {
        return cartoes.criar(quadroId, tipo, titulo, descricao, detalhe);
    }

    /** Move e devolve o cartão já decorado com os extras, que é o que a tela mostra. */
    public ItemQuadro moverCartao(long id, long colunaId) {
        cartoes.mover(id, colunaId);
        return cartoes.item(id);
    }

    public ItemQuadro editarCartao(long id, String titulo, String descricao, String detalhe) {
        return cartoes.editar(id, titulo, descricao, detalhe);
    }

    public ItemQuadro adicionarExtra(long id, TipoExtra tipo, String valor) {
        return cartoes.adicionarExtra(id, tipo, valor);
    }

    public ItemQuadro removerExtra(long id, TipoExtra tipo, String valor) {
        return cartoes.removerExtra(id, tipo, valor);
    }

    public void removerCartao(long id) {
        cartoes.remover(id);
    }

    // ---- colunas

    public List<ResumoColuna> listarColunas() {
        return colunas.listar();
    }

    public ResumoColuna criarColuna(String nome, Integer limite) {
        return colunas.criar(nome, limite);
    }

    public ResumoColuna editarColuna(long id, String nome, Integer limite) {
        return colunas.editar(id, nome, limite);
    }

    public List<ResumoColuna> reordenarColunas(List<Long> ids) {
        return colunas.reordenar(ids);
    }

    public ResumoColuna marcarConclusao(long id) {
        return colunas.marcarConclusao(id);
    }

    public void removerColuna(long id) {
        colunas.remover(id);
    }

    // ---- atividade

    public List<HistoricoObserver.Registro> historico() {
        return historico.registros();
    }

    public List<NotificacaoObserver.Notificacao> notificacoes() {
        return notificacoes.notificacoes();
    }
}