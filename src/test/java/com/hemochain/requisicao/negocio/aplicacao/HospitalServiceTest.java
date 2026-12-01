package com.hemochain.requisicao.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;


@SpringBootTest
@Transactional
class HospitalServiceTest {

    @Autowired
    private HospitalService hospitalService;

    @Test
    void cadastrarHospitalComSucesso() {
        FichaDoHospital salvo = hospitalService.cadastrar(new DadosDoHospital("Hospital Central", "12.345.678/0001-00", "8130001111"));

        assertNotNull(salvo.id());
        assertEquals("Hospital Central", salvo.nome());
    }

    @Test
    void listarTodosRetornaHospitaisCadastrados() {
        hospitalService.cadastrar(new DadosDoHospital("Hospital A", "111", "111"));
        hospitalService.cadastrar(new DadosDoHospital("Hospital B", "222", "222"));

        assertTrue(hospitalService.listarTodos().size() >= 2);
    }
}
