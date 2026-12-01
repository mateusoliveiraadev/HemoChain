package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Raiz do agregado Bolsa: unico ponto de alteracao da bolsa e de sua situacao no estoque. */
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
        exigirDados(codigo, tipoComponente, tipoSanguineo, volume);
        exigirColetaAte(dataColeta, hoje);
        return new Bolsa(null, codigo, tipoComponente, tipoSanguineo, volume,
                prazos.validadePara(tipoComponente, dataColeta), StatusBolsa.DISPONIVEL, null);
    }

    public static Bolsa reconstituir(Long id, CodigoBolsa codigo, TipoComponente tipoComponente,
            TipoSanguineo tipoSanguineo, VolumeMl volume, Validade validade, StatusBolsa status, Descarte descarte) {
        exigirDados(codigo, tipoComponente, tipoSanguineo, volume);
        if (validade == null || status == null) {
            throw new DadoInvalido("Bolsa exige validade e situacao.");
        }
        if ((status == StatusBolsa.DESCARTADO) != (descarte != null)) {
            throw new DadoInvalido("Somente bolsa descartada possui registro de descarte.");
        }
        return new Bolsa(id, codigo, tipoComponente, tipoSanguineo, volume, validade, status, descarte);
    }

    public void corrigirCadastro(CodigoBolsa codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            VolumeMl volume, LocalDate dataColeta, LocalDate hoje, PrazosDeValidade prazos) {
        if (status != StatusBolsa.DISPONIVEL || validade.vencidaEm(hoje)) {
            throw new RegraDeNegocioViolada("Somente bolsa disponivel e valida pode ser alterada.");
        }
        exigirDados(codigo, tipoComponente, tipoSanguineo, volume);
        exigirColetaAte(dataColeta, hoje);
        Validade novaValidade = prazos.validadePara(tipoComponente, dataColeta);
        this.codigo = codigo;
        this.tipoComponente = tipoComponente;
        this.tipoSanguineo = tipoSanguineo;
        this.volume = volume;
        this.validade = novaValidade;
    }

    /** @return true se descartou agora; false se a bolsa ja estava descartada (o primeiro descarte e preservado). */
    public boolean descartarPorValidade(LocalDate hoje, LocalDateTime momento) {
        if (status == StatusBolsa.DESCARTADO) {
            return false;
        }
        if (status != StatusBolsa.DISPONIVEL) {
            throw new RegraDeNegocioViolada("Somente bolsa disponivel pode ser descartada por validade.");
        }
        if (!validade.vencidaEm(hoje)) {
            throw new RegraDeNegocioViolada("Bolsa ainda esta dentro da validade.");
        }
        // Mesma precisao do TIMESTAMP(6) do banco, inclusive na resposta inicial.
        descarte = new Descarte(momento.truncatedTo(ChronoUnit.MICROS), "Validade atingida ou ultrapassada", "SISTEMA");
        status = StatusBolsa.DESCARTADO;
        return true;
    }

    public void registrarEntrega(LocalDate hoje) {
        if (status != StatusBolsa.DISPONIVEL || validade.vencidaEm(hoje)) {
            throw new RegraDeNegocioViolada("A entrega exige bolsa disponivel e valida.");
        }
        status = StatusBolsa.ENTREGUE;
    }

    public void confirmarRecebimentoIntegro(LocalDate hoje) {
        if (status != StatusBolsa.ENTREGUE) {
            throw new RegraDeNegocioViolada("Bolsa nao esta entregue.");
        }
        if (validade.vencidaEm(hoje)) {
            throw new RegraDeNegocioViolada("Bolsa vencida: registre recebimento nao conforme.");
        }
        status = StatusBolsa.RECEBIDA;
    }

    public void bloquearPorNaoConformidade() {
        if (status != StatusBolsa.ENTREGUE) {
            throw new RegraDeNegocioViolada("Bolsa nao esta entregue.");
        }
        status = StatusBolsa.BLOQUEADA;
    }

    public void registrarUtilizacao(LocalDate hoje) {
        if (status != StatusBolsa.RECEBIDA || validade.vencidaEm(hoje)) {
            throw new RegraDeNegocioViolada("Uso exige recebimento integro, bolsa valida e ainda nao utilizada.");
        }
        status = StatusBolsa.UTILIZADA;
    }

    public boolean estaDisponivelEm(LocalDate hoje) {
        return status == StatusBolsa.DISPONIVEL && !validade.vencidaEm(hoje);
    }

    public boolean vencidaEm(LocalDate hoje) {
        return validade.vencidaEm(hoje);
    }

    private static void exigirDados(CodigoBolsa codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            VolumeMl volume) {
        if (codigo == null || tipoComponente == null || tipoSanguineo == null || volume == null) {
            throw new DadoInvalido("Bolsa exige codigo, componente, tipo sanguineo e volume.");
        }
    }

    private static void exigirColetaAte(LocalDate dataColeta, LocalDate hoje) {
        if (dataColeta == null) {
            throw new DadoInvalido("Informe a data de coleta.");
        }
        if (dataColeta.isAfter(hoje)) {
            throw new DadoInvalido("Data de coleta nao pode ser futura.");
        }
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
