package br.com.kanban.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.com.kanban.domain.Quadro;

public interface QuadroRepository extends JpaRepository<Quadro, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    Optional<Quadro> findFirstByOrderByIdAsc();

    Optional<Quadro> findByNomeIgnoreCase(String nome);
}