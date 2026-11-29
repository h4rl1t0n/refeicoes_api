package com.harliton.refeicoes_api.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.harliton.refeicoes_api.model.SessaoUsuario;
public interface SessaoUsuarioRepository extends JpaRepository<SessaoUsuario,Long> {
 Optional<SessaoUsuario> findByTokenHash(String hash);
 void deleteByTokenHash(String hash);
}
