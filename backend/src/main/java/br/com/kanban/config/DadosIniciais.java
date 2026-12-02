package br.com.kanban.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import br.com.kanban.domain.TipoCartao;
import br.com.kanban.repository.CartaoRepository;
import br.com.kanban.service.CartaoService;
import br.com.kanban.service.QuadroService;

/**
 * Cria os cartões de exemplo, no quadro padrão, só quando o banco está vazio.
 * Roda depois da {@link MigracaoColunas}.
 */
@Component
@Order(2)
public class DadosIniciais implements ApplicationRunner {

    private final CartaoRepository repositorio;
    private final CartaoService service;
    private final QuadroService quadros;

    public DadosIniciais(CartaoRepository repositorio, CartaoService service, QuadroService quadros) {
        this.repositorio = repositorio;
        this.service = service;
        this.quadros = quadros;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repositorio.count() > 0) {
            return;
        }
        long quadroId = quadros.padrao().getId();
        service.criar(quadroId, TipoCartao.TAREFA, "Configurar o projeto", "Back em Spring Boot e front em React",
                "API e quadro funcionando");
        service.criar(quadroId, TipoCartao.BUG, "Cartão não muda de coluna", "Exemplo de bug",
                "Mover o cartão para Fazendo e verificar a coluna");
    }
}