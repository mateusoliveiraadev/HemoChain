package com.hemochain.requisicao.negocio.aplicacao;

import java.util.List;
import org.springframework.stereotype.Service;
import com.hemochain.requisicao.negocio.dominio.Hospital;

/** Cadastro de hospitais solicitantes. */
@Service
public class HospitalService {
    private final RepositorioDeHospitais hospitais;

    public HospitalService(RepositorioDeHospitais hospitais) {
        this.hospitais = hospitais;
    }

    public FichaDoHospital cadastrar(DadosDoHospital dados) {
        return FichaDoHospital.de(hospitais.salvar(Hospital.cadastrar(dados.nome(), dados.cnpj(), dados.telefone())));
    }

    public List<FichaDoHospital> listarTodos() {
        return hospitais.listarTodos().stream().map(FichaDoHospital::de).toList();
    }
}
