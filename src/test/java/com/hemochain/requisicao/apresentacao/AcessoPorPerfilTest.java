package com.hemochain.requisicao.apresentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.hemochain.requisicao.negocio.aplicacao.DadosDoHospital;
import com.hemochain.requisicao.negocio.aplicacao.FichaDoHospital;
import com.hemochain.requisicao.dados.HospitalJpaRepository;
import com.hemochain.requisicao.dados.HospitalJpa;
import com.hemochain.requisicao.negocio.aplicacao.HospitalService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AcessoPorPerfilTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HospitalService hospitalService;

    @Autowired
    private HospitalJpaRepository hospitalRepository;

    @Test
    void operadorLogisticaNaoAcessaHospitais() throws Exception {
        mockMvc.perform(get("/hospitais").header("X-Perfil", "OPERADOR_LOGISTICA"))
                .andExpect(status().isForbidden());
    }

    @Test
    void semPerfilInformadoNaoAcessaRequisicoes() throws Exception {
        mockMvc.perform(get("/requisicoes"))
                .andExpect(status().isForbidden());
    }

    @Test
    void hospitalSolicitanteAcessaRequisicoes() throws Exception {
        mockMvc.perform(get("/requisicoes").header("X-Perfil", "HOSPITAL_SOLICITANTE").header("X-Hospital-Id", "1"))
                .andExpect(status().isOk());
    }

    @Test
    void gestorPodeVisualizarMasNaoCriarRequisicao() throws Exception {
        FichaDoHospital hospital = hospitalService.cadastrar(new DadosDoHospital("Hospital Teste", "1", "1"));

        mockMvc.perform(get("/requisicoes").header("X-Perfil", "GESTOR_HEMOCENTRO"))
                .andExpect(status().isOk());

        // Corpo valido de proposito: queremos provar que e o perfil (nao a validacao dos campos)
        // quem barra a escrita para o Gestor de Hemocentro.
        String corpoValido = "{\"hospitalId\": " + hospital.id() + ", \"tipoComponente\": \"PLASMA\","
                + " \"tipoSanguineo\": \"A_POSITIVO\", \"quantidade\": 1, \"urgencia\": \"ROTINA\","
                + " \"prazoLimite\": \"2030-01-01\"}";

        mockMvc.perform(post("/requisicoes")
                        .header("X-Perfil", "GESTOR_HEMOCENTRO")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoValido))
                .andExpect(status().isForbidden());
    }

    @Test
    void enviarIdManualNoCadastroDeHospitalNaoSobrescreveExistente() throws Exception {
        FichaDoHospital original = hospitalService.cadastrar(new DadosDoHospital("Hospital Original", "111", "111"));

        mockMvc.perform(post("/hospitais")
                        .header("X-Perfil", "HOSPITAL_SOLICITANTE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\": " + original.id()
                                + ", \"nome\": \"Hospital Falsificado\", \"cnpj\": \"x\", \"telefone\": \"x\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Hospital Falsificado"));

        HospitalJpa aindaOriginal = hospitalRepository.findById(original.id()).orElseThrow();
        assertEquals("Hospital Original", aindaOriginal.getNome());
        assertTrue(hospitalRepository.count() >= 2);
    }
}
