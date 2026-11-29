package com.harliton.refeicoes_api.repository;
import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.harliton.refeicoes_api.model.ChatConversa;
public interface ChatConversaRepository extends JpaRepository<ChatConversa,Long> {
 @Query(value="SELECT EXISTS (SELECT 1 FROM chat_conversa WHERE id=:id AND ((usuario_a_id=:usuario AND NOT silenciada_a) OR (usuario_b_id=:usuario AND NOT silenciada_b)))",nativeQuery=true)
 boolean permitePush(@Param("id") Long id,@Param("usuario") Long usuario);
 Optional<ChatConversa> findByUsuarioAIdAndUsuarioBId(Long a,Long b);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from ChatConversa c where c.id=:id")
 Optional<ChatConversa> bloquear(@Param("id") Long id);
 @Query("select c from ChatConversa c where c.usuarioAId=:usuario or c.usuarioBId=:usuario order by c.atualizadoEm desc,c.id desc")
 List<ChatConversa> listar(@Param("usuario") Long usuario,Pageable pagina);
}
