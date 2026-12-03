package com.hemochain.alocacao.negocio.aplicacao;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estrutura.VizinhoMaisProximo.Rota;

public record ResultadoAed(LocalDate dataReferencia, String escopo, int capacidadeHash,
        List<Atendimento> atendimentos, Rota rota) {
    public record Entrada(@NotEmpty List<@NotNull @Valid DestinoPedido> pedidos) { }
    public record DestinoPedido(@NotNull @Positive Long requisicaoId, @NotNull Double x, @NotNull Double y) { }
    public record BolsaEscolhida(long id, TipoSanguineo doador, LocalDate validade, int posicaoHash) { }
    public record Atendimento(long pedidoId, long hospitalId, TipoSanguineo receptor,
            int quantidadeSolicitada, boolean atendido, String motivo, int consultasHash,
            int candidatasCompativeis, List<BolsaEscolhida> bolsas) { }
}
