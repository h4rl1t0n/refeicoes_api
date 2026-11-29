package com.harliton.refeicoes_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.harliton.refeicoes_api.dto.ItemDTO;
import com.harliton.refeicoes_api.dto.ReceitaUpdateDTO;
import com.harliton.refeicoes_api.dto.PassosOrdemDTO;
import com.harliton.refeicoes_api.dto.ItemResponseDTO;
import jakarta.validation.Valid;
import com.harliton.refeicoes_api.dto.ReceitaCreateDTO;
import com.harliton.refeicoes_api.dto.ReceitaDTO;
import com.harliton.refeicoes_api.service.ReceitaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Receitas", description = "Operações relacionadas às receitas")
public class ReceitaController {

     private final ReceitaService receitaService;

     // Recebe ReceitaCreateDTO
     @PostMapping("/categorias/{categoriaId}/receitas")
     public ResponseEntity<ReceitaDTO> criarReceita(
               @PathVariable Long categoriaId,
               @Valid @RequestBody ReceitaCreateDTO receitaDTO) {
          ReceitaDTO novaReceita = receitaService.createReceita(categoriaId, receitaDTO);
          return new ResponseEntity<>(novaReceita, HttpStatus.CREATED);
     }

     // Retorna List<ReceitaDTO>
     @GetMapping("/categorias/{categoriaId}/receitas")
     public List<ReceitaDTO> listarReceitasDaCategoria(@PathVariable Long categoriaId) {
          return receitaService.getReceitasByCategoria(categoriaId);
     }

     // Retorna ReceitaDTO
     @GetMapping("/receitas/{id}")
     public ReceitaDTO buscarReceita(@PathVariable Long id) {
          return receitaService.getReceitaById(id);
     }

     @PutMapping("/receitas/{id}")
     public ReceitaDTO editarReceita(@PathVariable Long id, @Valid @RequestBody ReceitaUpdateDTO dto) {
          return receitaService.updateReceita(id, dto);
     }

     @PutMapping("/receitas/{id}/passos/ordem")
     public List<ItemResponseDTO> reordenarPassos(@PathVariable Long id, @Valid @RequestBody PassosOrdemDTO dto) {
          return receitaService.reordenarPassos(id, dto.ids());
     }

     @GetMapping("/receitas")
     public List<ReceitaDTO> listarReceitas() { return receitaService.getAllReceitas(); }

     @GetMapping("/receitas/favoritas")
     public List<ReceitaDTO> listarFavoritas() { return receitaService.getFavoritas(); }

     @PutMapping("/receitas/{id}/favorito")
     public ReceitaDTO favorito(@PathVariable Long id, @Valid @RequestBody com.harliton.refeicoes_api.dto.FavoritoDTO dto) {
          return receitaService.setFavorito(id, dto.favorito());
     }

     @DeleteMapping("/receitas/{id}")
     @ResponseStatus(HttpStatus.NO_CONTENT)
     public void deletarReceita(@PathVariable Long id) {
          receitaService.deleteReceita(id);
     }

     // Dentro da classe ReceitaController...

     // --- ENDPOINTS PARA GERENCIAR ITENS DA RECEITA ---

     // ANTES: public ReceitaDTO adicionarIngrediente(...)
     @PostMapping("/receitas/{id}/ingredientes")
     public List<ItemResponseDTO> adicionarIngrediente(
               @PathVariable Long id,
               @Valid @RequestBody ItemDTO itemDTO) {

          return receitaService.addIngrediente(id, itemDTO);
     }

     // ANTES: public ReceitaDTO adicionarPasso(...)
     @PostMapping("/receitas/{id}/passos")
     public List<ItemResponseDTO> adicionarPasso(
               @PathVariable Long id,
               @Valid @RequestBody ItemDTO itemDTO) {

          return receitaService.addPasso(id, itemDTO);
     }

     // ANTES: public ReceitaDTO removerIngrediente(...)
     @DeleteMapping("/receitas/{id}/ingredientes/{itemId}")
     public List<ItemResponseDTO> removerIngrediente(
               @PathVariable Long id,
               @PathVariable Long itemId) {

          return receitaService.removeIngrediente(id, itemId);
     }

     // ANTES: public ReceitaDTO removerPasso(...)
     @DeleteMapping("/receitas/{id}/passos/{itemId}")
     public List<ItemResponseDTO> removerPasso(
               @PathVariable Long id,
               @PathVariable Long itemId) {

          return receitaService.removePasso(id, itemId);
     }

     // ANTES: public ReceitaDTO atualizarIngrediente(...)
     @PutMapping("/receitas/{id}/ingredientes/{itemId}")
     public List<ItemResponseDTO> atualizarIngrediente(
               @PathVariable Long id,
               @PathVariable Long itemId,
               @Valid @RequestBody ItemDTO itemDTO) {

          return receitaService.updateIngrediente(id, itemId, itemDTO);
     }

     // ANTES: public ReceitaDTO atualizarPasso(...)
     @PutMapping("/receitas/{id}/passos/{itemId}")
     public List<ItemResponseDTO> atualizarPasso(
               @PathVariable Long id,
               @PathVariable Long itemId,
               @Valid @RequestBody ItemDTO itemDTO) {

          return receitaService.updatePasso(id, itemId, itemDTO);
     }

     @GetMapping("/receitas/{id}/ingredientes")
     public List<ItemResponseDTO> listarIngredientes(@PathVariable Long id) {
          return receitaService.getIngredientes(id);
     }

     // Endpoint para LISTAR todos os passos de UMA receita
     @GetMapping("/receitas/{id}/passos")
     public List<ItemResponseDTO> listarPassos(@PathVariable Long id) {
          return receitaService.getPassos(id);
     }
}