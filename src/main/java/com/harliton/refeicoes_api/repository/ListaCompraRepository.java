package com.harliton.refeicoes_api.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import com.harliton.refeicoes_api.model.ListaCompraItem;
public interface ListaCompraRepository extends JpaRepository<ListaCompraItem, Long> {
    List<ListaCompraItem> findByUsuarioIdOrderByCompradoAscIdAsc(Long usuarioId);
    @Query(value = "SELECT id FROM usuario WHERE id = :usuarioId FOR UPDATE", nativeQuery = true)
    Long bloquearLista(@org.springframework.data.repository.query.Param("usuarioId") Long usuarioId);
    void deleteByUsuarioIdAndCompradoTrue(Long usuarioId);
    java.util.Optional<ListaCompraItem> findByIdAndUsuarioId(Long id,Long usuarioId);
}
