package br.com.kanban.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.repository.CartaoRepository;
import br.com.kanban.repository.QuadroRepository;

@DataJpaTest
@Import(QuadroService.class)
class QuadroServiceTest {

    @Autowired
    private QuadroService service;

    @Autowired
    private QuadroRepository quadros;

    @Autowired
    private CartaoRepository cartoes;

    private void cartaoNoQuadro(long quadroId, String titulo) {
        Cartao cartao = new Cartao(TipoCartao.TAREFA, titulo, "", "Concluído");
        cartao.setQuadro(service.buscar(quadroId));
        cartoes.save(cartao);
    }

    @Test
    void criarGuardaONomeSemEspacosEListaNaOrdemDeCriacao() {
        service.criar("  Projeto IA ");
        service.criar("Estudos");

        List<QuadroResumo> lista = service.listar();
        assertEquals(List.of("Projeto IA", "Estudos"), lista.stream().map(QuadroResumo::nome).toList());
        assertEquals(0, lista.get(0).cartoes());
    }

    @Test
    void nomeEmBrancoFalha() {
        assertThrows(IllegalArgumentException.class, () -> service.criar("   "));
        assertThrows(IllegalArgumentException.class, () -> service.criar(null));
        assertEquals(0, quadros.count());
    }

    @Test
    void nomeRepetidoIgnorandoMaiusculasFalha() {
        service.criar("Estudos");

        assertThrows(IllegalArgumentException.class, () -> service.criar(" estudos "));
        assertEquals(1, quadros.count());
    }

    @Test
    void listarMostraQuantosCartoesTemCadaQuadro() {
        QuadroResumo ia = service.criar("Projeto IA");
        QuadroResumo estudos = service.criar("Estudos");
        cartaoNoQuadro(ia.id(), "Treinar");
        cartaoNoQuadro(ia.id(), "Avaliar");
        cartaoNoQuadro(estudos.id(), "Ler");

        List<QuadroResumo> lista = service.listar();
        assertEquals(2, lista.get(0).cartoes());
        assertEquals(1, lista.get(1).cartoes());
    }

    @Test
    void removerApagaOQuadroESoOsCartoesDele() {
        QuadroResumo ia = service.criar("Projeto IA");
        QuadroResumo estudos = service.criar("Estudos");
        cartaoNoQuadro(ia.id(), "Treinar");
        cartaoNoQuadro(estudos.id(), "Ler");

        service.remover(ia.id());

        assertEquals(List.of("Estudos"), service.listar().stream().map(QuadroResumo::nome).toList());
        assertEquals(1, cartoes.count());
    }

    @Test
    void naoRemoveOUnicoQuadro() {
        QuadroResumo unico = service.criar("Estudos");

        assertThrows(IllegalArgumentException.class, () -> service.remover(unico.id()));
        assertEquals(1, quadros.count());
    }

    @Test
    void removerQuadroInexistenteFalha() {
        assertThrows(NoSuchElementException.class, () -> service.remover(999));
    }
}