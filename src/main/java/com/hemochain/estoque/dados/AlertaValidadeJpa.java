package com.hemochain.estoque.dados;

import java.time.LocalDateTime;
import jakarta.persistence.*;

/** Modelo de persistencia do alerta de validade (tabela preexistente alerta_validade). */
@Entity
@Table(name = "alerta_validade", uniqueConstraints = @UniqueConstraint(columnNames = {"bolsa_id", "limiarDias"}))
public class AlertaValidadeJpa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "bolsa_id", nullable = false)
    private BolsaJpa bolsa;
    @Column(nullable = false)
    private int limiarDias;
    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    protected AlertaValidadeJpa() {
    }

    AlertaValidadeJpa(BolsaJpa bolsa, int limiarDias, LocalDateTime dataCriacao) {
        this.bolsa = bolsa;
        this.limiarDias = limiarDias;
        this.dataCriacao = dataCriacao;
    }

    public Long getId() { return id; }
    public BolsaJpa getBolsa() { return bolsa; }
    public int getLimiarDias() { return limiarDias; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
}
