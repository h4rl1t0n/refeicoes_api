package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.harliton.refeicoes_api.dto.*;
import com.harliton.refeicoes_api.model.*;
import com.harliton.refeicoes_api.repository.*;
import com.harliton.refeicoes_api.exception.ResourceNotFoundException;
import org.springframework.web.server.ResponseStatusException;

class ListaCompraServiceTest {
    private final List<ListaCompraItem> banco = new ArrayList<>();
    private final Map<Long, Receita> receitas = new HashMap<>();
    private long sequencia;
    private int locks;
    private final ListaCompraRepository listaRepo = (ListaCompraRepository) Proxy.newProxyInstance(
        ListaCompraRepository.class.getClassLoader(), new Class<?>[]{ListaCompraRepository.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "bloquearLista": locks++; return 1L;
                case "findByUsuarioIdOrderByCompradoAscIdAsc":
                    return banco.stream().filter(i -> i.getUsuarioId().equals(args[0])).sorted(Comparator.comparing(ListaCompraItem::isComprado).thenComparing(ListaCompraItem::getId)).toList();
                case "save": case "saveAndFlush":
                    var item = (ListaCompraItem) args[0];
                    if (item.getId() == null) { item.setId(++sequencia); banco.add(item); }
                    return item;
                case "flush": return null;
                case "findByIdAndUsuarioId": return banco.stream().filter(itemBanco -> itemBanco.getId().equals(args[0]) && itemBanco.getUsuarioId().equals(args[1])).findFirst();
                case "delete": banco.remove(args[0]); return null;
                case "deleteByUsuarioIdAndCompradoTrue": banco.removeIf(i -> i.isComprado() && i.getUsuarioId().equals(args[0])); return null;
                default: throw new UnsupportedOperationException(method.getName());
            }
        });
    private final ReceitaRepository receitaRepo = (ReceitaRepository) Proxy.newProxyInstance(
        ReceitaRepository.class.getClassLoader(), new Class<?>[]{ReceitaRepository.class}, (proxy, method, args) -> {
            if (method.getName().equals("findById")) return Optional.ofNullable(receitas.get(args[0]));
            throw new UnsupportedOperationException(method.getName());
        });
    private long usuarioId=1L;
    private final com.harliton.refeicoes_api.security.UsuarioAtual usuario=new com.harliton.refeicoes_api.security.UsuarioAtual() {
        @Override public Long id() {return usuarioId;}
    };
    private final ListaCompraService service = new ListaCompraService(listaRepo, receitaRepo, usuario);

    private void receita(long id, int porcoes, String nome, String quantidade, String unidade) {
        Receita receita = new Receita();
        receita.setId(id);
        receita.setPorcoes(porcoes);
        Ingrediente ingrediente = new Ingrediente();
        ingrediente.setId(id);
        ingrediente.setItem(nome);
        ingrediente.setQuantidade(quantidade == null ? null : new BigDecimal(quantidade));
        ingrediente.setUnidade(unidade);
        ingrediente.setReceita(receita);
        receita.getIngredientes().add(ingrediente);
        receitas.put(id, receita);
    }

    private CompraReceitasDTO pedido(CompraReceitasDTO.Selecao... selecoes) { return new CompraReceitasDTO(List.of(selecoes)); }
    private CompraReceitasDTO.Selecao selecionar(long id, Integer porcoes) { return new CompraReceitasDTO.Selecao(id, porcoes); }

    @Test
    void somaIngredientesIguaisNormalizandoNomeEUnidadeEAjustaPorcoes() {
        receita(1, 2, " Farinha  de trigo ", "200", "g");
        receita(2, 2, "farinha de TRIGO", "100", " G ");
        var lista = service.adicionarReceitas(pedido(selecionar(1, 4), selecionar(2, null)));
        assertEquals(1, lista.size());
        assertEquals(0, new BigDecimal("500").compareTo(lista.get(0).quantidade()));
        assertFalse(lista.get(0).comprado());
        assertEquals(1, locks);
        assertEquals(new BigDecimal("200"), receitas.get(1L).getIngredientes().get(0).getQuantidade());
    }

    @Test
    void mantemUnidadesDiferentesEQuantidadesDesconhecidasSeparadas() {
        receita(1, 1, "Farinha", "200", "g");
        receita(2, 1, "Farinha", "1", "kg");
        receita(3, 1, "Farinha", null, "g");
        var lista = service.adicionarReceitas(pedido(selecionar(1, null), selecionar(2, null), selecionar(3, null)));
        assertEquals(3, lista.size());
        assertEquals(1, lista.stream().filter(item -> item.quantidade() == null).count());
    }

    @Test
    void preservaItensLegadosSemInventarMedidas() {
        receita(1, 4, "Sal a gosto", null, null);
        receita(2, 4, "sal a gosto", null, null);
        var lista = service.adicionarReceitas(pedido(selecionar(1, 8), selecionar(2, 2)));
        assertEquals(1, lista.size());
        assertNull(lista.get(0).quantidade());
        assertNull(lista.get(0).unidade());
    }

    @Test
    void novaCompraNaoAlteraItensJaCompradosEDesmarcarReunePendentes() {
        receita(1, 1, "Arroz", "200", "g");
        long primeiroId = service.adicionarReceitas(pedido(selecionar(1, null))).get(0).id();
        assertTrue(service.marcar(primeiroId, true).comprado());
        var lista = service.adicionarReceitas(pedido(selecionar(1, null)));
        assertEquals(2, lista.size());
        assertEquals(1, lista.stream().filter(item -> item.comprado()).count());
        service.marcar(primeiroId, false);
        assertEquals(1, service.listar().size());
        assertEquals(0, new BigDecimal("400").compareTo(service.listar().get(0).quantidade()));
        assertFalse(service.listar().get(0).comprado());
    }

    @Test
    void marcarMesmoEstadoNaoDuplicaNemMudaQuantidade() {
        receita(1, 1, "Arroz", "200", "g");
        long id = service.adicionarReceitas(pedido(selecionar(1, null))).get(0).id();
        service.marcar(id, true);
        service.marcar(id, true);
        assertEquals(1, service.listar().size());
        assertEquals(0, new BigDecimal("200").compareTo(service.listar().get(0).quantidade()));
    }

    @Test
    void rejeitaReceitasRepetidasOuInexistentesAntesDeGravar() {
        receita(1, 1, "Arroz", "200", "g");
        assertThrows(ResponseStatusException.class, () -> service.adicionarReceitas(pedido(selecionar(1, null), selecionar(1, null))));
        assertThrows(ResourceNotFoundException.class, () -> service.adicionarReceitas(pedido(selecionar(1, null), selecionar(99, null))));
        assertTrue(banco.isEmpty());
    }

    @Test
    void limparCompradosPreservaPendentesERemoverUsaId() {
        receita(1, 1, "Arroz", "200", "g");
        receita(2, 1, "Feijao", "300", "g");
        var lista = service.adicionarReceitas(pedido(selecionar(1, null), selecionar(2, null)));
        service.marcar(lista.get(0).id(), true);
        service.limparComprados();
        assertEquals(1, service.listar().size());
        assertEquals("Feijao", service.listar().get(0).item());
        service.remover(lista.get(1).id());
        assertTrue(service.listar().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> service.marcar(999L, true));
    }

    @Test
    void pequenasFracoesNaoViraramQuantidadeZero() {
        receita(1, 8, "Tempero", "0.001", "g");
        var lista = service.adicionarReceitas(pedido(selecionar(1, 1)));
        assertEquals(new BigDecimal("0.001"), lista.get(0).quantidade());
    }

    @Test
    void permiteAdicionarItemManualEConsolidarComReceitas() {
        ItemDTO item = new ItemDTO();
        item.setItem("Arroz");
        item.setQuantidade(new BigDecimal("100"));
        item.setUnidade("g");
        service.adicionarItem(item);
        receita(1, 1, "Arroz", "200", "g");
        var lista = service.adicionarReceitas(pedido(selecionar(1, null)));
        assertEquals(1, lista.size());
        assertEquals(0, new BigDecimal("300").compareTo(lista.get(0).quantidade()));
    }
    @Test
    void comprasDeOutraContaNaoPodemSerLidasAlteradasOuExcluidas() {
        receita(1,1,"Arroz","200","g");
        long alheio=service.adicionarReceitas(pedido(selecionar(1,null))).get(0).id();
        usuarioId=2L;
        assertTrue(service.listar().isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> service.marcar(alheio,true));
        assertThrows(ResourceNotFoundException.class, () -> service.remover(alheio));
        service.adicionarReceitas(pedido(selecionar(1,null)));
        assertEquals(1,service.listar().size());
        service.marcar(service.listar().get(0).id(),true);
        service.limparComprados();
        usuarioId=1L;
        assertEquals(1,service.listar().size());
        assertFalse(service.listar().get(0).comprado());
    }
}
