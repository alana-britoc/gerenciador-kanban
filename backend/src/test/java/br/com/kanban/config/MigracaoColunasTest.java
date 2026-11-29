package br.com.kanban.config;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Monta num H2 separado o esquema de antes das colunas personalizadas e roda a migração. */
class MigracaoColunasTest {

    private JdbcTemplate jdbc;

    @BeforeEach
    void montarBancoAntigo() {
        jdbc = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:migracao-colunas;DB_CLOSE_DELAY=-1", "sa", ""));
        // a tabela de colunas e o coluna_id já existem porque o Hibernate os cria ao subir (ddl-auto=update)
        jdbc.execute("""
                create table coluna (id bigint auto_increment primary key, nome varchar(60) not null,
                    posicao int not null, conclusao boolean not null, limite int)""");
        jdbc.execute("""
                create table cartao (id bigint auto_increment primary key, titulo varchar(255) not null,
                    coluna varchar(255) not null, coluna_id bigint)""");
        jdbc.update("insert into coluna (nome, posicao, conclusao) values ('A fazer', 0, false), "
                + "('Fazendo', 1, false), ('Feito', 2, true)");
        jdbc.update("insert into cartao (titulo, coluna) values ('a', 'A_FAZER'), ('b', 'FAZENDO'), "
                + "('c', 'FEITO'), ('d', 'FAZENDO')");
    }

    @AfterEach
    void apagarBanco() {
        jdbc.execute("drop all objects");
    }

    private String colunaDo(String titulo) {
        return jdbc.queryForObject("""
                select co.nome from cartao ca join coluna co on co.id = ca.coluna_id where ca.titulo = ?""",
                String.class, titulo);
    }

    @Test
    void ligaCadaCartaoAColunaCertaEApagaAColunaDeTexto() {
        int migrados = MigracaoColunas.migrarCartoesAntigos(jdbc);

        assertEquals(4, migrados);
        assertEquals("A fazer", colunaDo("a"));
        assertEquals("Fazendo", colunaDo("b"));
        assertEquals("Feito", colunaDo("c"));
        assertEquals("Fazendo", colunaDo("d"));
        List<Map<String, Object>> colunasDaTabela = jdbc.queryForList("""
                select column_name from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = 'CARTAO' and column_name = 'COLUNA'""");
        assertTrue(colunasDaTabela.isEmpty(), "a coluna de texto antiga devia ter sido apagada");
    }

    @Test
    void rodarDeNovoNaoFazNada() {
        MigracaoColunas.migrarCartoesAntigos(jdbc);

        assertEquals(0, MigracaoColunas.migrarCartoesAntigos(jdbc));
        assertEquals("Feito", colunaDo("c"));
    }

    @Test
    void valorInesperadoVaiParaAPrimeiraColuna() {
        jdbc.update("insert into cartao (titulo, coluna) values ('e', 'ARQUIVADO')");

        MigracaoColunas.migrarCartoesAntigos(jdbc);

        assertEquals("A fazer", colunaDo("e"));
    }
}
