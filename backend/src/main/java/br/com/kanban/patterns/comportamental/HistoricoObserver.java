package br.com.kanban.patterns.comportamental;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Component;

@Component
public class HistoricoObserver implements ObservadorCartao {

    // guarda também os nomes, para o histórico continuar legível se a coluna
    // for renomeada ou removida depois
    public record Registro(long cartaoId, String titulo, long origemId, String origemNome,
                           long destinoId, String destinoNome, LocalDateTime horario) {}

    private final List<Registro> registros = new CopyOnWriteArrayList<>();

    @Override
    public void aoMoverCartao(MovimentoCartaoEvento evento) {
        registros.add(new Registro(
                evento.cartao().getId(),
                evento.cartao().getTitulo(),
                evento.colunaOrigem().id(),
                evento.colunaOrigem().nome(),
                evento.colunaDestino().id(),
                evento.colunaDestino().nome(),
                evento.horario()));
    }

    public List<Registro> registros() {
        return List.copyOf(registros);
    }
}