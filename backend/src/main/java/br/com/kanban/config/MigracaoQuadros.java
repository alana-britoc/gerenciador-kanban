package br.com.kanban.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.kanban.domain.Quadro;
import br.com.kanban.repository.CartaoRepository;
import br.com.kanban.repository.QuadroRepository;

/**
 * Na primeira execução com quadros, cria o quadro padrão e move para ele os
 * cartões que já estavam no banco. Nas seguintes, não muda nada.
 */
@Component
public class MigracaoQuadros implements ApplicationRunner {

    private final QuadroRepository quadros;
    private final CartaoRepository cartoes;

    public MigracaoQuadros(QuadroRepository quadros, CartaoRepository cartoes) {
        this.quadros = quadros;
        this.cartoes = cartoes;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Quadro padrao = quadros.findFirstByOrderByIdAsc()
                .orElseGet(() -> quadros.save(new Quadro(Quadro.NOME_PADRAO)));
        cartoes.atribuirQuadroAosSemQuadro(padrao);
    }
}