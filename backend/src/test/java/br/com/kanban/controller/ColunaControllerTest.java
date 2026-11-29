package br.com.kanban.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.kanban.repository.ColunaRepository;

// cada teste desfaz o que gravou; o quadro começa com as colunas iniciais e os cartões de exemplo em "A fazer"
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ColunaControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ColunaRepository colunaRepositorio;

    private long coluna(String nome) {
        return colunaRepositorio.findByNomeIgnoreCase(nome).orElseThrow().getId();
    }

    private ResultActions enviar(String metodo, String url, String json) throws Exception {
        var requisicao = switch (metodo) {
            case "POST" -> post(url);
            case "PATCH" -> patch(url);
            default -> put(url);
        };
        return mvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void listaAsColunasEmOrdemComQuantidadeELimite() throws Exception {
        mvc.perform(get("/api/colunas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].nome").value("A fazer"))
                .andExpect(jsonPath("$[0].quantidade").value(Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$[2].nome").value("Feito"))
                .andExpect(jsonPath("$[2].conclusao").value(true))
                .andExpect(jsonPath("$[1].limite").value(Matchers.nullValue()));
    }

    @Test
    void criarRenomearEApagarUmaColuna() throws Exception {
        enviar("POST", "/api/colunas", "{\"nome\":\"Revisão\",\"limite\":2}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Revisão"))
                .andExpect(jsonPath("$.posicao").value(3))
                .andExpect(jsonPath("$.limite").value(2));
        long id = coluna("Revisão");

        enviar("PATCH", "/api/colunas/" + id, "{\"nome\":\"Em revisão\",\"limite\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Em revisão"))
                .andExpect(jsonPath("$.limite").value(Matchers.nullValue()));

        mvc.perform(delete("/api/colunas/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/colunas/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void reordenarEMarcarConclusao() throws Exception {
        long aFazer = coluna("A fazer");
        long fazendo = coluna("Fazendo");
        long feito = coluna("Feito");

        enviar("PUT", "/api/colunas/ordem", "{\"ids\":[" + feito + "," + aFazer + "," + fazendo + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Feito"))
                .andExpect(jsonPath("$[2].nome").value("Fazendo"));

        mvc.perform(put("/api/colunas/" + fazendo + "/conclusao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conclusao").value(true));
        mvc.perform(get("/api/colunas"))
                .andExpect(jsonPath("$[?(@.nome == 'Feito')].conclusao").value(Matchers.contains(false)));
    }

    @Test
    void regrasViolamDevolvem400ComMensagem() throws Exception {
        enviar("POST", "/api/colunas", "{\"nome\":\"feito\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(Matchers.containsString("já existe")));
        mvc.perform(delete("/api/colunas/" + coluna("A fazer")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(Matchers.containsString("cartões")));
        mvc.perform(delete("/api/colunas/" + coluna("Feito")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(Matchers.containsString("conclusão")));
        enviar("PUT", "/api/colunas/ordem", "{\"ids\":[" + coluna("Feito") + "]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void dadosInvalidosDevolvem400() throws Exception {
        enviar("POST", "/api/colunas", "{\"nome\":\"\"}").andExpect(status().isBadRequest());
        enviar("POST", "/api/colunas", "{\"nome\":\"Teste\",\"limite\":0}").andExpect(status().isBadRequest());
        enviar("POST", "/api/colunas", "{\"nome\":\"" + "x".repeat(61) + "\"}").andExpect(status().isBadRequest());
        enviar("PUT", "/api/colunas/ordem", "{\"ids\":[]}").andExpect(status().isBadRequest());
    }

    @Test
    void moverCartaoParaColunaInexistenteDevolve404() throws Exception {
        enviar("PATCH", "/api/cartoes/1/coluna", "{\"colunaId\":999}").andExpect(status().isNotFound());
        enviar("PATCH", "/api/cartoes/1/coluna", "{}").andExpect(status().isBadRequest());
    }
}
