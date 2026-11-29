package br.com.kanban.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.kanban.domain.Coluna;

public interface ColunaRepository extends JpaRepository<Coluna, Long> {

    List<Coluna> findAllByOrderByPosicao();

    Optional<Coluna> findFirstByOrderByPosicao();

    Optional<Coluna> findByNomeIgnoreCase(String nome);
}
