package com.hemochain.expedicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.expedicao.negocio.dominio.ContagemDoAtendimento;
import com.hemochain.expedicao.negocio.dominio.Entrega;
import com.hemochain.expedicao.negocio.dominio.eventos.EntregaRegistrada;

/** Caso de uso de entrega com as portas simuladas: sem Spring e sem banco. */
class AtendimentoHospitalarServiceTest {
    private final RequisicoesParaAtendimento requisicoes = mock(RequisicoesParaAtendimento.class);
    private final EstoqueParaExpedicao estoque = mock(EstoqueParaExpedicao.class);
    private final RepositorioDeEntregas entregas = mock(RepositorioDeEntregas.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final CompatibilidadeParaEntrega compatibilidade = (doador, receptor) ->
            doador == TipoSanguineo.O_NEGATIVO || doador == receptor;
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-10T12:00:00Z"), ZoneOffset.UTC);

    private AtendimentoHospitalarService service(Duration prazo) {
        return new AtendimentoHospitalarService(requisicoes, estoque, entregas, compatibilidade, eventos, clock, prazo);
    }

    private void requisicaoDeHemaciasANegativo() {
        when(requisicoes.bloquear(2L)).thenReturn(new RequisicaoAtendida(2L, 1L,
                TipoComponente.CONCENTRADO_HEMACIAS, TipoSanguineo.A_NEGATIVO, 1));
        when(entregas.salvar(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test void prazoZeroOuNegativoImpedeInicializacao() {
        assertThrows(IllegalArgumentException.class, () -> service(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> service(Duration.ofSeconds(-1)));
    }

    @Test void prazoConfiguradoECalculadoNoServidorEAssociacaoEExplicita() {
        requisicaoDeHemaciasANegativo();
        when(estoque.bloquear(3L)).thenReturn(new BolsaParaEntrega(3L, TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO));

        Entrega e = service(Duration.ofMinutes(90)).registrarEntrega(2L, 3L);

        assertEquals(clock.instant().plusSeconds(5400), e.prazoConfirmacao());
        assertEquals(2L, e.requisicaoId());
        assertEquals(3L, e.bolsaId());
        verify(estoque).registrarEntrega(3L);
        verify(eventos).publishEvent(new EntregaRegistrada(3L, 2L, 1L, "PERFIL:GESTOR_HEMOCENTRO"));
        verify(requisicoes).atualizarSituacao(eq(2L), any(ContagemDoAtendimento.class));
    }

    @Test void bolsaIncompativelOuDeOutroComponenteNaoEEntregue() {
        requisicaoDeHemaciasANegativo();
        when(estoque.bloquear(4L)).thenReturn(new BolsaParaEntrega(4L, TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.B_NEGATIVO));
        when(estoque.bloquear(5L)).thenReturn(new BolsaParaEntrega(5L, TipoComponente.PLASMA,
                TipoSanguineo.O_NEGATIVO));

        assertThrows(RegraDeNegocioViolada.class, () -> service(Duration.ofHours(1)).registrarEntrega(2L, 4L));
        assertThrows(RegraDeNegocioViolada.class, () -> service(Duration.ofHours(1)).registrarEntrega(2L, 5L));
        verify(estoque, never()).registrarEntrega(any());
        verify(entregas, never()).salvar(any());
    }

    @Test void hospitalSemCorrespondenciaERecusado() {
        when(requisicoes.bloquearDoHospital(2L, 9L)).thenThrow(new AcessoNegado("Operacao restrita ao hospital da requisicao."));

        assertThrows(AcessoNegado.class, () -> service(Duration.ofHours(1))
                .receber(2L, 7L, 9L, com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento.INTEGRA, ""));
        verifyNoInteractions(estoque);
        verify(entregas, never()).buscar(any());
    }
}
