package com.hemochain.requisicao.negocio.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Agregado Requisicao e politica de situacao (SDD-04 da auditoria). Sem Spring nem banco. */
class RequisicaoTest {
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 9, 0);

    private Requisicao requisicaoDe(int quantidade) {
        return Requisicao.registrar(10L, TipoComponente.CONCENTRADO_HEMACIAS, TipoSanguineo.A_NEGATIVO, quantidade,
                UrgenciaRequisicao.URGENTE, LocalDate.of(2026, 12, 2), AGORA);
    }

    @Test
    void registrarComecaSolicitadaEExigeHospitalEQuantidadePositiva() {
        assertEquals(StatusRequisicao.SOLICITADA, requisicaoDe(2).status());
        assertThrows(DadoInvalido.class, () -> requisicaoDe(0));
        assertThrows(DadoInvalido.class, () -> Requisicao.registrar(null, TipoComponente.PLASMA,
                TipoSanguineo.A_POSITIVO, 1, UrgenciaRequisicao.ROTINA, LocalDate.of(2026, 12, 2), AGORA));
    }

    @Test
    void somenteOHospitalDaRequisicaoOperaSobreEla() {
        Requisicao requisicao = requisicaoDe(1);
        assertDoesNotThrow(() -> requisicao.exigirHospital(10L));
        assertThrows(AcessoNegado.class, () -> requisicao.exigirHospital(11L));
        assertThrows(AcessoNegado.class, () -> requisicao.exigirHospital(null));
    }

    @Test
    void naoAceitaEntregaAlemDaQuantidadeSolicitada() {
        Requisicao requisicao = requisicaoDe(2);
        assertDoesNotThrow(() -> requisicao.exigirQuantidadePendente(1));
        assertThrows(RegraDeNegocioViolada.class, () -> requisicao.exigirQuantidadePendente(2));
        assertThrows(RegraDeNegocioViolada.class,
                () -> requisicao.atualizarSituacao(new ResumoDoAtendimento(3, 0, 0, false, false)));
        assertEquals(StatusRequisicao.SOLICITADA, requisicao.status());
    }

    @Test
    void resumoDoAtendimentoRecusaContagensIncoerentes() {
        assertThrows(DadoInvalido.class, () -> new ResumoDoAtendimento(-1, 0, 0, false, false));
        assertThrows(DadoInvalido.class, () -> new ResumoDoAtendimento(1, 2, 0, false, false));
        assertThrows(DadoInvalido.class, () -> new ResumoDoAtendimento(2, 1, 2, false, false));
    }

    /** Tabela da situacao para requisicao de 2 bolsas, incluindo a precedencia pendencia > nao conformidade. */
    @ParameterizedTest(name = "entregues={0} recebidas={1} utilizadas={2} pendencia={3} naoConforme={4} -> {5}")
    @CsvSource({
            "0, 0, 0, false, false, SOLICITADA",
            "1, 0, 0, false, false, PARCIALMENTE_ENTREGUE",
            "2, 0, 0, false, false, ENTREGUE",
            "2, 1, 0, false, false, PARCIALMENTE_RECEBIDA",
            "2, 2, 0, false, false, RECEBIDA",
            "2, 2, 1, false, false, PARCIALMENTE_UTILIZADA",
            "2, 2, 2, false, false, UTILIZADA",
            "2, 1, 1, false, true,  NAO_CONFORME",
            "2, 1, 0, true,  false, RECEBIMENTO_PENDENTE",
            "2, 1, 0, true,  true,  RECEBIMENTO_PENDENTE",
            "1, 0, 0, true,  false, RECEBIMENTO_PENDENTE"
    })
    void situacaoDerivadaDoResumoDoAtendimento(int entregues, int recebidas, int utilizadas, boolean pendencia,
            boolean naoConforme, StatusRequisicao esperada) {
        Requisicao requisicao = requisicaoDe(2);
        requisicao.atualizarSituacao(new ResumoDoAtendimento(entregues, recebidas, utilizadas, pendencia, naoConforme));
        assertEquals(esperada, requisicao.status());
    }
}
