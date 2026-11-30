package br.com.kanban.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Quadro {

    public static final int TAMANHO_NOME = 60;
    public static final String NOME_PADRAO = "Meu quadro";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false, length = TAMANHO_NOME)
    private String nome;

    /** Exigido pelo JPA. */
    protected Quadro() {
    }

    public Quadro(String nome) {
        this.nome = nome;
    }

    public long getId() { return id; }
    public String getNome() { return nome; }
}