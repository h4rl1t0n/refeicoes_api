package com.harliton.refeicoes_api.service;

import java.util.List;
import java.util.HashSet;
import java.util.Comparator;
import com.harliton.refeicoes_api.dto.ReceitaUpdateDTO;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.harliton.refeicoes_api.dto.CategoriaDTO;
import com.harliton.refeicoes_api.dto.ItemDTO;
import com.harliton.refeicoes_api.dto.ItemResponseDTO;
import com.harliton.refeicoes_api.dto.ReceitaCreateDTO;
import com.harliton.refeicoes_api.dto.ReceitaDTO;
import com.harliton.refeicoes_api.exception.ResourceNotFoundException;
import com.harliton.refeicoes_api.model.Categoria;
import com.harliton.refeicoes_api.model.Receita;
import com.harliton.refeicoes_api.model.Ingrediente;
import com.harliton.refeicoes_api.model.Passo;
import com.harliton.refeicoes_api.repository.CategoriaRepository;
import com.harliton.refeicoes_api.repository.ReceitaRepository;
import com.harliton.refeicoes_api.repository.ReceitaFavoritaRepository;

import lombok.RequiredArgsConstructor;

@org.springframework.transaction.annotation.Transactional
@Service
@RequiredArgsConstructor
public class ReceitaService {

     private final ReceitaRepository receitaRepository;
     private final CategoriaRepository categoriaRepository;
     private final ReceitaFavoritaRepository favoritas;
     private final com.harliton.refeicoes_api.security.UsuarioAtual usuario;


     public ReceitaDTO getReceitaById(Long id) {
          Receita receita = receitaRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Receita não encontrada com id: " + id));
          return convertToReceitaDTO(receita);
     }

     public List<ReceitaDTO> getReceitasByCategoria(Long categoriaId) {
          return receitaRepository.findByCategoriaId(categoriaId)
                    .stream()
                    .map(this::convertToReceitaDTO)
                    .collect(Collectors.toList());
     }

     // CORREÇÃO: Recebe o DTO de criação
     public ReceitaDTO createReceita(Long categoriaId, ReceitaCreateDTO dto) {
          // 1. Busca a Entidade Categoria
          Categoria categoria = categoriaRepository.findById(categoriaId)
                    .orElseThrow(
                              () -> new ResourceNotFoundException("Categoria não encontrada com id: " + categoriaId));

          // 2. Converte o DTO para Entidade Receita
          Receita receita = new Receita();
          receita.setTitulo(dto.getTitulo());
          receita.setDescricao(dto.getDescricao());
          receita.setImagemUrl(dto.getImagemUrl());
          receita.setTempoPreparo(dto.getTempoPreparo());
          receita.setPorcoes(dto.getPorcoes());
          receita.setDificuldade(dto.getDificuldade());
          if (dto.getIngredientes() != null) {
               for (String texto : dto.getIngredientes()) {
                    Ingrediente item = new Ingrediente();
                    item.setItem(texto);
                    item.setReceita(receita);
                    receita.getIngredientes().add(item);
               }
          }
          if (dto.getPassos() != null) {
               for (String texto : dto.getPassos()) {
                    Passo item = new Passo();
                    item.setItem(texto);
                    item.setReceita(receita);
                    item.setOrdem(receita.getPassos().size());
                    receita.getPassos().add(item);
               }
          }

          // 3. Linka a Categoria à Receita
          receita.setCategoria(categoria);

          // 4. Salva a nova Receita
          Receita receitaSalva = receitaRepository.save(receita);

          // 5. Retorna o DTO da receita criada
          return convertToReceitaDTO(receitaSalva);
     }

     public void deleteReceita(Long id) {
          if (!receitaRepository.existsById(id)) {
               throw new ResourceNotFoundException("Receita não encontrada com id: " + id);
          }
          favoritas.deleteByReceitaId(id);
          receitaRepository.deleteById(id);
     }

     // --- Métodos de Mapeamento ---

     private ReceitaDTO convertToReceitaDTO(Receita receita) {
          ReceitaDTO dto = new ReceitaDTO();
          dto.setId(receita.getId());
          dto.setTitulo(receita.getTitulo());
          dto.setDescricao(receita.getDescricao());
          dto.setImagemUrl(receita.getImagemUrl());
          dto.setTempoPreparo(receita.getTempoPreparo());
          dto.setPorcoes(receita.getPorcoes());
          dto.setFavorito(favoritas.existsByUsuarioIdAndReceitaId(usuario.id(), receita.getId()));
          dto.setDificuldade(receita.getDificuldade());
          dto.setIngredientes(mapIngredientes(receita));
          dto.setPassos(mapPassos(receita));

          // Mapeia a Categoria aninhada para seu DTO
          if (receita.getCategoria() != null) {
               CategoriaDTO catDto = new CategoriaDTO();
               catDto.setId(receita.getCategoria().getId());
               catDto.setTitulo(receita.getCategoria().getTitulo());
               catDto.setDescricao(receita.getCategoria().getDescricao());
               catDto.setImagemUrl(receita.getCategoria().getImagemUrl());
               dto.setCategoria(catDto);
          }
          return dto;
     }

     private List<ItemResponseDTO> mapIngredientes(Receita receita) {
          return receita.getIngredientes().stream()
                    .map(item -> new ItemResponseDTO(item.getId(), item.getItem(), item.getQuantidade(), item.getUnidade(), null)).toList();
     }

     public List<ItemResponseDTO> getIngredientes(Long receitaId) {
          return mapIngredientes(buscarReceita(receitaId));
     }

     public List<ItemResponseDTO> addIngrediente(Long receitaId, ItemDTO dto) {
          Receita receita = bloquearReceita(receitaId);
          Ingrediente item = new Ingrediente();
          item.setItem(dto.getItem().trim());
          item.setReceita(receita);
          item.setQuantidade(dto.getQuantidade());
          item.setUnidade(normalizarUnidade(dto.getUnidade()));
          receita.getIngredientes().add(item);
          return mapIngredientes(receitaRepository.saveAndFlush(receita));
     }

     public List<ItemResponseDTO> removeIngrediente(Long receitaId, Long itemId) {
          Receita receita = bloquearReceita(receitaId);
          Ingrediente item = receita.getIngredientes().stream()
                    .filter(valor -> valor.getId().equals(itemId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Ingrediente nao encontrado com id: " + itemId));
          receita.getIngredientes().remove(item);
          return mapIngredientes(receitaRepository.saveAndFlush(receita));
     }

     public List<ItemResponseDTO> updateIngrediente(Long receitaId, Long itemId, ItemDTO dto) {
          Receita receita = bloquearReceita(receitaId);
          Ingrediente item = receita.getIngredientes().stream()
                    .filter(valor -> valor.getId().equals(itemId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Ingrediente nao encontrado com id: " + itemId));
          item.setItem(dto.getItem().trim());
          item.setQuantidade(dto.getQuantidade());
          item.setUnidade(normalizarUnidade(dto.getUnidade()));
          return mapIngredientes(receitaRepository.saveAndFlush(receita));
     }
     private List<ItemResponseDTO> mapPassos(Receita receita) {
          return receita.getPassos().stream()
                    .sorted(Comparator.comparingInt(Passo::getOrdem).thenComparing(Passo::getId))
                    .map(item -> new ItemResponseDTO(item.getId(), item.getItem(), null, null, item.getOrdem())).toList();
     }

     public List<ItemResponseDTO> getPassos(Long receitaId) {
          return mapPassos(buscarReceita(receitaId));
     }

     public List<ItemResponseDTO> addPasso(Long receitaId, ItemDTO dto) {
          Receita receita = bloquearReceita(receitaId);
          Passo item = new Passo();
          item.setItem(dto.getItem().trim());
          item.setReceita(receita);
          item.setOrdem(receita.getPassos().stream().mapToInt(Passo::getOrdem).max().orElse(-1) + 1);
          receita.getPassos().add(item);
          return mapPassos(receitaRepository.saveAndFlush(receita));
     }

     public List<ItemResponseDTO> removePasso(Long receitaId, Long itemId) {
          Receita receita = bloquearReceita(receitaId);
          Passo item = receita.getPassos().stream()
                    .filter(valor -> valor.getId().equals(itemId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Passo nao encontrado com id: " + itemId));
          receita.getPassos().remove(item);
          return mapPassos(receitaRepository.saveAndFlush(receita));
     }

     public List<ItemResponseDTO> updatePasso(Long receitaId, Long itemId, ItemDTO dto) {
          Receita receita = bloquearReceita(receitaId);
          Passo item = receita.getPassos().stream()
                    .filter(valor -> valor.getId().equals(itemId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Passo nao encontrado com id: " + itemId));
          item.setItem(dto.getItem().trim());
          return mapPassos(receitaRepository.saveAndFlush(receita));
     }
     public ReceitaDTO updateReceita(Long id, ReceitaUpdateDTO dto) {
          Receita receita = bloquearReceita(id);
          receita.setTitulo(dto.getTitulo().trim());
          receita.setDescricao(dto.getDescricao().trim());
          receita.setImagemUrl(dto.getImagemUrl().trim());
          receita.setTempoPreparo(dto.getTempoPreparo());
          receita.setDificuldade(dto.getDificuldade());
          receita.setPorcoes(dto.getPorcoes());
          return convertToReceitaDTO(receitaRepository.saveAndFlush(receita));
     }

     public List<ItemResponseDTO> reordenarPassos(Long id, List<Long> ids) {
          Receita receita = bloquearReceita(id);
          var existentes = receita.getPassos().stream().map(Passo::getId).collect(Collectors.toSet());
          if (ids == null || ids.size() != existentes.size() || !new HashSet<>(ids).equals(existentes)) {
               throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                         "Envie todos os passos da receita, sem repetir IDs. Atualize a receita e tente novamente.");
          }
          var porId = receita.getPassos().stream().collect(Collectors.toMap(Passo::getId, passo -> passo));
          for (int ordem = 0; ordem < ids.size(); ordem++) {
               porId.get(ids.get(ordem)).setOrdem(ordem);
          }
          return mapPassos(receitaRepository.saveAndFlush(receita));
     }

     private String normalizarUnidade(String unidade) {
          return unidade == null || unidade.isBlank() ? null : unidade.trim();
     }

     private Receita bloquearReceita(Long id) {
          return receitaRepository.findForUpdate(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Receita nao encontrada com id: " + id));
     }

     public List<ReceitaDTO> getAllReceitas() {
          return receitaRepository.findAllByOrderByTituloAsc().stream().map(this::convertToReceitaDTO).toList();
     }

     public List<ReceitaDTO> getFavoritas() {
          return favoritas.findByUsuarioIdOrderByReceitaTituloAsc(usuario.id()).stream().map(f -> convertToReceitaDTO(f.getReceita())).toList();
     }

     public ReceitaDTO setFavorito(Long id, boolean favorito) {
          Receita receita = bloquearReceita(id);
          Long usuarioId=usuario.id();
          if(favorito&&!favoritas.existsByUsuarioIdAndReceitaId(usuarioId,id)) {
               var favorita=new com.harliton.refeicoes_api.model.ReceitaFavorita();
               favorita.setUsuarioId(usuarioId);favorita.setReceita(receita);favoritas.saveAndFlush(favorita);
          } else if(!favorito) { favoritas.deleteByUsuarioIdAndReceitaId(usuarioId,id); }
          return convertToReceitaDTO(receita);
     }

     private Receita buscarReceita(Long id) {
          return receitaRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Receita nao encontrada com id: " + id));
     }
}