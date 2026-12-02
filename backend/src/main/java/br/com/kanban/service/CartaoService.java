package br.com.kanban.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.Coluna;
import br.com.kanban.domain.ExtraAplicado;
import br.com.kanban.domain.Quadro;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.patterns.comportamental.ColunaDoEvento;
import br.com.kanban.patterns.comportamental.MovimentoCartaoEvento;
import br.com.kanban.patterns.comportamental.ObservadorCartao;
import br.com.kanban.patterns.criacional.BugFactory;
import br.com.kanban.patterns.criacional.CartaoFactory;
import br.com.kanban.patterns.criacional.MelhoriaFactory;
import br.com.kanban.patterns.criacional.TarefaFactory;
import br.com.kanban.patterns.estrutural.ItemQuadro;
import br.com.kanban.patterns.estrutural.TipoExtra;
import br.com.kanban.repository.CartaoRepository;

@Service
@Transactional
public class CartaoService {

    private static final Logger log = LoggerFactory.getLogger(CartaoService.class);

    private final CartaoRepository repositorio;
    private final ColunaService colunas;
    private final QuadroService quadros;
    private final CartaoFactory tarefaFactory = new TarefaFactory();
    private final CartaoFactory bugFactory = new BugFactory();
    private final CartaoFactory melhoriaFactory = new MelhoriaFactory();
    private final List<ObservadorCartao> observadores = new CopyOnWriteArrayList<>();

    public CartaoService(CartaoRepository repositorio, ColunaService colunas, QuadroService quadros) {
        this.repositorio = repositorio;
        this.colunas = colunas;
        this.quadros = quadros;
    }

    /** Os cartões de um quadro; quadro que não existe dá NoSuchElementException (404). */
    @Transactional(readOnly = true)
    public List<ItemQuadro> listar(long quadroId) {
        quadros.buscar(quadroId);
        return repositorio.findByQuadroId(quadroId, Sort.by("id")).stream()
                .map(this::decorar)
                .toList();
    }

    @Transactional(readOnly = true)
    public ItemQuadro item(long id) {
        return decorar(buscar(id));
    }

    public ItemQuadro adicionarExtra(long id, TipoExtra tipo, String valor) {
        Cartao cartao = buscar(id);
        // aplica antes de registrar, para um valor inválido não ser salvo
        ItemQuadro decorado = tipo.aplicar(decorar(cartao), valor);
        cartao.registrarExtra(tipo, valor.trim());
        repositorio.save(cartao);
        return decorado;
    }

    // Factory Method; o cartão novo entra na primeira coluna, no quadro escolhido
    public ItemQuadro criar(long quadroId, TipoCartao tipo, String titulo, String descricao, String detalhe) {
        Quadro quadro = quadros.buscar(quadroId);
        Cartao cartao = fabrica(tipo).criar(titulo, descricao, detalhe);
        cartao.setColuna(colunas.primeira());
        cartao.setQuadro(quadro);
        return decorar(repositorio.save(cartao));
    }

    // Observer: o serviço só conhece a interface, não os observadores concretos
    public void adicionarObservador(ObservadorCartao observador) {
        observadores.add(observador);
    }

    public void removerObservador(ObservadorCartao observador) {
        observadores.remove(observador);
    }

    public Cartao mover(long id, long colunaId) {
        Cartao cartao = buscar(id);
        Coluna destino = colunas.buscar(colunaId);
        Coluna origem = cartao.coluna();
        boolean mudou = origem.getId() != destino.getId();
        if (mudou) {
            verificarLimite(destino, cartao.quadro());
        }
        cartao.setColuna(destino);
        Cartao salvo = repositorio.save(cartao);
        if (mudou) {
            // a foto das colunas é tirada agora, dentro da transação
            notificarAposCommit(new MovimentoCartaoEvento(salvo, ColunaDoEvento.de(origem),
                    ColunaDoEvento.de(destino), LocalDateTime.now()));
        }
        return salvo;
    }

    public void remover(long id) {
        repositorio.delete(buscar(id));
    }

    // o limite vale por quadro: cada quadro pode ter, por exemplo, 3 cartões em Fazendo
    private void verificarLimite(Coluna destino, Quadro quadro) {
        Integer limite = destino.getLimite();
        if (limite != null && repositorio.countByColunaAndQuadro(destino, quadro) >= limite) {
            throw new ColunaCheiaException(destino, limite);
        }
    }

    // Só avisa os observadores se a transação for confirmada; um rollback não gera evento
    private void notificarAposCommit(MovimentoCartaoEvento evento) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notificar(evento);
                }
            });
        } else {
            notificar(evento);
        }
    }

    // A falha de um observador não impede os demais de receberem o evento
    private void notificar(MovimentoCartaoEvento evento) {
        for (ObservadorCartao observador : observadores) {
            try {
                observador.aoMoverCartao(evento);
            } catch (RuntimeException e) {
                log.warn("Observador {} falhou: {}", observador.getClass().getSimpleName(), e.getMessage());
            }
        }
    }

    public ItemQuadro editar(long id, String titulo, String descricao, String detalhe) {
        Cartao cartao = buscar(id);
        cartao.editarTextos(titulo.trim(), descricao == null ? null : descricao.trim(), detalhe.trim());
        return decorar(repositorio.save(cartao));
    }

    public ItemQuadro removerExtra(long id, TipoExtra tipo, String valor) {
        boolean etiqueta = tipo == TipoExtra.ETIQUETA;
        if (etiqueta && (valor == null || valor.isBlank())) {
            throw new IllegalArgumentException("informe qual etiqueta remover");
        }
        Cartao cartao = buscar(id);
        if (!cartao.removerExtras(tipo, etiqueta ? valor.trim() : null)) {
            throw new NoSuchElementException("o cartão não tem esse extra");
        }
        return decorar(repositorio.save(cartao));
    }

    private CartaoFactory fabrica(TipoCartao tipo) {
        return switch (tipo) {
            case TAREFA -> tarefaFactory;
            case BUG -> bugFactory;
            case MELHORIA -> melhoriaFactory;
        };
    }

    // Decorator: remonta a pilha a partir da decoração inicial da fábrica
    // e dos extras salvos, na ordem em que foram aplicados
    private ItemQuadro decorar(Cartao cartao) {
        ItemQuadro item = fabrica(cartao.getTipo()).decorarInicialmente(cartao);
        for (ExtraAplicado extra : cartao.extrasAplicados()) {
            item = extra.tipo().aplicar(item, extra.valor());
        }
        return item;
    }

    private Cartao buscar(long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new NoSuchElementException("cartão " + id + " não existe"));
    }
}