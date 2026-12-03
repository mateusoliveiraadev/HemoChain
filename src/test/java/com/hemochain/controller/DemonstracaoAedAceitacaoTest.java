package com.hemochain.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.time.LocalDate;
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
import com.hemochain.config.VerificacaoValidadeAgendada;
import com.hemochain.config.VerificacaoRecebimentoAgendada;
import com.hemochain.entity.*;
import com.hemochain.repository.*;

@SpringBootTest(properties = {
    "spring.datasource.url=${HEMOCHAIN_AED_TEST_DB_URL:jdbc:h2:mem:aed-u2-http;DB_CLOSE_DELAY=-1}",
    "spring.jpa.show-sql=false"})
@AutoConfigureMockMvc
@Transactional
class DemonstracaoAedAceitacaoTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired BolsaRepository bolsas;
    @Autowired HospitalRepository hospitais;
    @Autowired RequisicaoRepository requisicoes;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    // Isola a demonstracao dos agendamentos que legitimamente escrevem no estoque.
    @MockBean VerificacaoValidadeAgendada validadeAgendada;
    @MockBean VerificacaoRecebimentoAgendada recebimentoAgendado;

    BolsaHemocomponente bolsa(String codigo, TipoSanguineo tipo, int dias, StatusBolsa status) {
        BolsaHemocomponente b = new BolsaHemocomponente();
        b.setCodigo(codigo); b.setTipoComponente(TipoComponente.CONCENTRADO_HEMACIAS);
        b.setTipoSanguineo(tipo); b.setVolumeMl(450); b.setDataColeta(LocalDate.now());
        b.setValidade(LocalDate.now().plusDays(dias)); b.setStatus(status);
        return bolsas.saveAndFlush(b);
    }
    RequisicaoHospitalar pedido(int quantidade) {
        Hospital h = hospitais.saveAndFlush(new Hospital("Hospital sintetico AED", "SINTETICO", "0000"));
        RequisicaoHospitalar r = new RequisicaoHospitalar(h.getId(),TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.A_NEGATIVO,quantidade,UrgenciaRequisicao.ROTINA,LocalDate.now().plusDays(1));
        r.setHospital(h);
        return requisicoes.saveAndFlush(r);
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
        byte[] corpo=json.writeValueAsBytes(Map.of("pedidos",List.of(destino(a.getId(),1,0),destino(b.getId(),3,0),destino(c.getId(),0,2))));
        String primeiraResposta=null;
        for (int rodada=0; rodada<2; rodada++) {
            String resposta=mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO")
                    .contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            var resultado=json.readTree(resposta);
            assertEquals("TEMPORARIA_SEM_GRAVACAO",resultado.get("escopo").asText());
            var atendimentos=resultado.get("atendimentos");
            assertEquals(primeira.getId().longValue(),atendimentos.get(0).get("bolsas").get(0).get("id").asLong());
            assertEquals(segunda.getId().longValue(),atendimentos.get(1).get("bolsas").get(0).get("id").asLong());
            assertEquals(posterior.getId().longValue(),atendimentos.get(2).get("bolsas").get(0).get("id").asLong());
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
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.getId(),1,0))))))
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
                .content(json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.getId(),1000001,0)))))).andExpect(status().isBadRequest());
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.getId(),1,0),destino(r.getId(),1,0)))))).andExpect(status().isBadRequest());
        r.setTipoComponente(TipoComponente.PLASMA); requisicoes.saveAndFlush(r);
        byte[] corpo=json.writeValueAsBytes(Map.of("pedidos",List.of(destino(r.getId(),1,0))));
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isBadRequest());
        r.setTipoComponente(TipoComponente.CONCENTRADO_HEMACIAS); r.setStatus(StatusRequisicao.ENTREGUE); requisicoes.saveAndFlush(r);
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andExpect(status().isConflict());
        mvc.perform(post("/aed/demonstrar").header("X-Perfil","GESTOR_HEMOCENTRO").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pedidos\":[{\"requisicaoId\":9223372036854775807,\"x\":0,\"y\":0}]}"))
                .andExpect(status().isNotFound());
    }
}
