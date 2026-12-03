package com.hemochain.requisicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;

import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;

@SpringBootTest
@Transactional
class RequisicaoServiceTest {

    @Autowired
    private RequisicaoService requisicaoService;

    @Autowired
    private HospitalService hospitalService;

    @Test
    void cadastrarRequisicaoVinculadaAoHospitalComSucesso() {
        FichaDoHospital hospital = hospitalService.cadastrar(new DadosDoHospital("Hospital Central", "111", "111"));

        NovaRequisicao requisicao = new NovaRequisicao(
                hospital.id(), TipoComponente.CONCENTRADO_HEMACIAS, TipoSanguineo.O_NEGATIVO,
                2, UrgenciaRequisicao.EMERGENCIAL, LocalDate.now().plusDays(1));

        FichaDaRequisicao salva = requisicaoService.cadastrar(requisicao);

        assertNotNull(salva.id());
        assertEquals(hospital.id(), salva.hospital().id());
        assertEquals("Hospital Central", salva.hospital().nome());
    }

    @Test
    void cadastrarComHospitalInexistenteDeveFalhar() {
        NovaRequisicao requisicao = new NovaRequisicao(
                9999L, TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO,
                1, UrgenciaRequisicao.ROTINA, LocalDate.now().plusDays(3));

        assertThrows(RecursoNaoEncontrado.class, () -> requisicaoService.cadastrar(requisicao));
    }

    @Test
    void cadastrarSemHospitalIdDeveFalhar() {
        NovaRequisicao requisicao = new NovaRequisicao(
                null, TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO,
                1, UrgenciaRequisicao.ROTINA, LocalDate.now().plusDays(3));

        assertThrows(DadoInvalido.class, () -> requisicaoService.cadastrar(requisicao));
    }

    @Test
    void listarTodasRetornaRequisicoesCadastradas() {
        FichaDoHospital hospital = hospitalService.cadastrar(new DadosDoHospital("Hospital Sul", "222", "222"));
        requisicaoService.cadastrar(new NovaRequisicao(
                hospital.id(), TipoComponente.PLAQUETAS, TipoSanguineo.B_POSITIVO,
                3, UrgenciaRequisicao.URGENTE, LocalDate.now().plusDays(2)));

        assertTrue(requisicaoService.listarTodas().size() >= 1);
    }
}
