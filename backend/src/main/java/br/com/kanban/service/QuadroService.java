package br.com.kanban.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.kanban.domain.Quadro;
import br.com.kanban.repository.CartaoRepository;
import br.com.kanban.repository.QuadroRepository;

@Service
@Transactional
public class QuadroService {

    private final QuadroRepository quadros;
    private final CartaoRepository cartoes;

    public QuadroService(QuadroRepository quadros, CartaoRepository cartoes) {
        this.quadros = quadros;
        this.cartoes = cartoes;
    }

    @Transactional(readOnly = true)
    public List<QuadroResumo> listar() {
        return quadros.findAll(Sort.by("id")).stream().map(this::resumir).toList();
    }

    @Transactional(readOnly = true)
    public Quadro buscar(long id) {
        return quadros.findById(id)
                .orElseThrow(() -> new NoSuchElementException("quadro " + id + " não existe"));
    }

    /** O primeiro quadro; se ainda não existe nenhum, cria o "Meu quadro". */
    public Quadro padrao() {
        return quadros.findFirstByOrderByIdAsc()
                .orElseGet(() -> quadros.save(new Quadro(Quadro.NOME_PADRAO)));
    }

    public QuadroResumo criar(String nome) {
        String limpo = nome == null ? "" : nome.trim();
        if (limpo.isEmpty()) {
            throw new IllegalArgumentException("informe o nome do quadro");
        }
        quadros.findByNomeIgnoreCase(limpo).ifPresent(outro -> {
            throw new IllegalArgumentException("já existe um quadro chamado " + outro.getNome());
        });
        return resumir(quadros.save(new Quadro(limpo)));
    }

    // os cartões do quadro vão junto; sempre sobra pelo menos um quadro
    public void remover(long id) {
        Quadro quadro = buscar(id);
        if (quadros.count() == 1) {
            throw new IllegalArgumentException("não dá para remover o único quadro");
        }
        cartoes.deleteByQuadro(quadro);
        quadros.delete(quadro);
    }

    private QuadroResumo resumir(Quadro quadro) {
        return new QuadroResumo(quadro.getId(), quadro.getNome(), cartoes.countByQuadro(quadro));
    }
}
