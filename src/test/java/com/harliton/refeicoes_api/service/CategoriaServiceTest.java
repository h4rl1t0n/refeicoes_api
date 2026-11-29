package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import com.harliton.refeicoes_api.dto.CategoriaUpdateDTO;
import com.harliton.refeicoes_api.exception.ResourceNotFoundException;
import com.harliton.refeicoes_api.model.Categoria;
import com.harliton.refeicoes_api.model.Receita;
import com.harliton.refeicoes_api.repository.CategoriaRepository;

class CategoriaServiceTest {
     private Categoria existente;
     private int gravacoes;
     private final CategoriaRepository repository = (CategoriaRepository) Proxy.newProxyInstance(
               CategoriaRepository.class.getClassLoader(), new Class<?>[]{CategoriaRepository.class},
               (proxy, method, args) -> {
                    if (method.getName().equals("findById")) return Optional.ofNullable(existente);
                    if (method.getName().equals("save")) {
                         gravacoes++;
                         assertSame(existente, args[0]);
                         return args[0];
                    }
                    throw new UnsupportedOperationException(method.getName());
               });
     private final CategoriaService service = new CategoriaService(repository, null);

     @Test
     void atualizaCategoriaPreservandoReceitas() {
          existente = new Categoria();
          existente.setId(1L);
          Receita receita = new Receita();
          receita.setCategoria(existente);
          existente.getReceitas().add(receita);

          var resultado = service.updateCategoria(1L, dados());

          assertEquals(1L, resultado.getId());
          assertEquals("Massas", resultado.getTitulo());
          assertEquals("Receitas de massas", resultado.getDescricao());
          assertEquals("https://example.com/imagem.jpg", resultado.getImagemUrl());
          assertEquals(1, existente.getReceitas().size());
          assertSame(receita, existente.getReceitas().get(0));
          assertSame(existente, receita.getCategoria());
          assertEquals(1, gravacoes);
     }

     @Test
     void categoriaInexistenteNaoSalva() {
          assertThrows(ResourceNotFoundException.class, () -> service.updateCategoria(99L, dados()));
          assertEquals(0, gravacoes);
     }

     private CategoriaUpdateDTO dados() {
          CategoriaUpdateDTO dto = new CategoriaUpdateDTO();
          dto.setTitulo(" Massas ");
          dto.setDescricao(" Receitas de massas ");
          dto.setImagemUrl("https://example.com/imagem.jpg");
          return dto;
     }
}