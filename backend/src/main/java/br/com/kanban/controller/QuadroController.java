package br.com.kanban.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.kanban.patterns.estrutural.QuadroFacade;
import br.com.kanban.patterns.estrutural.QuadroFacade.VisaoQuadro;

@RestController
@RequestMapping("/api/quadro")
public class QuadroController {

    private final QuadroFacade quadro;

    public QuadroController(QuadroFacade quadro) {
        this.quadro = quadro;
    }

    // GET /api/quadro?quadroId=1
    // {"cartoes":[...], "colunas":[...], "historico":[...], "notificacoes":[...]}: a tela inteira de um quadro numa chamada
    @GetMapping
    public VisaoQuadro visaoGeral(@RequestParam long quadroId) {
        return quadro.visaoGeral(quadroId);
    }
}