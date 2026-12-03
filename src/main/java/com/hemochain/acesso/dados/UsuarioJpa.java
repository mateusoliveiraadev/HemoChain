package com.hemochain.acesso.dados;

import jakarta.persistence.*;
import com.hemochain.acesso.negocio.dominio.PerfilUsuario;

/** Modelo de persistencia do usuario (tabela preexistente usuario). */
@Entity
@Table(name = "usuario")
public class UsuarioJpa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String email;
    private String senha;
    @Enumerated(EnumType.STRING)
    private PerfilUsuario perfil;

    protected UsuarioJpa() {
    }

    UsuarioJpa(String nome, String email, String senha, PerfilUsuario perfil) {
        this.nome = nome;
        this.email = email;
        this.senha = senha;
        this.perfil = perfil;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public PerfilUsuario getPerfil() { return perfil; }
}
