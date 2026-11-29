package br.com.kanban.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.kanban.patterns.comportamental.HistoricoObserver;
import br.com.kanban.patterns.comportamental.NotificacaoObserver;
import br.com.kanban.patterns.estrutural.QuadroFacade;

@RestController
@RequestMapping("/api")
public class AtividadeController {

    private final QuadroFacade quadro;

    public AtividadeController(QuadroFacade quadro) {
        this.quadro = quadro;
    }

    @GetMapping("/historico")
    public List<HistoricoObserver.Registro> historico() {
        return quadro.historico();
    }

    @GetMapping("/notificacoes")
    public List<NotificacaoObserver.Notificacao> notificacoes() {
        return quadro.notificacoes();
    }
}