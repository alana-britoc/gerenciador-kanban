package br.com.kanban.patterns.comportamental;

import br.com.kanban.domain.Coluna;

/**
 * Foto da coluna no momento do movimento. O evento não leva a entidade porque os
 * observadores rodam depois do commit, e a coluna pode ser renomeada ou removida depois.
 */
public record ColunaDoEvento(long id, String nome, boolean conclusao) {

    public static ColunaDoEvento de(Coluna coluna) {
        return new ColunaDoEvento(coluna.getId(), coluna.getNome(), coluna.isConclusao());
    }
}
