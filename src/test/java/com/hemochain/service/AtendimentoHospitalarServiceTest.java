package com.hemochain.service;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

import com.hemochain.compartilhado.dominio.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.*;
import com.hemochain.entity.*;
import com.hemochain.repository.*;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;
import com.hemochain.estoque.dados.BolsaJpa;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.MovimentacaoDeEstoque;
import com.hemochain.rastreabilidade.negocio.aplicacao.RastreabilidadeService;
import com.hemochain.rastreabilidade.negocio.dominio.TipoEventoBolsa;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class AtendimentoHospitalarServiceTest {
    private final RequisicaoRepository requisicoes = mock(RequisicaoRepository.class);
    private final MovimentacaoDeEstoque estoque = mock(MovimentacaoDeEstoque.class);
    private final EntityManager em = mock(EntityManager.class);
    private final EntregaHospitalarRepository entregas = mock(EntregaHospitalarRepository.class);
    private final RastreabilidadeService historico = mock(RastreabilidadeService.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-10T12:00:00Z"), ZoneOffset.UTC);
    private AtendimentoHospitalarService service(Duration prazo) {
        return new AtendimentoHospitalarService(requisicoes, estoque, em, entregas,
                new CompatibilidadeHemacias(), historico, clock, prazo);
    }
    @Test void prazoZeroOuNegativoImpedeInicializacao() {
        assertThrows(IllegalArgumentException.class, () -> service(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> service(Duration.ofSeconds(-1)));
    }
    @Test void prazoConfiguradoECalculadoNoServidorEAssociacaoEExplicita() {
        var r = new RequisicaoHospitalar(1L, TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.A_NEGATIVO, 1, UrgenciaRequisicao.ROTINA, LocalDate.now());
        var h = new Hospital("Sintetico", "S", "S"); ReflectionTestUtils.setField(h, "id", 1L);r.setHospital(h);
        ReflectionTestUtils.setField(r, "id", 2L);
        var b = new FichaDaBolsa(3L, "B3", TipoComponente.CONCENTRADO_HEMACIAS, TipoSanguineo.O_NEGATIVO, 450,
                LocalDate.of(2026,10,8), LocalDate.of(2026,11,12), StatusBolsa.DISPONIVEL, null, null, null);
        when(requisicoes.buscarParaAtualizacao(2L)).thenReturn(Optional.of(r));
        when(estoque.bloquear(3L)).thenReturn(b);
        when(em.getReference(BolsaJpa.class, 3L)).thenReturn(mock(BolsaJpa.class));
        when(entregas.save(any())).thenAnswer(i -> i.getArgument(0));
        var e = service(Duration.ofMinutes(90)).registrarEntrega(2L,3L);
        assertEquals(clock.instant().plusSeconds(5400), e.getPrazoConfirmacao());
        verify(estoque).registrarEntrega(3L);
        verify(historico).registrar(eq(3L), eq(TipoEventoBolsa.ENTREGA_REGISTRADA), anyString(), anyString());
    }
    @Test void hospitalSemCorrespondenciaERecusado() {
        var h = new Hospital("Sintetico", "S", "S");ReflectionTestUtils.setField(h,"id",1L);
        var r = new RequisicaoHospitalar();r.setHospital(h);
        assertThrows(ResponseStatusException.class, () -> AtendimentoHospitalarService.exigirHospital(r,2L));
        assertThrows(ResponseStatusException.class, () -> AtendimentoHospitalarService.exigirHospital(r,null));
    }
}
