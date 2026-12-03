package com.hemochain.requisicao.dados;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import com.hemochain.requisicao.negocio.aplicacao.RepositorioDeHospitais;
import com.hemochain.requisicao.negocio.dominio.Hospital;

/** Adaptador JPA da porta RepositorioDeHospitais. */
@Repository
class RepositorioDeHospitaisJpa implements RepositorioDeHospitais {
    private final HospitalJpaRepository hospitais;

    RepositorioDeHospitaisJpa(HospitalJpaRepository hospitais) {
        this.hospitais = hospitais;
    }

    @Override
    public Hospital salvar(Hospital hospital) {
        return hospital(hospitais.save(new HospitalJpa(hospital.nome(), hospital.cnpj(), hospital.telefone())));
    }

    @Override
    public Optional<Hospital> buscar(Long id) {
        return hospitais.findById(id).map(RepositorioDeHospitaisJpa::hospital);
    }

    @Override
    public List<Hospital> listarTodos() {
        return hospitais.findAll().stream().map(RepositorioDeHospitaisJpa::hospital).toList();
    }

    private static Hospital hospital(HospitalJpa j) {
        return new Hospital(j.getId(), j.getNome(), j.getCnpj(), j.getTelefone());
    }
}
