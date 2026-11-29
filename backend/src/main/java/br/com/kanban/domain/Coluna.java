package br.com.kanban.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Uma coluna do quadro. A ordem vem da posição; só uma coluna é a de conclusão. */
@Entity
public class Coluna {

    public static final int TAMANHO_NOME = 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false, length = TAMANHO_NOME)
    private String nome;

    @Column(nullable = false)
    private int posicao;

    // é nela que o Observer considera um cartão concluído
    @Column(nullable = false)
    private boolean conclusao;

    // null quando a coluna não tem limite de cartões
    private Integer limite;

    /** Exigido pelo JPA. */
    protected Coluna() {
    }

    public Coluna(String nome, int posicao, boolean conclusao, Integer limite) {
        this.nome = nome;
        this.posicao = posicao;
        this.conclusao = conclusao;
        this.limite = limite;
    }

    public long getId() { return id; }
    public String getNome() { return nome; }
    public int getPosicao() { return posicao; }
    public boolean isConclusao() { return conclusao; }
    public Integer getLimite() { return limite; }

    public void setNome(String nome) { this.nome = nome; }
    public void setPosicao(int posicao) { this.posicao = posicao; }
    public void setConclusao(boolean conclusao) { this.conclusao = conclusao; }
    public void setLimite(Integer limite) { this.limite = limite; }
}
