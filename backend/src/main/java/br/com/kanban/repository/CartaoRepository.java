package br.com.kanban.repository;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.kanban.domain.Cartao;
import br.com.kanban.domain.Coluna;
import br.com.kanban.domain.Quadro;

public interface CartaoRepository extends JpaRepository<Cartao, Long> {

    long countByColuna(Coluna coluna);

    /** Quantos cartões do quadro estão na coluna: o limite da coluna vale por quadro. */
    long countByColunaAndQuadro(Coluna coluna, Quadro quadro);

    long countByColunaAndQuadroId(Coluna coluna, long quadroId);

    long countByQuadro(Quadro quadro);

    List<Cartao> findByQuadroId(long quadroId, Sort sort);

    void deleteByQuadro(Quadro quadro);

    /** Usado na migração: cartões de antes dos quadros passam para o quadro informado. */
    @Modifying
    @Query("update Cartao c set c.quadro = :quadro where c.quadro is null")
    int atribuirQuadroAosSemQuadro(@Param("quadro") Quadro quadro);
}