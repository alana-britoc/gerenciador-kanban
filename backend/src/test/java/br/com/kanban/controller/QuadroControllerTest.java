package br.com.kanban.controller;
import br.com.kanban.service.QuadroService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import br.com.kanban.domain.TipoCartao;
import br.com.kanban.repository.ColunaRepository;
import br.com.kanban.service.CartaoService;

// sem @Transactional: o histórico e as notificações só recebem o movimento depois do commit
@SpringBootTest
@AutoConfigureMockMvc
class QuadroControllerTest {

    @Autowired
    private QuadroService quadroService;

    private long quadroId() {
        return quadroService.padrao().getId();
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CartaoService service;

    @Autowired
    private ColunaRepository colunaRepositorio;

    private long coluna(String nome) {
        return colunaRepositorio.findByNomeIgnoreCase(nome).orElseThrow().getId();
    }

    @Test
    void devolveATelaInteiraNumaChamadaSo() throws Exception {
        long id = service.criar(quadroId(), TipoCartao.TAREFA, "Visão geral", "", "Aparece no quadro").getId();
        mvc.perform(patch("/api/cartoes/" + id + "/coluna")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"colunaId\":" + coluna("Feito") + "}"))
                .andExpect(status().isOk());

        // o contexto é reaproveitado entre testes, então procura este cartão em vez de assumir posições
        mvc.perform(get("/api/quadro").param("quadroId", String.valueOf(quadroId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartoes[?(@.id == " + id + ")].colunaId").value(Matchers.contains((int) coluna("Feito"))))
                .andExpect(jsonPath("$.colunas[?(@.nome == 'Feito')].quantidade").value(Matchers.contains(Matchers.greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.colunas[?(@.nome == 'Fazendo')].limite").exists())
                .andExpect(jsonPath("$.historico[?(@.cartaoId == " + id + " && @.destinoNome == 'Feito')]").isNotEmpty())
                .andExpect(jsonPath("$.notificacoes[?(@.cartaoId == " + id + ")]").isNotEmpty());
    }

    // esta classe não tem rollback: o quadro de teste tem nome único e é apagado no fim
    @Test
    void visaoGeralSoTemOsCartoesDoQuadroPedido() throws Exception {
        long outro = quadroService.criar("Visao " + System.nanoTime()).id();
        try {
            long noPadrao = service.criar(quadroId(), TipoCartao.TAREFA, "No padrão", "", "Só no padrão").getId();
            long noOutro = service.criar(outro, TipoCartao.TAREFA, "No outro", "", "Só no outro").getId();

            mvc.perform(get("/api/quadro").param("quadroId", String.valueOf(outro)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cartoes[?(@.id == " + noOutro + ")]").isNotEmpty())
                    .andExpect(jsonPath("$.cartoes[?(@.id == " + noPadrao + ")]").isEmpty())
                    .andExpect(jsonPath("$.colunas[?(@.nome == 'A fazer')].quantidade").value(Matchers.contains(1)));
        } finally {
            quadroService.remover(outro);
        }
    }
}
