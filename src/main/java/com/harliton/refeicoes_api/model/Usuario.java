package com.harliton.refeicoes_api.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="usuario") @Getter @Setter
public class Usuario {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=100) private String nome;
 @Column(nullable=false,unique=true,length=254) private String email;
 @Column(columnDefinition="TEXT") private String fotoUrl;
 @Column(nullable=false,length=512) private String senhaHash;
}
