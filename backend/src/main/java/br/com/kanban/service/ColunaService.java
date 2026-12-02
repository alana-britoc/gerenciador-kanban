package br.com.kanban.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.kanban.domain.Coluna;
import br.com.kanban.repository.CartaoRepository;
import br.com.kanban.repository.ColunaRepository;
import br.com.kanban.websocket.QuadroWebSocketHandler;

/** Regras das colunas do quadro: criar, renomear, reordenar, marcar a de conclusão e remover. */
@Service
@Transactional
public class ColunaService {

    /** Situação de uma coluna; limite é null quando a coluna não tem limite. */
    public record ResumoColuna(long id, String nome, int posicao, boolean conclusao, Integer limite, long quantidade) {}

    public static final String COLUNAS_ALTERADAS = "{\"evento\":\"COLUNAS_ALTERADAS\"}";

    private final ColunaRepository colunas;
    private final CartaoRepository cartoes;
    private final ObjectProvider<QuadroWebSocketHandler> websocket;
    private final Integer limiteInicialFazendo;

    public ColunaService(ColunaRepository colunas, CartaoRepository cartoes,
                         ObjectProvider<QuadroWebSocketHandler> websocket,
                         @Value("${kanban.limite.fazendo:#{null}}") Integer limiteInicialFazendo) {
        this.colunas = colunas;
        this.cartoes = cartoes;
        this.websocket = websocket;
        this.limiteInicialFazendo = limiteInicialFazendo;
    }

    /** As colunas são compartilhadas entre os quadros; a quantidade soma os cartões de todos. */
    @Transactional(readOnly = true)
    public List<ResumoColuna> listar() {
        return colunas.findAllByOrderByPosicao().stream().map(this::resumo).toList();
    }

    /** Igual a {@link #listar()}, mas a quantidade conta só os cartões do quadro informado. */
    @Transactional(readOnly = true)
    public List<ResumoColuna> listar(long quadroId) {
        return colunas.findAllByOrderByPosicao().stream()
                .map(c -> resumoComQuantidade(c, cartoes.countByColunaAndQuadroId(c, quadroId)))
                .toList();
    }

    /** As três colunas de antes das colunas personalizadas; só cria se o quadro não tiver nenhuma. */
    public void criarColunasIniciais() {
        if (colunas.count() > 0) {
            return;
        }
        colunas.save(new Coluna("A fazer", 0, false, null));
        colunas.save(new Coluna("Fazendo", 1, false, limiteInicialFazendo));
        colunas.save(new Coluna("Feito", 2, true, null));
    }

    public ResumoColuna criar(String nome, Integer limite) {
        String nomeValido = validarNome(nome, null);
        int posicao = colunas.findAllByOrderByPosicao().size();
        Coluna nova = colunas.save(new Coluna(nomeValido, posicao, false, validarLimite(limite)));
        avisarAposCommit();
        return resumo(nova);
    }

    /** Renomeia e muda o limite; limite null tira o limite. */
    public ResumoColuna editar(long id, String nome, Integer limite) {
        Coluna coluna = buscar(id);
        coluna.setNome(validarNome(nome, id));
        coluna.setLimite(validarLimite(limite));
        avisarAposCommit();
        return resumo(colunas.save(coluna));
    }

    /** Recebe os ids de todas as colunas, na ordem nova. */
    public List<ResumoColuna> reordenar(List<Long> ids) {
        List<Coluna> atuais = colunas.findAllByOrderByPosicao();
        Map<Long, Coluna> porId = atuais.stream().collect(Collectors.toMap(Coluna::getId, Function.identity()));
        if (ids == null || ids.size() != atuais.size() || !porId.keySet().equals(new HashSet<>(ids))) {
            throw new IllegalArgumentException("informe todas as colunas do quadro, cada uma uma vez");
        }
        for (int i = 0; i < ids.size(); i++) {
            porId.get(ids.get(i)).setPosicao(i);
        }
        avisarAposCommit();
        return listar();
    }

    /** A coluna passa a ser a de conclusão, e a anterior deixa de ser. */
    public ResumoColuna marcarConclusao(long id) {
        Coluna escolhida = buscar(id);
        for (Coluna coluna : colunas.findAll()) {
            coluna.setConclusao(coluna.getId() == escolhida.getId());
        }
        avisarAposCommit();
        return resumo(escolhida);
    }

    public void remover(long id) {
        Coluna coluna = buscar(id);
        if (colunas.count() == 1) {
            throw new IllegalArgumentException("o quadro precisa ter pelo menos uma coluna");
        }
        if (coluna.isConclusao()) {
            throw new IllegalArgumentException("\"" + coluna.getNome()
                    + "\" é a coluna de conclusão; marque outra coluna como de conclusão antes de remover");
        }
        long quantidade = cartoes.countByColuna(coluna);
        if (quantidade > 0) {
            throw new IllegalArgumentException("a coluna \"" + coluna.getNome() + "\" tem " + quantidade
                    + (quantidade == 1 ? " cartão" : " cartões") + "; mova ou remova antes de apagar a coluna");
        }
        colunas.delete(coluna);
        // fecha o buraco na numeração das posições
        List<Coluna> restantes = colunas.findAllByOrderByPosicao();
        for (int i = 0; i < restantes.size(); i++) {
            restantes.get(i).setPosicao(i);
        }
        avisarAposCommit();
    }

    @Transactional(readOnly = true)
    public Coluna buscar(long id) {
        return colunas.findById(id)
                .orElseThrow(() -> new NoSuchElementException("coluna " + id + " não existe"));
    }

    /** Onde os cartões novos entram. */
    @Transactional(readOnly = true)
    public Coluna primeira() {
        return colunas.findFirstByOrderByPosicao()
                .orElseThrow(() -> new IllegalStateException("o quadro não tem colunas"));
    }

    private ResumoColuna resumo(Coluna c) {
        return resumoComQuantidade(c, cartoes.countByColuna(c));
    }

    private ResumoColuna resumoComQuantidade(Coluna c, long quantidade) {
        return new ResumoColuna(c.getId(), c.getNome(), c.getPosicao(), c.isConclusao(), c.getLimite(), quantidade);
    }

    private String validarNome(String nome, Long idAtual) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("o nome da coluna é obrigatório");
        }
        String limpo = nome.trim();
        if (limpo.length() > Coluna.TAMANHO_NOME) {
            throw new IllegalArgumentException("o nome da coluna pode ter até " + Coluna.TAMANHO_NOME + " caracteres");
        }
        colunas.findByNomeIgnoreCase(limpo)
                .filter(outra -> idAtual == null || outra.getId() != idAtual)
                .ifPresent(outra -> {
                    throw new IllegalArgumentException("já existe uma coluna chamada \"" + outra.getNome() + "\"");
                });
        return limpo;
    }

    private static Integer validarLimite(Integer limite) {
        if (limite != null && limite < 1) {
            throw new IllegalArgumentException("o limite precisa ser de pelo menos 1 cartão");
        }
        return limite;
    }

    // As outras abas recarregam o quadro quando as colunas mudam; só depois do commit,
    // para um rollback não avisar uma mudança que não aconteceu.
    private void avisarAposCommit() {
        Runnable enviar = () -> websocket.ifAvailable(h -> h.enviarATodos(COLUNAS_ALTERADAS));
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            enviar.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                enviar.run();
            }
        });
    }
}