package com.hemochain.rastreabilidade.dados;

import com.hemochain.compartilhado.dominio.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import com.hemochain.expedicao.dados.EntregaJpaRepository;
import com.hemochain.expedicao.negocio.aplicacao.AtendimentoHospitalarService;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;
import com.hemochain.requisicao.dados.RequisicaoJpaRepository;
import com.hemochain.requisicao.negocio.aplicacao.*;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;
import com.hemochain.estoque.negocio.aplicacao.BolsaService;
import com.hemochain.estoque.negocio.aplicacao.DadosDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.rastreabilidade.negocio.aplicacao.RastreabilidadeService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** Executado por mvn -Ppostgres-it verify contra PostgreSQL real configurado no ambiente. */
@SpringBootTest(properties = "spring.jpa.show-sql=false")
@ActiveProfiles("postgres-test")
class HistoricoPostgresIT {
    // "Hoje" do teste vem do mesmo relogio da aplicacao (UTC), nao do fuso da maquina.
    @Autowired java.time.Clock relogio;
    @Autowired JdbcTemplate jdbc;
    @Autowired BolsaService bolsas;
    @Autowired RastreabilidadeService historico;
    @Autowired HospitalService hospitais;
    @Autowired RequisicaoService requisicoes;
    @Autowired RequisicaoJpaRepository requisicaoRepository;
    @Autowired AtendimentoHospitalarService atendimento;

    private FichaDaBolsa cadastrar() {
        return bolsas.cadastrar(new DadosDaBolsa("PG-" + UUID.randomUUID(), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO, 450, LocalDate.now(relogio)));
    }
    private Long requisicao() {
        var h = hospitais.cadastrar(new DadosDoHospital("Hospital PG sintetico", "SINTETICO", "0000"));
        return requisicoes.cadastrar(new NovaRequisicao(h.id(), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO, 1, UrgenciaRequisicao.ROTINA, LocalDate.now(relogio).plusDays(1))).id();
    }

    @Test void bddSqlDiretoNaoAlteraNemExcluiERegistroOriginalPermanece() {
        var b = cadastrar(); var original = historico.historico(b.id()).get(0);
        assertThrows(DataAccessException.class, () -> jdbc.update("update evento_bolsa set origem='FORJADO' where id=?", original.id()));
        assertThrows(DataAccessException.class, () -> jdbc.update("delete from evento_bolsa where id=?", original.id()));
        assertThrows(DataAccessException.class, () -> jdbc.execute("truncate evento_bolsa"));
        var preservado = historico.historico(b.id()).get(0);
        assertEquals(original.origem(), preservado.origem());
        assertEquals(original.detalhes(), preservado.detalhes());
        assertEquals(original.momento(), preservado.momento());
        // A bolsa nunca e excluida pela aplicacao; no banco, a chave estrangeira do historico tambem impede.
        assertThrows(DataAccessException.class, () -> jdbc.update("delete from bolsa_hemocomponente where id=?", b.id()));
    }

    @Test void duasRequisicoesConcorrentesNaoEntregamAMesmaBolsa() throws Exception {
        var b = cadastrar(); Long r1 = requisicao(), r2 = requisicao();
        var barreira = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> resultados = new ArrayList<>();
            for (Long id : List.of(r1,r2)) resultados.add(pool.submit(() -> {
                barreira.await();
                try { atendimento.registrarEntrega(id,b.id()); return true; }
                catch (RegraDeNegocioViolada erro) { // traduzida para HTTP 409 pela apresentacao
                    assertNotNull(erro.getMessage()); return false;
                }
            }));
            barreira.countDown();
            int sucessos = 0; for (var f : resultados) if (f.get(20,TimeUnit.SECONDS)) sucessos++;
            assertEquals(1,sucessos);
            assertEquals(2,historico.historico(b.id()).size());
        } finally { pool.shutdownNow(); }
    }

    @Test void confirmacoesConcorrentesRegistramUmUnicoRecebimento() throws Exception {
        var b = cadastrar(); Long r = requisicao();
        var entrega = atendimento.registrarEntrega(r,b.id());
        Long hospitalId = requisicaoRepository.findById(r).orElseThrow().getHospital().getId();
        var barreira = new CountDownLatch(1); ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> confirmar = () -> {barreira.await();try {
                atendimento.receber(r,entrega.id(),hospitalId,CondicaoRecebimento.INTEGRA,"");return true;
            } catch (RegraDeNegocioViolada erro) { // traduzida para HTTP 409 pela apresentacao
                assertNotNull(erro.getMessage());return false;
            }};
            var a = pool.submit(confirmar);var c = pool.submit(confirmar);barreira.countDown();
            assertNotEquals(a.get(20,TimeUnit.SECONDS),c.get(20,TimeUnit.SECONDS));
            assertEquals(3,historico.historico(b.id()).size());
        } finally {pool.shutdownNow();}
    }

    @Test void migraCheckLegadoEmSchemaIsoladoSemApagarBolsa() throws Exception {
        String schema = "e04_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.execute("create schema " + schema);
        String baseUrl = System.getenv("HEMOCHAIN_TEST_DB_URL");
        var ds = new org.springframework.jdbc.datasource.DriverManagerDataSource(
                baseUrl + (baseUrl.contains("?") ? "&" : "?") + "currentSchema=" + schema,
                System.getenv("HEMOCHAIN_TEST_DB_USER"),System.getenv("HEMOCHAIN_TEST_DB_PASSWORD"));
        var isolado = new JdbcTemplate(ds);
        try {
            isolado.execute("create table bolsa_hemocomponente(id bigint primary key, status varchar(40) check (status in ('DISPONIVEL','DESCARTADO')))");
            isolado.execute("create table evento_bolsa(id bigint primary key)");
            isolado.update("insert into bolsa_hemocomponente values (1,'DISPONIVEL')");
            var migracao = new ProtecaoHistoricoPostgres(ds);
            migracao.afterPropertiesSet();migracao.afterPropertiesSet();
            isolado.update("update bolsa_hemocomponente set status='ENTREGUE' where id=1");
            assertEquals("ENTREGUE",isolado.queryForObject("select status from bolsa_hemocomponente where id=1",String.class));
            assertThrows(DataAccessException.class, () -> isolado.update("update bolsa_hemocomponente set status='INVALIDO' where id=1"));
        } finally {
            // Schema exclusivo criado por este teste; nenhuma tabela da aplicacao e removida.
            jdbc.execute("drop schema " + schema + " cascade");
        }
    }
}
