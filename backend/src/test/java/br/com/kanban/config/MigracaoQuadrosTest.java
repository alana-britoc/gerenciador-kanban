package br.com.kanban.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.Quadro;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.repository.CartaoRepository;
import br.com.kanban.repository.QuadroRepository;

@DataJpaTest
@Import(MigracaoQuadros.class)
class MigracaoQuadrosTest {

    @Autowired
    private MigracaoQuadros migracao;

    @Autowired
    private QuadroRepository quadros;

    @Autowired
    private CartaoRepository cartoes;

    @Autowired
    private TestEntityManager em;

    @Test
    void cartaoSemQuadroVaiParaOQuadroPadrao() {
        Cartao antigo = cartoes.save(new Cartao(TipoCartao.TAREFA, "Antigo", "", "Feito"));

        migracao.run(null);
        em.flush();
        em.clear();

        List<Quadro> todos = quadros.findAll();
        assertEquals(1, todos.size());
        assertEquals(Quadro.NOME_PADRAO, todos.get(0).getNome());
        assertEquals(todos.get(0).getId(), cartoes.findById(antigo.getId()).orElseThrow().quadro().getId());
    }

    @Test
    void rodarDeNovoNaoCriaOutroQuadro() {
        migracao.run(null);
        migracao.run(null);

        assertEquals(1, quadros.count());
    }

    @Test
    void naoMexeEmCartaoQueJaTemQuadro() {
        Quadro estudos = quadros.save(new Quadro("Estudos"));
        Cartao cartao = new Cartao(TipoCartao.BUG, "Falha", "", "Abrir o quadro");
        cartao.setQuadro(estudos);
        cartao = cartoes.save(cartao);

        migracao.run(null);
        em.flush();
        em.clear();

        assertEquals(estudos.getId(), cartoes.findById(cartao.getId()).orElseThrow().quadro().getId());
    }
}