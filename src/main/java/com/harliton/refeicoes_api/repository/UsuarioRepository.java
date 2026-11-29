package com.harliton.refeicoes_api.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.harliton.refeicoes_api.model.Usuario;
public interface UsuarioRepository extends JpaRepository<Usuario,Long> {
 Optional<Usuario> findByEmail(String email);
 java.util.List<Usuario> findByIdNotAndNomeContainingIgnoreCaseOrderByNomeAscIdAsc(Long id,String nome,org.springframework.data.domain.Pageable pagina);
 @org.springframework.data.jpa.repository.Query(value="SELECT id FROM usuario WHERE id=:id FOR UPDATE",nativeQuery=true)
 Long bloquear(@org.springframework.data.repository.query.Param("id") Long id);
 boolean existsByEmail(String email);
}
