package com.hemochain.rastreabilidade.dados;

import java.time.Instant;
import jakarta.persistence.*;
import com.hemochain.rastreabilidade.negocio.dominio.TipoEventoBolsa;

/**
 * Modelo de persistencia append-only (tabela preexistente evento_bolsa). A bolsa e referenciada
 * so pela coluna bolsa_id: a rastreabilidade nao mapeia tabelas do estoque.
 */
@Entity
@Table(name = "evento_bolsa", indexes = @Index(name = "idx_evento_bolsa_ordem", columnList = "bolsa_id,momento,id"))
public class EventoBolsaJpa {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "bolsa_id", nullable = false, updatable = false)
    private Long bolsaId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false)
    private TipoEventoBolsa tipo;
    @Column(nullable = false, updatable = false)
    private Instant momento;
    @Column(nullable = false, updatable = false, length = 160)
    private String origem;
    @Column(nullable = false, updatable = false, length = 4000)
    private String detalhes;

    protected EventoBolsaJpa() { }

    EventoBolsaJpa(Long bolsaId, TipoEventoBolsa tipo, Instant momento, String origem, String detalhes) {
        this.bolsaId = bolsaId;
        this.tipo = tipo;
        this.momento = momento;
        this.origem = origem;
        this.detalhes = detalhes;
    }

    @PreUpdate @PreRemove
    private void impedirAlteracao() {
        throw new IllegalStateException("Eventos historicos nao podem ser alterados ou excluidos.");
    }

    Long getId() { return id; }
    Long getBolsaId() { return bolsaId; }
    TipoEventoBolsa getTipo() { return tipo; }
    Instant getMomento() { return momento; }
    String getOrigem() { return origem; }
    String getDetalhes() { return detalhes; }
}
