package com.harliton.refeicoes_api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.harliton.refeicoes_api.model.Receita;

public interface ReceitaRepository extends JpaRepository<Receita, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select r from Receita r where r.id = :id")
    java.util.Optional<Receita> findForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    List<Receita> findAllByOrderByTituloAsc();

    // Busca todas as receitas que pertencem a um ID de categoria
    List<Receita> findByCategoriaId(Long categoriaId);
}
