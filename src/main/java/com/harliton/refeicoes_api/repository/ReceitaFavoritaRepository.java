package com.harliton.refeicoes_api.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.harliton.refeicoes_api.model.ReceitaFavorita;
public interface ReceitaFavoritaRepository extends JpaRepository<ReceitaFavorita,Long> {
 boolean existsByUsuarioIdAndReceitaId(Long usuarioId,Long receitaId);
 List<ReceitaFavorita> findByUsuarioIdOrderByReceitaTituloAsc(Long usuarioId);
 void deleteByUsuarioIdAndReceitaId(Long usuarioId,Long receitaId);
 void deleteByReceitaId(Long receitaId);
}
