package com.harliton.refeicoes_api.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.harliton.refeicoes_api.model.SessaoUsuario;
public interface SessaoUsuarioRepository extends JpaRepository<SessaoUsuario,Long> {
 Optional<SessaoUsuario> findByTokenHash(String hash);
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select s from SessaoUsuario s where s.tokenHash = :hash")
 Optional<SessaoUsuario> bloquearPorHash(@org.springframework.data.repository.query.Param("hash") String hash);
 void deleteByTokenHash(String hash);
}
