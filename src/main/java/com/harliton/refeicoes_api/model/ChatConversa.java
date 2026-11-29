package com.harliton.refeicoes_api.model;
import java.time.Instant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="chat_conversa",uniqueConstraints=@UniqueConstraint(columnNames={"usuario_a_id","usuario_b_id"})) @Getter @Setter
public class ChatConversa {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="usuario_a_id",nullable=false) private Long usuarioAId;
 @Column(name="usuario_b_id",nullable=false) private Long usuarioBId;
 @Column(name="ultima_lida_a",nullable=false) private long ultimaLidaA;
 @Column(name="ultima_lida_b",nullable=false) private long ultimaLidaB;
 @Column(nullable=false) private Instant atualizadoEm;
 @Column(name="silenciada_a",nullable=false) private boolean silenciadaA;
 @Column(name="silenciada_b",nullable=false) private boolean silenciadaB;
}
