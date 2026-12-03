package com.hemochain.alocacao.apresentacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.LocalDate;
import java.time.Clock;
import java.util.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hemochain.estoque.apresentacao.VerificacaoValidadeAgendada;
import com.hemochain.expedicao.apresentacao.VerificacaoRecebimentoAgendada;
import com.hemochain.compartilhado.dominio.*;
import com.hemochain.estoque.negocio.aplicacao.RepositorioDeBolsas;
import com.hemochain.estoque.negocio.dominio.*;
import com.hemochain.requisicao.negocio.aplicacao.*;
import com.hemochain.requisicao.negocio.dominio.*;

@SpringBootTest(properties = {
    "spring.datasource.url=${HEMOCHAIN_AED_TEST_DB_URL:jdbc:h2:mem:aed-u2-http;DB_CLOSE_DELAY=-1}",
    "spring.jpa.show-sql=false"})
@AutoConfigureMockMvc
@Transactional
class DemonstracaoAedAceitacaoTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RepositorioDeBolsas bolsas;
    @Autowired HospitalService hospitais;
    @Autowired RequisicaoService requisicoes;
    @Autowired Clock relogio;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    // Isola a demonstracao dos agendamentos que legitimamente escrevem no estoque.
    @MockBean VerificacaoValidadeAgendada validadeAgendada;
    @MockBean VerificacaoRecebimentoAgendada recebimentoAgendado;

    Bolsa bolsa(String codigo, TipoSanguineo tipo, int dias, StatusBolsa status) {
        LocalDate vencimento = LocalDate.now(relogio).plusDays(dias);
        // Fixture valida para o agregado: coleta anterior ao vencimento, inclusive nas vencidas.
        return bolsas.salvar(Bolsa.reconstituir(null, new CodigoBolsa(codigo),
                TipoComponente.CONCENTRADO_HEMACIAS, tipo, new VolumeMl(450),
                new Validade(vencimento.minusDays(35), vencimento), status, null));
    }
    FichaDaRequisicao pedido(int quantidade) {
        var h = hospitais.cadastrar(new DadosDoHospital("Hospital sintetico AED", "SINTETICO", "0000"));
        return requisicoes.cadastrar(new NovaRequisicao(h.id(), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.A_NEGATIVO, quantidade, UrgenciaRequisicao.ROTINA, LocalDate.now(relogio).plusDays(1)));
    }
    Map<String,Object> destino(long id, double x, double y) {
        return Map.of("requisicaoId",id,"x",x,"y",y);
    }
    Map<String,Object> retrato() {
        Map<String,Object> r = new LinkedHashMap<>();
        for (String tabela : List.of("bolsa_hemocomponente","requisicao_hospitalar","entrega_hospitalar","evento_bolsa","alerta_validade"))
            r.put(tabela,jdbc.queryForList("select * from " + tabela + " order by id"));
        return r;
    }

    @Test void fluxoHttpUsaEstoqueRealSemGravarERecomecaNaProximaExecucao() throws Exception {
        var posterior=bolsa("AED-POSTERIOR",TipoSanguineo.O_NEGATIVO,5,StatusBolsa.DISPONIVEL);
        var primeira=bolsa("AED-PRIMEIRA",TipoSanguineo.A_NEGATIVO,2,StatusBolsa.DISPONIVEL);
        var segunda=bolsa("AED-SEGUNDA",TipoSanguineo.O_NEGATIVO,2,StatusBolsa.DISPONIVEL);
        bolsa("AED-VENCIDA",TipoSanguineo.O_NEGATIVO,-1,StatusBolsa.DISPONIVEL);
        bolsa("AED-HOJE",TipoSanguineo.O_NEGATIVO,0,StatusBolsa.DISPONIVEL);
        bolsa("AED-BLOQUEADA",TipoSanguineo.O_NEGATIVO,1,StatusBolsa.BLOQUEADA);
        bolsa("AED-INCOMPATIVEL",TipoSanguineo.B_NEGATIVO,1,StatusBolsa.DISPONIVEL);
        var a=pedido(1); var b=pedido(1); var c=pedido(1);
        em.flush(); em.clear();
        var antes=retrato();
        byte[] corpo=json.writeValueAsBytes(Map.of("pedidos",List.of(destino(a.id(),1,0),destino(b.id(),3,0),destino(c.id(),0,2))));
        String primeiraResposta=null;
        for (int rodada=0; rodada<2; rodada++) {
            String resposta=mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO")
                    .contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            var resultado=json.readTree(resposta);
            assertEquals("TEMPORARIA_SEM_GRAVACAO",resultado.get("escopo").asText());
            var atendimentos=resultado.get("atendimentos");
            assertEquals(primeira.id().longValue(),atendimentos.get(0).get("bolsas").get(0).get("id").asLong());
            assertEquals(segunda.id().longValue(),atendimentos.get(1).get("bolsas").get(0).get("id").asLong());
            assertEquals(posterior.id().longValue(),atendimentos.get(2).get("bolsas").get(0).get("id").asLong());
            assertEquals(7,atendimentos.get(0).get("consultasHash").asInt());
            assertEquals(3+Math.sqrt(13),resultado.get("rota").get("distanciaTotal").asDouble(),1e-9);
            if (primeiraResposta==null) primeiraResposta=resposta; else assertEquals(primeiraResposta,resposta);
            em.flush(); em.clear();
            assertEquals(antes,retrato(),"Demonstracao nao pode gravar nem descartar a bolsa vencida.");
        }
    }

    @Test void insuficienciaNaoCriaEntregaNemRotaFicticia() throws Exception {
        var r=pedido(1);
        var antes=retrato();
        var resposta=mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.id(),1,0))))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var resultado=json.readTree(resposta);
        assertFalse(resultado.get("atendimentos").get(0).get("atendido").asBoolean());
        assertEquals(1,resultado.get("rota").get("pontos").size());
        assertEquals(antes,retrato());
    }

    @Test void validaPerfilCorpoPedidoComponenteEStatus() throws Exception {
        for (String perfil : List.of("","HOSPITAL_SOLICITANTE","OPERADOR_LOGISTICA"))
            mvc.perform(post("/aed/demonstrar").header("X-Perfil",perfil).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"pedidos\":[{\"requisicaoId\":1,\"x\":0,\"y\":0}]}"))
                    .andExpect(status().isForbidden());
        for (String corpo : List.of("{}","{\"pedidos\":[]}","{\"pedidos\":[null]}",
                "{\"pedidos\":[{\"requisicaoId\":1,\"x\":0}]}"))
            mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO")
                    .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isBadRequest());
        var r=pedido(1);
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.id(),1000001,0)))))).andExpect(status().isBadRequest());
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.id(),1,0),destino(r.id(),1,0)))))).andExpect(status().isBadRequest());
        jdbc.update("update requisicao_hospitalar set tipo_componente = ? where id = ?", "PLASMA", r.id()); em.clear();
        byte[] corpo=json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.id(),1,0))));
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isBadRequest());
        jdbc.update("update requisicao_hospitalar set tipo_componente = ?, status = ? where id = ?", "CONCENTRADO_HEMACIAS", "ENTREGUE", r.id()); em.clear();
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isConflict());
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pedidos\":[{\"requisicaoId\":9223372036854775807,\"x\":0,\"y\":0}]}"))
                .andExpect(status().isNotFound());
    }
}
