package com.harliton.refeicoes_api.repository;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.harliton.refeicoes_api.model.ChatMensagem;
public interface ChatMensagemRepository extends JpaRepository<ChatMensagem,Long> {
 Optional<ChatMensagem> findByRemetenteIdAndClienteId(Long remetente,UUID cliente);
 Optional<ChatMensagem> findFirstByConversaIdOrderByIdDesc(Long conversa);
 Optional<ChatMensagem> findByIdAndConversaId(Long id,Long conversa);
 @Query("select m from ChatMensagem m where m.conversaId=:conversa and (:antes is null or m.id<:antes) order by m.id desc")
 List<ChatMensagem> historico(@Param("conversa") Long conversa,@Param("antes") Long antes,Pageable pagina);
 @Query("select count(m) from ChatMensagem m where m.conversaId=:conversa and m.remetenteId<>:usuario and m.id>:ultima")
 long naoLidas(@Param("conversa") Long conversa,@Param("usuario") Long usuario,@Param("ultima") long ultima);
 @Query(value="SELECT count(*) FROM chat_mensagem m JOIN chat_conversa c ON c.id=m.conversa_id WHERE m.remetente_id<>:usuario AND ((c.usuario_a_id=:usuario AND m.id>c.ultima_lida_a) OR (c.usuario_b_id=:usuario AND m.id>c.ultima_lida_b))",nativeQuery=true)
 long totalNaoLidas(@Param("usuario") Long usuario);
}
