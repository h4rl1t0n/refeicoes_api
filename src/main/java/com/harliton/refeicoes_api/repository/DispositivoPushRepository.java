package com.harliton.refeicoes_api.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import com.harliton.refeicoes_api.model.DispositivoPush;

public interface DispositivoPushRepository extends JpaRepository<DispositivoPush, Long> {
    @Modifying
    @Query(value = """
        INSERT INTO dispositivo_push (usuario_id, sessao_hash, token_hash, token, tipo_alvo, atualizado_em)
        VALUES (:usuario, :sessao, :hash, :token, :tipo, :agora)
        ON CONFLICT (token_hash) DO UPDATE SET usuario_id = EXCLUDED.usuario_id,
          sessao_hash = EXCLUDED.sessao_hash, token = EXCLUDED.token, tipo_alvo = EXCLUDED.tipo_alvo,
          atualizado_em = EXCLUDED.atualizado_em
        """, nativeQuery = true)
    void registrar(@Param("usuario") Long usuario, @Param("sessao") String sessao,
        @Param("hash") String hash, @Param("token") String token, @Param("tipo") String tipo, @Param("agora") Instant agora);

    @Modifying
    @Query("delete from DispositivoPush d where d.sessaoHash = :sessao and d.tokenHash <> :hash")
    void removerAnteriores(@Param("sessao") String sessao, @Param("hash") String hash);

    @Modifying
    @Query("delete from DispositivoPush d where d.usuarioId = :usuario and d.sessaoHash = :sessao")
    void remover(@Param("usuario") Long usuario, @Param("sessao") String sessao);

    @Query(value = """
        SELECT d.* FROM dispositivo_push d JOIN sessao_usuario s ON s.token_hash = d.sessao_hash
        WHERE d.usuario_id = :usuario AND s.usuario_id = d.usuario_id AND s.expira_em > :agora
        ORDER BY d.id
        """, nativeQuery = true)
    List<DispositivoPush> ativos(@Param("usuario") Long usuario, @Param("agora") Instant agora);

    @Modifying @Transactional
    @Query("delete from DispositivoPush d where d.id = :id and d.atualizadoEm = :versao")
    void removerInvalido(@Param("id") Long id, @Param("versao") Instant versao);

    @Query(value = """
        SELECT EXISTS (SELECT 1 FROM dispositivo_push d JOIN sessao_usuario s ON s.token_hash=d.sessao_hash
        WHERE d.id=:id AND d.usuario_id=:usuario AND d.atualizado_em=:versao
          AND s.usuario_id=d.usuario_id AND s.expira_em > :agora)
        """, nativeQuery = true)
    boolean aindaAtivo(@Param("id") Long id, @Param("usuario") Long usuario,
        @Param("versao") Instant versao, @Param("agora") Instant agora);
}
