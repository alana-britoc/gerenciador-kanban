package br.com.kanban.controller;
import br.com.kanban.service.QuadroService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.kanban.repository.ColunaRepository;
import br.com.kanban.service.ColunaService;
import br.com.kanban.domain.TipoCartao;
import br.com.kanban.service.CartaoService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LimiteColunaControllerTest {

    @Autowired
    private QuadroService quadroService;

    private long quadroId() {
        return quadroService.padrao().getId();
    }

    @Autowired
    private ColunaService colunaService;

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
    private MockMvc mvc;

    @Autowired
    private CartaoService service;

    @AfterEach
    void tirarLimite() {
        colunaService.editar(coluna("Fazendo"), "Fazendo", null);
    }

    private long novoCartao(String titulo) {
        return service.criar(quadroId(), TipoCartao.TAREFA, titulo, "", "detalhe").getId();
    }

    private ResultActions moverParaFazendo(long id) throws Exception {
        return mvc.perform(patch("/api/cartoes/" + id + "/coluna")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"colunaId\":" + coluna("Fazendo") + "}"));
    }

    @Test
    void colunaCheiaDevolve409ComMensagemClara() throws Exception {
        limitar("Fazendo", 1);
        long a = novoCartao("a");
        long b = novoCartao("b");

        moverParaFazendo(a).andExpect(status().isOk());
        moverParaFazendo(b)
                .andExpect(status().isConflict())
                .andExpect(content().string(Matchers.containsString("Fazendo")));
    }

    @Test
    void colunasDevolveContadorELimite() throws Exception {
        limitar("Fazendo", 1);
        moverParaFazendo(novoCartao("a")).andExpect(status().isOk());

        mvc.perform(get("/api/colunas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].nome").value("Fazendo"))
                .andExpect(jsonPath("$[1].quantidade").value(1))
                .andExpect(jsonPath("$[1].limite").value(1));
    }
}