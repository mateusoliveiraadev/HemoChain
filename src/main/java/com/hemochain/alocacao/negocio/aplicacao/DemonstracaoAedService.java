package com.hemochain.alocacao.negocio.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.alocacao.negocio.aplicacao.ResultadoAed.*;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;
import com.hemochain.estrutura.*;
import com.hemochain.estrutura.DadosAed.*;
import com.hemochain.requisicao.negocio.aplicacao.AtendimentoDaRequisicao;
import com.hemochain.requisicao.negocio.aplicacao.FichaDaRequisicao;
import com.hemochain.requisicao.negocio.dominio.StatusRequisicao;

/** Uma execucao academica: somente leitura do banco; nenhuma reserva entre chamadas. */
@Service
public class DemonstracaoAedService {
    private final ConsultaDeEstoque bolsas;
    private final AtendimentoDaRequisicao requisicoes;
    private final CompatibilidadeHemacias compatibilidade;
    private final Clock relogio;

    public DemonstracaoAedService(ConsultaDeEstoque bolsas, AtendimentoDaRequisicao requisicoes,
            CompatibilidadeHemacias compatibilidade, Clock relogio) {
        this.bolsas = bolsas;
        this.requisicoes = requisicoes;
        this.compatibilidade = compatibilidade;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public ResultadoAed demonstrar(List<DestinoPedido> destinos) {
        List<PedidoAed> pedidos = new ArrayList<>();
        for (DestinoPedido destino : destinos) {
            FichaDaRequisicao r = requisicoes.ficha(destino.requisicaoId());
            if (r.status() != StatusRequisicao.SOLICITADA)
                throw new RegraDeNegocioViolada("Use requisicoes ainda nao atendidas (SOLICITADA).");
            if (r.tipoComponente() != TipoComponente.CONCENTRADO_HEMACIAS)
                throw new DadoInvalido("A demonstracao suporta somente hemacias.");
            pedidos.add(new PedidoAed(r.id(), r.tipoSanguineo(), r.quantidade(),
                    new Ponto(r.hospital().id(), destino.x(), destino.y())));
        }
        List<BolsaAed> estoque = new ArrayList<>();
        // Nao chama BolsaService.listar(): esse metodo pode descartar bolsas no banco.
        // A fonte pode vir ordenada; a FEFO academica continua inserindo cada candidata manualmente.
        for (FichaDaBolsa b : bolsas.listarSemVerificarValidade()) {
            estoque.add(new BolsaAed(b.id(), b.tipoSanguineo(), b.tipoComponente(),
                    b.validade(), b.status() == StatusBolsa.DISPONIVEL));
        }
        return calcular(estoque, pedidos, new Ponto(0, 0, 0), LocalDate.now(relogio));
    }

    /** Parte algoritmica, tambem exercitada com os mesmos dados do programa C. */
    public ResultadoAed calcular(List<BolsaAed> estoque, List<PedidoAed> pedidos, Ponto origem, LocalDate hoje) {
        if (estoque == null || pedidos == null || origem == null || origem.hospitalId() != 0 || hoje == null)
            throw new IllegalArgumentException("Informe estoque, pedidos, origem e data.");
        for (int i = 0; i < pedidos.size(); i++) {
            PedidoAed p = pedidos.get(i);
            if (p == null) throw new IllegalArgumentException("Pedido nulo.");
            for (int j = 0; j < i; j++) {
                PedidoAed anterior = pedidos.get(j);
                if (p.id() == anterior.id()) throw new IllegalArgumentException("Requisicao repetida.");
                if (p.destino().hospitalId() == anterior.destino().hospitalId()
                        && (p.destino().x() != anterior.destino().x() || p.destino().y() != anterior.destino().y()))
                    throw new IllegalArgumentException("O mesmo hospital deve ter as mesmas coordenadas.");
            }
        }
        int capacidade = estoque.size() * 2 + 1;
        IndiceEstoqueHash indice = new IndiceEstoqueHash(capacidade);
        for (BolsaAed bolsa : estoque) {
            if (!indice.inserir(bolsa)) throw new IllegalArgumentException("ID de bolsa duplicado.");
        }
        List<Atendimento> atendimentos = new ArrayList<>();
        List<Ponto> destinos = new ArrayList<>();
        for (PedidoAed pedido : pedidos) {
            EstoqueFefo fefo = new EstoqueFefo(estoque.size());
            int consultas = 0;
            for (BolsaAed referencia : estoque) {
                BolsaAed bolsa = indice.buscar(referencia.id());
                consultas++;
                if (bolsa == null || !bolsa.disponivel() || !bolsa.validade().isAfter(hoje)
                        || bolsa.componente() != TipoComponente.CONCENTRADO_HEMACIAS) continue;
                if (compatibilidade.podeDoarHemacias(bolsa.tipo(), pedido.receptor())) fefo.inserir(bolsa);
            }
            List<BolsaEscolhida> escolhidas = new ArrayList<>();
            boolean atendido = fefo.tamanho() >= pedido.quantidade();
            if (atendido) {
                for (int i = 0; i < pedido.quantidade(); i++) {
                    BolsaAed bolsa = fefo.obter(i);
                    escolhidas.add(new BolsaEscolhida(bolsa.id(), bolsa.tipo(), bolsa.validade(), indice.posicao(bolsa.id())));
                    indice.remover(bolsa.id()); // Alocada apenas nesta execucao; nunca altera a entidade JPA.
                }
                boolean repetido = false;
                for (Ponto ponto : destinos) {
                    if (ponto.hospitalId() == pedido.destino().hospitalId()) repetido = true;
                }
                if (!repetido) destinos.add(pedido.destino());
            }
            atendimentos.add(new Atendimento(pedido.id(), pedido.destino().hospitalId(), pedido.receptor(),
                    pedido.quantidade(), atendido, atendido ? "Alocada nesta execucao, sem gravacao."
                    : "Estoque compativel insuficiente; nenhuma bolsa consumida por este pedido.",
                    consultas, fefo.tamanho(), List.copyOf(escolhidas)));
        }
        return new ResultadoAed(hoje, "TEMPORARIA_SEM_GRAVACAO", capacidade, List.copyOf(atendimentos),
                new VizinhoMaisProximo().calcular(origem, destinos));
    }
}
