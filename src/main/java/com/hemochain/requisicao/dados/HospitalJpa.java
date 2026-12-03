package com.hemochain.requisicao.dados;

import jakarta.persistence.*;

/** Modelo de persistencia do hospital (tabela preexistente hospital). */
@Entity
@Table(name = "hospital")
public class HospitalJpa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String cnpj;
    private String telefone;

    protected HospitalJpa() {
    }

    HospitalJpa(String nome, String cnpj, String telefone) {
        this.nome = nome;
        this.cnpj = cnpj;
        this.telefone = telefone;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getCnpj() { return cnpj; }
    public String getTelefone() { return telefone; }
}
