package br.com.kanban.patterns.comportamental;

import java.time.LocalDateTime;

import br.com.kanban.domain.Cartao;

public record MovimentoCartaoEvento(
        Cartao cartao,
        ColunaDoEvento colunaOrigem,
        ColunaDoEvento colunaDestino,
        LocalDateTime horario) {
}
