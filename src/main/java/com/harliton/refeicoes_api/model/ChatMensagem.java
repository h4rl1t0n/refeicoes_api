package com.harliton.refeicoes_api.model;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="chat_mensagem",uniqueConstraints=@UniqueConstraint(columnNames={"remetente_id","cliente_id"})) @Getter @Setter
public class ChatMensagem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long conversaId;
 @Column(nullable=false) private Long remetenteId;
 @Column(nullable=false) private UUID clienteId;
 @Column(nullable=false,length=16) private String tipo;
 @Column(length=4000) private String texto;
 private Long receitaId;
 @Column(length=255) private String receitaTitulo;
 @Column(columnDefinition="TEXT") private String receitaImagemUrl;
 @Column(nullable=false) private Instant criadaEm;
 @Column(name="foto_nome",length=40) private String fotoNome;
 @Column(name="resposta_id") private Long respostaId;
}
