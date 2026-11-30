package br.com.kanban.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.kanban.service.QuadroService;

// o quadro padrão já existe quando a aplicação sobe (MigracaoQuadros); cada teste desfaz o que gravou
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QuadrosControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private QuadroService service;

    private void criar(String json) throws Exception {
        mvc.perform(post("/api/quadros").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void criarDevolve201ComOQuadroVazio() throws Exception {
        mvc.perform(post("/api/quadros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Projeto IA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Projeto IA"))
                .andExpect(jsonPath("$.cartoes").value(0));
    }

    @Test
    void listarTraOQuadroPadraoEOsCriados() throws Exception {
        service.criar("Estudos");

        mvc.perform(get("/api/quadros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nome == 'Meu quadro')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.nome == 'Estudos')]").isNotEmpty());
    }

    @Test
    void nomeEmBrancoDevolve400() throws Exception {
        mvc.perform(post("/api/quadros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nomeLongoDemaisDevolve400() throws Exception {
        mvc.perform(post("/api/quadros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + "a".repeat(61) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nomeRepetidoDevolve400() throws Exception {
        service.criar("Estudos");

        mvc.perform(post("/api/quadros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"estudos\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void removerDevolve204ETiraOQuadroDaLista() throws Exception {
        long id = service.criar("Estudos").id();

        mvc.perform(delete("/api/quadros/" + id)).andExpect(status().isNoContent());

        mvc.perform(get("/api/quadros"))
                .andExpect(jsonPath("$[?(@.nome == 'Estudos')]").isEmpty());
    }

    @Test
    void removerQuadroInexistenteDevolve404() throws Exception {
        mvc.perform(delete("/api/quadros/999999")).andExpect(status().isNotFound());
    }
}