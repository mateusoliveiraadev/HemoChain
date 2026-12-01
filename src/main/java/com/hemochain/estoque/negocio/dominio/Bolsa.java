package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Raiz do agregado Bolsa. Esqueleto: as invariantes ainda nao foram implementadas. */
public final class Bolsa {
    private final Long id;
    private CodigoBolsa codigo;
    private TipoComponente tipoComponente;
    private TipoSanguineo tipoSanguineo;
    private VolumeMl volume;
    private Validade validade;
    private StatusBolsa status;
    private Descarte descarte;

    private Bolsa(Long id, CodigoBolsa codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            VolumeMl volume, Validade validade, StatusBolsa status, Descarte descarte) {
        this.id = id;
        this.codigo = codigo;
        this.tipoComponente = tipoComponente;
        this.tipoSanguineo = tipoSanguineo;
        this.volume = volume;
        this.validade = validade;
        this.status = status;
        this.descarte = descarte;
    }

    public static Bolsa cadastrar(CodigoBolsa codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            VolumeMl volume, LocalDate dataColeta, LocalDate hoje, PrazosDeValidade prazos) {
        return new Bolsa(null, codigo, tipoComponente, tipoSanguineo, volume,
                prazos.validadePara(tipoComponente, dataColeta), StatusBolsa.DISPONIVEL, null);
    }

    public static Bolsa reconstituir(Long id, CodigoBolsa codigo, TipoComponente tipoComponente,
            TipoSanguineo tipoSanguineo, VolumeMl volume, Validade validade, StatusBolsa status, Descarte descarte) {
        return new Bolsa(id, codigo, tipoComponente, tipoSanguineo, volume, validade, status, descarte);
    }

    public void corrigirCadastro(CodigoBolsa codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            VolumeMl volume, LocalDate dataColeta, LocalDate hoje, PrazosDeValidade prazos) {
    }

    public boolean descartarPorValidade(LocalDate hoje, LocalDateTime momento) {
        return false;
    }

    public void registrarEntrega(LocalDate hoje) {
    }

    public void confirmarRecebimentoIntegro(LocalDate hoje) {
    }

    public void bloquearPorNaoConformidade() {
    }

    public void registrarUtilizacao(LocalDate hoje) {
    }

    public boolean estaDisponivelEm(LocalDate hoje) {
        return false;
    }

    public Long id() { return id; }
    public CodigoBolsa codigo() { return codigo; }
    public TipoComponente tipoComponente() { return tipoComponente; }
    public TipoSanguineo tipoSanguineo() { return tipoSanguineo; }
    public VolumeMl volume() { return volume; }
    public Validade validade() { return validade; }
    public StatusBolsa status() { return status; }
    public Optional<Descarte> descarte() { return Optional.ofNullable(descarte); }
}
