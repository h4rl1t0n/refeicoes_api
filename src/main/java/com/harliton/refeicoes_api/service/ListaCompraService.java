package com.harliton.refeicoes_api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.harliton.refeicoes_api.dto.*;
import com.harliton.refeicoes_api.exception.ResourceNotFoundException;
import com.harliton.refeicoes_api.model.ListaCompraItem;
import com.harliton.refeicoes_api.repository.*;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class ListaCompraService {
    private final ListaCompraRepository listaRepository;
    private final ReceitaRepository receitaRepository;
    private final com.harliton.refeicoes_api.security.UsuarioAtual usuario;

    public List<ListaCompraItemDTO> listar() {
        return listaRepository.findByUsuarioIdOrderByCompradoAscIdAsc(usuario.id()).stream().map(this::dto).toList();
    }

    public List<ListaCompraItemDTO> adicionarReceitas(CompraReceitasDTO pedido) {
        Set<Long> ids = new HashSet<>();
        List<ListaCompraItem> novos = new ArrayList<>();
        for (var selecao : pedido.receitas()) {
            if (!ids.add(selecao.receitaId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione cada receita apenas uma vez.");
            var receita = receitaRepository.findById(selecao.receitaId())
                .orElseThrow(() -> new ResourceNotFoundException("Receita nao encontrada com id: " + selecao.receitaId()));
            int porcoes = selecao.porcoes() == null ? receita.getPorcoes() : selecao.porcoes();
            for (var ingrediente : receita.getIngredientes()) {
                var novo = new ListaCompraItem();
                novo.setItem(ingrediente.getItem().trim());
                novo.setUnidade(limpar(ingrediente.getUnidade()));
                if (ingrediente.getQuantidade() != null) {
                    // Round up so small fractions never become a zero shopping quantity.
                    novo.setQuantidade(ingrediente.getQuantidade().multiply(BigDecimal.valueOf(porcoes))
                        .divide(BigDecimal.valueOf(Math.max(1, receita.getPorcoes())), 3, RoundingMode.CEILING));
                }
                novos.add(novo);
            }
        }
        listaRepository.bloquearLista(usuario.id());
        agregar(novos);
        return listar();
    }

    public List<ListaCompraItemDTO> adicionarItem(ItemDTO pedido) {
        listaRepository.bloquearLista(usuario.id());
        var novo = new ListaCompraItem();
        novo.setItem(pedido.getItem().trim());
        novo.setQuantidade(pedido.getQuantidade());
        novo.setUnidade(limpar(pedido.getUnidade()));
        agregar(List.of(novo));
        return listar();
    }

    private void agregar(List<ListaCompraItem> novos) {
        Map<Chave, ListaCompraItem> pendentes = new HashMap<>();
        for (var item : listaRepository.findByUsuarioIdOrderByCompradoAscIdAsc(usuario.id())) {
            if (!item.isComprado()) pendentes.put(chave(item), item);
        }
        for (var novo : novos) {
            var existente = pendentes.get(chave(novo));
            if (existente == null) {
                novo.setUsuarioId(usuario.id());
                listaRepository.save(novo);
                pendentes.put(chave(novo), novo);
            } else if (novo.getQuantidade() != null) {
                BigDecimal soma = existente.getQuantidade().add(novo.getQuantidade());
                if (soma.precision() - soma.scale() > 15) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade total muito grande.");
                existente.setQuantidade(soma);
                listaRepository.save(existente);
            }
        }
        listaRepository.flush();
    }

    public ListaCompraItemDTO marcar(Long id, boolean comprado) {
        listaRepository.bloquearLista(usuario.id());
        var item = buscar(id);
        if (!comprado && item.isComprado()) {
            var pendente = listaRepository.findByUsuarioIdOrderByCompradoAscIdAsc(usuario.id()).stream()
                .filter(outro -> !outro.isComprado() && !outro.getId().equals(id) && chave(outro).equals(chave(item))).findFirst();
            if (pendente.isPresent()) {
                var destino = pendente.get();
                if (item.getQuantidade() != null) {
                    BigDecimal soma = destino.getQuantidade().add(item.getQuantidade());
                    if (soma.precision() - soma.scale() > 15) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade total muito grande.");
                    destino.setQuantidade(soma);
                }
                listaRepository.delete(item);
                return dto(listaRepository.saveAndFlush(destino));
            }
        }
        item.setComprado(comprado);
        return dto(listaRepository.saveAndFlush(item));
    }

    public void remover(Long id) {
        listaRepository.bloquearLista(usuario.id());
        listaRepository.delete(buscar(id));
    }

    public void limparComprados() {
        listaRepository.bloquearLista(usuario.id());
        listaRepository.deleteByUsuarioIdAndCompradoTrue(usuario.id());
    }

    private ListaCompraItem buscar(Long id) {
        return listaRepository.findByIdAndUsuarioId(id,usuario.id()).orElseThrow(() -> new ResourceNotFoundException("Item da lista nao encontrado com id: " + id));
    }
    private ListaCompraItemDTO dto(ListaCompraItem item) {
        return new ListaCompraItemDTO(item.getId(), item.getItem(), item.getQuantidade(), item.getUnidade(), item.isComprado());
    }
    private String limpar(String valor) { return valor == null || valor.isBlank() ? null : valor.trim(); }
    private String normalizar(String valor) { return valor == null ? "" : valor.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT); }
    private record Chave(String nome, String unidade, boolean temQuantidade) {}
    private Chave chave(ListaCompraItem item) { return new Chave(normalizar(item.getItem()), normalizar(item.getUnidade()), item.getQuantidade() != null); }
}
