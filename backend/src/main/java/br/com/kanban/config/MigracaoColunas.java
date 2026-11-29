package br.com.kanban.config;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import br.com.kanban.service.ColunaService;

/**
 * Garante as colunas iniciais e migra os bancos de antes das colunas personalizadas,
 * em que cada cartão guardava a coluna como texto (A_FAZER, FAZENDO, FEITO).
 * Roda antes dos {@link DadosIniciais}.
 */
@Component
@Order(1)
public class MigracaoColunas implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MigracaoColunas.class);

    /** Coluna antiga (texto) → nome da coluna inicial correspondente. */
    static final Map<String, String> COLUNAS_ANTIGAS = Map.of(
            "A_FAZER", "A fazer",
            "FAZENDO", "Fazendo",
            "FEITO", "Feito");

    private final ColunaService colunas;
    private final JdbcTemplate jdbc;

    public MigracaoColunas(ColunaService colunas, JdbcTemplate jdbc) {
        this.colunas = colunas;
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        colunas.criarColunasIniciais();
        int migrados = migrarCartoesAntigos(jdbc);
        if (migrados > 0) {
            log.info("{} cartões migrados para as colunas personalizadas", migrados);
        }
    }

    /**
     * Liga cada cartão antigo à coluna de mesmo significado e apaga a coluna de texto.
     * Apagar é obrigatório: ela é NOT NULL, e sem isso nenhum cartão novo seria salvo.
     * Num banco novo, não faz nada.
     */
    static int migrarCartoesAntigos(JdbcTemplate jdbc) {
        Integer existe = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = 'CARTAO' and column_name = 'COLUNA'
                """, Integer.class);
        if (existe == null || existe == 0) {
            return 0;
        }
        int migrados = 0;
        for (Map.Entry<String, String> antiga : COLUNAS_ANTIGAS.entrySet()) {
            migrados += jdbc.update("""
                    update cartao set coluna_id = (select id from coluna where nome = ?)
                    where coluna = ? and coluna_id is null
                    """, antiga.getValue(), antiga.getKey());
        }
        // por segurança, algum valor inesperado vai para a primeira coluna
        migrados += jdbc.update("""
                update cartao set coluna_id = (select id from coluna order by posicao limit 1)
                where coluna_id is null
                """);
        jdbc.execute("alter table cartao drop column coluna");
        return migrados;
    }
}
