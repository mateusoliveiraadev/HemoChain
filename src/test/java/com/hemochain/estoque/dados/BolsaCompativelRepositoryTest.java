package com.hemochain.estoque.dados;

import static com.hemochain.compartilhado.dominio.TipoSanguineo.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.dominio.*;

// Teste de INTEGRACAO do adaptador JPA: a consulta de sugestao (FEFO) roda de verdade em SQL.
@DataJpaTest
@Import(RepositorioDeBolsasJpa.class)
class BolsaCompativelRepositoryTest {
    @Autowired private RepositorioDeBolsasJpa bolsas;
    private final LocalDate hoje = LocalDate.now();
    private final PrazosDeValidade prazos = new PrazosDeValidade(35, 365, 5, 365);

    /** Bolsa cuja validade termina em {@code diasParaVencer} (coleta ajustada pela tabela de prazos). */
    private Bolsa bolsa(String codigo, TipoComponente componente, TipoSanguineo tipo, int diasParaVencer) {
        long prazo = java.time.temporal.ChronoUnit.DAYS.between(hoje, prazos.validadePara(componente, hoje).vencimento());
        LocalDate coleta = hoje.plusDays(diasParaVencer - prazo);
        return bolsas.salvar(Bolsa.cadastrar(new CodigoBolsa(codigo), componente, tipo, new VolumeMl(450), coleta,
                hoje, prazos));
    }

    @Test
    void retornaSomenteHemaciasDisponiveisCompativeisOrdenadasPorValidade() {
        bolsa("A-NEG-10D", TipoComponente.CONCENTRADO_HEMACIAS, A_NEGATIVO, 10);
        bolsa("O-NEG-3D", TipoComponente.CONCENTRADO_HEMACIAS, O_NEGATIVO, 3);
        bolsa("B-POS-1D", TipoComponente.CONCENTRADO_HEMACIAS, B_POSITIVO, 1);
        bolsa("O-NEG-PLAQ", TipoComponente.PLAQUETAS, O_NEGATIVO, 2);
        Bolsa descartada = bolsa("O-NEG-DESC", TipoComponente.CONCENTRADO_HEMACIAS, O_NEGATIVO, 1);
        descartada.descartarPorValidade(hoje.plusDays(1), hoje.atStartOfDay());
        bolsas.salvar(descartada);

        List<Bolsa> sugeridas = bolsas.disponiveisPorValidade(TipoComponente.CONCENTRADO_HEMACIAS,
                List.of(O_NEGATIVO, A_NEGATIVO));

        assertEquals(List.of("O-NEG-3D", "A-NEG-10D"), sugeridas.stream().map(b -> b.codigo().valor()).toList());
    }

    @Test
    void mapeamentoIdaEVoltaPreservaDescarteEValidade() {
        Bolsa bolsa = bolsa("IDA-VOLTA", TipoComponente.PLASMA, AB_POSITIVO, 0);
        bolsa.descartarPorValidade(hoje, hoje.atTime(10, 15, 30, 123_456_789));
        bolsas.salvar(bolsa);

        Bolsa relida = bolsas.buscar(bolsa.id()).orElseThrow();

        assertEquals(StatusBolsa.DESCARTADO, relida.status());
        assertEquals(bolsa.validade(), relida.validade());
        assertEquals(bolsa.descarte(), relida.descarte());
        assertTrue(bolsas.existeCodigo(new CodigoBolsa(" ida-volta "), null));
        assertFalse(bolsas.existeCodigo(new CodigoBolsa("IDA-VOLTA"), bolsa.id()));
    }
}
