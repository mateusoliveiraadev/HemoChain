package com.hemochain.estoque.dados;

import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.*;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/**
 * Modelo de persistencia da bolsa (tabela preexistente bolsa_hemocomponente).
 * Nao contem regras: o agregado e estoque.negocio.dominio.Bolsa, convertido por MapeadorDeBolsa.
 */
@Entity
@Table(name = "bolsa_hemocomponente")
public class BolsaJpa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoComponente tipoComponente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoSanguineo tipoSanguineo;

    @Column(nullable = false)
    private Integer volumeMl;

    @Column(nullable = false)
    private LocalDate dataColeta;

    @Column(nullable = false)
    private LocalDate validade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusBolsa status;

    private LocalDateTime dataDescarte;
    private String motivoDescarte;
    private String responsavelDescarte;

    protected BolsaJpa() {
    }

    BolsaJpa(Long id) {
        this.id = id;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    void setCodigo(String codigo) { this.codigo = codigo; }
    public TipoComponente getTipoComponente() { return tipoComponente; }
    void setTipoComponente(TipoComponente tipoComponente) { this.tipoComponente = tipoComponente; }
    public TipoSanguineo getTipoSanguineo() { return tipoSanguineo; }
    void setTipoSanguineo(TipoSanguineo tipoSanguineo) { this.tipoSanguineo = tipoSanguineo; }
    public Integer getVolumeMl() { return volumeMl; }
    void setVolumeMl(Integer volumeMl) { this.volumeMl = volumeMl; }
    public LocalDate getDataColeta() { return dataColeta; }
    void setDataColeta(LocalDate dataColeta) { this.dataColeta = dataColeta; }
    public LocalDate getValidade() { return validade; }
    void setValidade(LocalDate validade) { this.validade = validade; }
    public StatusBolsa getStatus() { return status; }
    void setStatus(StatusBolsa status) { this.status = status; }
    public LocalDateTime getDataDescarte() { return dataDescarte; }
    void setDataDescarte(LocalDateTime dataDescarte) { this.dataDescarte = dataDescarte; }
    public String getMotivoDescarte() { return motivoDescarte; }
    void setMotivoDescarte(String motivoDescarte) { this.motivoDescarte = motivoDescarte; }
    public String getResponsavelDescarte() { return responsavelDescarte; }
    void setResponsavelDescarte(String responsavelDescarte) { this.responsavelDescarte = responsavelDescarte; }
}
