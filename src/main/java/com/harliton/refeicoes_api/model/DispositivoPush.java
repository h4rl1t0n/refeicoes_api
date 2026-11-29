package com.harliton.refeicoes_api.model;

import java.time.Instant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "dispositivo_push") @Getter @Setter
public class DispositivoPush {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "usuario_id", nullable = false) private Long usuarioId;
    @Column(name = "sessao_hash", nullable = false, unique = true, length = 64) private String sessaoHash;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64) private String tokenHash;
    @Column(name = "token", nullable = false, length = 4096) private String token;
    @Column(name = "tipo_alvo", nullable = false, length = 16) private String tipoAlvo = "TOKEN";
    @Column(name = "atualizado_em", nullable = false) private Instant atualizadoEm;
}
