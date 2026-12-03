package com.hemochain.requisicao.dados;

import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.*;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.requisicao.negocio.dominio.StatusRequisicao;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;

/** Modelo de persistencia da requisicao (tabela preexistente requisicao_hospitalar). Sem regras. */
@Entity
@Table(name = "requisicao_hospitalar")
public class RequisicaoJpa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Hospital e Requisicao sao do mesmo contexto: a associacao JPA e permitida aqui.
    @ManyToOne
    private HospitalJpa hospital;

    @Enumerated(EnumType.STRING)
    private TipoComponente tipoComponente;

    @Enumerated(EnumType.STRING)
    private TipoSanguineo tipoSanguineo;

    private int quantidade;

    @Enumerated(EnumType.STRING)
    private UrgenciaRequisicao urgencia;

    private LocalDate prazoLimite;

    private LocalDateTime dataCriacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    @org.hibernate.annotations.ColumnDefault("'SOLICITADA'")
    private StatusRequisicao status = StatusRequisicao.SOLICITADA;

    protected RequisicaoJpa() {
    }

    RequisicaoJpa(HospitalJpa hospital) {
        this.hospital = hospital;
    }

    void copiar(TipoComponente tipoComponente, TipoSanguineo tipoSanguineo, int quantidade,
            UrgenciaRequisicao urgencia, LocalDate prazoLimite, LocalDateTime dataCriacao, StatusRequisicao status) {
        this.tipoComponente = tipoComponente;
        this.tipoSanguineo = tipoSanguineo;
        this.quantidade = quantidade;
        this.urgencia = urgencia;
        this.prazoLimite = prazoLimite;
        this.dataCriacao = dataCriacao;
        this.status = status;
    }

    public Long getId() { return id; }
    public HospitalJpa getHospital() { return hospital; }
    public TipoComponente getTipoComponente() { return tipoComponente; }
    public TipoSanguineo getTipoSanguineo() { return tipoSanguineo; }
    public int getQuantidade() { return quantidade; }
    public UrgenciaRequisicao getUrgencia() { return urgencia; }
    public LocalDate getPrazoLimite() { return prazoLimite; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public StatusRequisicao getStatus() { return status; }
}
