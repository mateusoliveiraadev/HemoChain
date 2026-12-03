package com.hemochain.alocacao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static com.hemochain.compartilhado.dominio.TipoSanguineo.*;
import static com.hemochain.compartilhado.dominio.TipoComponente.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estrutura.*;
import com.hemochain.estrutura.DadosAed.*;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.requisicao.negocio.aplicacao.AtendimentoDaRequisicao;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;

class DemonstracaoAedServiceTest {
    final LocalDate hoje = LocalDate.of(2026, 12, 3);
    final CompatibilidadeHemacias matriz = new CompatibilidadeHemacias();
    final DemonstracaoAedService service = new DemonstracaoAedService(mock(ConsultaDeEstoque.class),
            mock(AtendimentoDaRequisicao.class), matriz, Clock.systemUTC());
    final Ponto origem = new Ponto(0, 0, 0);

    List<BolsaAed> estoque() {
        // Mesma entrada, inclusive a ordem, de demo_u2.c.
        return List.of(new BolsaAed(1,O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.plusDays(5),true),
                new BolsaAed(7,O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.plusDays(2),true),
                new BolsaAed(13,B_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.plusDays(1),true),
                new BolsaAed(4,A_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.plusDays(2),true),
                new BolsaAed(10,O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.minusDays(1),true),
                new BolsaAed(16,O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.plusDays(1),false),
                new BolsaAed(19,O_NEGATIVO,PLASMA,hoje.plusDays(1),true),
                new BolsaAed(22,O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje,true));
    }
    PedidoAed pedido(long id, int quantidade, long hospital, double x, double y) {
        return new PedidoAed(id, A_NEGATIVO, quantidade, new Ponto(hospital,x,y));
    }

    @Test void integraOsQuatroAlgoritmosEProduzSaidaComparavelAoC() throws Exception {
        var entrada = estoque();
        var resultado = service.calcular(entrada, List.of(pedido(101,1,10,1,0),
                pedido(102,1,20,3,0), pedido(103,1,30,0,2)), origem, hoje);
        assertEquals("TEMPORARIA_SEM_GRAVACAO", resultado.escopo());
        assertEquals(List.of(4L,7L,1L), resultado.atendimentos().stream()
                .map(a -> a.bolsas().get(0).id()).toList());
        assertEquals(List.of(0L,10L,20L,30L), resultado.rota().pontos().stream().map(Ponto::hospitalId).toList());
        assertEquals(3 + Math.sqrt(13), resultado.rota().distanciaTotal(), 1e-9);
        assertEquals(entrada, estoque()); // Apenas registros imutaveis, sem mudar o estoque recebido.
        for (var a : resultado.atendimentos()) {
            assertEquals(8, a.consultasHash());
            assertTrue(a.atendido());
            assertEquals(a.bolsas().get(0).id() % 17, a.bolsas().get(0).posicaoHash());
        }

        StringBuilder saida = new StringBuilder("MATRIZ=");
        TipoSanguineo[] ordem = {O_NEGATIVO,O_POSITIVO,A_NEGATIVO,A_POSITIVO,B_NEGATIVO,B_POSITIVO,AB_NEGATIVO,AB_POSITIVO};
        for (var d : ordem) for (var r : ordem) saida.append(matriz.podeDoarHemacias(d,r) ? '1' : '0');
        EstoqueFefo fefo = new EstoqueFefo(4);
        for (long[] item : new long[][]{{9,5},{7,2},{4,2},{8,3}})
            fefo.inserir(new BolsaAed(item[0],O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje.plusDays(item[1]),true));
        saida.append("\nFEFO=");
        for (int i=0; i<fefo.tamanho(); i++) { if(i>0) saida.append(','); saida.append(fefo.obter(i).id()); }
        IndiceEstoqueHash hash = new IndiceEstoqueHash(3);
        for (long id : new long[]{1,4,7}) assertTrue(hash.inserir(new BolsaAed(id,O_NEGATIVO,CONCENTRADO_HEMACIAS,hoje,true)));
        assertEquals(1,hash.posicao(7)); assertNotNull(hash.buscar(4)); assertTrue(hash.remover(4)); assertNull(hash.buscar(4));
        saida.append("\nHASH=OK\nALOCACOES=");
        for (int i=0; i<resultado.atendimentos().size(); i++) {
            if(i>0) saida.append(',');
            var a = resultado.atendimentos().get(i);
            saida.append(a.pedidoId()).append(':').append(a.bolsas().get(0).id());
        }
        saida.append("\nROTA=");
        for (int i=0; i<resultado.rota().pontos().size(); i++) {
            if(i>0) saida.append(','); saida.append(resultado.rota().pontos().get(i).hospitalId());
        }
        saida.append(String.format(Locale.ROOT,"\nDISTANCIA=%.12f\n",resultado.rota().distanciaTotal()));
        Files.createDirectories(Path.of("target"));
        Files.writeString(Path.of("target/aed-java.txt"), saida.toString());
    }

    @Test void insuficienciaNaoConsomeParcialmenteEQuantidadeEhRespeitada() {
        var r = service.calcular(estoque(),List.of(pedido(1,4,10,1,0),pedido(2,2,10,1,0),
                pedido(3,1,10,1,0),pedido(4,1,20,2,0)),origem,hoje);
        assertFalse(r.atendimentos().get(0).atendido());
        assertTrue(r.atendimentos().get(0).bolsas().isEmpty());
        assertEquals(List.of(4L,7L),r.atendimentos().get(1).bolsas().stream().map(b->b.id()).toList());
        assertEquals(1,r.atendimentos().get(2).bolsas().get(0).id());
        assertFalse(r.atendimentos().get(3).atendido());
        assertEquals(2,r.rota().pontos().size()); // Um hospital, apesar de dois pedidos atendidos.
    }

    @Test void trataVaziosEDetectaDuplicatasECoordenadasDivergentes() {
        var r = service.calcular(List.of(),List.of(pedido(1,1,10,1,0)),origem,hoje);
        assertFalse(r.atendimentos().get(0).atendido());
        assertEquals(List.of(origem),r.rota().pontos());
        assertTrue(service.calcular(List.of(),List.of(),origem,hoje).atendimentos().isEmpty());
        var p = pedido(1,1,10,1,0);
        assertThrows(IllegalArgumentException.class,()->service.calcular(estoque(),List.of(p,p),origem,hoje));
        assertThrows(IllegalArgumentException.class,()->service.calcular(estoque(),
                List.of(p,pedido(2,1,10,2,0)),origem,hoje));
        assertThrows(IllegalArgumentException.class,()->service.calcular(
                List.of(estoque().get(0),estoque().get(0)),List.of(p),origem,hoje));
        assertThrows(IllegalArgumentException.class,()->matriz.podeDoarHemacias(null,A_NEGATIVO));
        assertThrows(IllegalArgumentException.class,()->new PedidoAed(1,A_NEGATIVO,0,new Ponto(10,1,0)));
    }
}
