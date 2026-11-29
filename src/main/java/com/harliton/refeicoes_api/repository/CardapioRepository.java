package com.harliton.refeicoes_api.repository;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import com.harliton.refeicoes_api.model.CardapioItem;
public interface CardapioRepository extends JpaRepository<CardapioItem,Long> {
 List<CardapioItem> findByUsuarioIdAndDiaBetweenOrderByDiaAscRefeicaoAsc(Long usuario,LocalDate inicio,LocalDate fim);
 Optional<CardapioItem> findByUsuarioIdAndDiaAndRefeicao(Long usuario,LocalDate dia,String refeicao);
 Optional<CardapioItem> findByIdAndUsuarioId(Long id,Long usuario);
}
