package br.com.kanban.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.Coluna;
import br.com.kanban.domain.Quadro;

public interface CartaoRepository extends JpaRepository<Cartao, Long> {

    long countByColuna(Coluna coluna);

    long countByQuadro(Quadro quadro);

    void deleteByQuadro(Quadro quadro);

    /** Usado na migração: cartões de antes dos quadros passam para o quadro informado. */
    @Modifying
    @Query("update Cartao c set c.quadro = :quadro where c.quadro is null")
    int atribuirQuadroAosSemQuadro(@Param("quadro") Quadro quadro);
}