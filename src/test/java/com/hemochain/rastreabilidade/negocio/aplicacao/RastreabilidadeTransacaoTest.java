package com.hemochain.rastreabilidade.negocio.aplicacao;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

import com.hemochain.compartilhado.dominio.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.LocalDate;
import java.util.UUID;
import com.hemochain.expedicao.dados.EntregaJpaRepository;
import com.hemochain.expedicao.negocio.aplicacao.AtendimentoHospitalarService;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;
import com.hemochain.requisicao.dados.RequisicaoJpaRepository;
import com.hemochain.requisicao.negocio.aplicacao.*;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;
import com.hemochain.estoque.dados.BolsaJpaRepository;
import com.hemochain.estoque.negocio.aplicacao.*;
import com.hemochain.estoque.negocio.dominio.CodigoBolsa;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;

@SpringBootTest(properties = "spring.jpa.show-sql=false")
class RastreabilidadeTransacaoTest {
    // "Hoje" do teste vem do mesmo relogio da aplicacao (UTC), nao do fuso da maquina.
    @Autowired java.time.Clock relogio;
    @Autowired BolsaService bolsas;
    @Autowired BolsaJpaRepository repository;
    @Autowired AtendimentoHospitalarService atendimento;
    @Autowired RequisicaoService requisicoes;
    @Autowired HospitalService hospitais;
    @Autowired EntregaJpaRepository entregas;
    @SpyBean RastreabilidadeService rastreabilidade;

    private DadosDaBolsa dados() {
        return new DadosDaBolsa("TX-" + UUID.randomUUID(), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO, 450, LocalDate.now(relogio));
    }

    @Test void falhaNoHistoricoReverteCadastro() {
        var b = dados();
        RastreabilidadeService alvo = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(rastreabilidade);
        doThrow(new IllegalStateException("Falha de persistencia induzida pelo teste"))
                .when(alvo).registrar(any(), any(), anyString(), anyString());
        try {
            assertThrows(IllegalStateException.class, () -> bolsas.cadastrar(b));
            assertFalse(repository.existsByCodigo(new CodigoBolsa(b.codigo()).valor()));
        } finally { reset(alvo); }
    }

    @Test void falhaNoHistoricoReverteEntregaEStatus() {
        var b = bolsas.cadastrar(dados());
        var h = hospitais.cadastrar(new DadosDoHospital("Hospital TX sintetico", "SINTETICO", "0000"));
        var r = requisicoes.cadastrar(new NovaRequisicao(h.id(), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO, 1, UrgenciaRequisicao.ROTINA, LocalDate.now(relogio).plusDays(1)));
        RastreabilidadeService alvo = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(rastreabilidade);
        doThrow(new IllegalStateException("Falha de persistencia induzida pelo teste"))
                .when(alvo).registrar(any(), any(), anyString(), anyString());
        try {
            assertThrows(IllegalStateException.class, () -> atendimento.registrarEntrega(r.id(), b.id()));
            assertEquals(StatusBolsa.DISPONIVEL, repository.findById(b.id()).orElseThrow().getStatus());
            assertTrue(entregas.findByRequisicaoIdOrderByEntregueEmAscIdAsc(r.id()).isEmpty());
            assertEquals(1, rastreabilidade.historico(b.id()).size());
        } finally { reset(alvo); }
    }

    @Test void falhaNoHistoricoReverteRecebimentoEUtilizacao() {
        var b = bolsas.cadastrar(dados());
        var h = hospitais.cadastrar(new DadosDoHospital("Hospital TX recebimento", "SINTETICO", "0000"));
        var r = requisicoes.cadastrar(new NovaRequisicao(h.id(), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO, 1, UrgenciaRequisicao.ROTINA, LocalDate.now(relogio).plusDays(1)));
        var e = atendimento.registrarEntrega(r.id(),b.id());
        RastreabilidadeService alvo = org.springframework.test.util.AopTestUtils.getUltimateTargetObject(rastreabilidade);
        doThrow(new IllegalStateException("Falha induzida"))
                .when(alvo).registrar(any(),any(),anyString(),anyString());
        try {
            assertThrows(IllegalStateException.class, () -> atendimento.receber(r.id(),e.id(),h.id(),CondicaoRecebimento.INTEGRA,""));
            assertNull(entregas.findById(e.id()).orElseThrow().getRecebidaEm());
            assertEquals(StatusBolsa.ENTREGUE,repository.findById(b.id()).orElseThrow().getStatus());
        } finally {reset(alvo);}
        atendimento.receber(r.id(),e.id(),h.id(),CondicaoRecebimento.INTEGRA,"");
        doThrow(new IllegalStateException("Falha induzida"))
                .when(alvo).registrar(any(),any(),anyString(),anyString());
        try {
            assertThrows(IllegalStateException.class, () -> atendimento.utilizar(r.id(),e.id(),h.id()));
            assertNull(entregas.findById(e.id()).orElseThrow().getUtilizadaEm());
            assertEquals(StatusBolsa.RECEBIDA,repository.findById(b.id()).orElseThrow().getStatus());
            assertEquals(3,rastreabilidade.historico(b.id()).size());
        } finally {reset(alvo);}
    }
}
