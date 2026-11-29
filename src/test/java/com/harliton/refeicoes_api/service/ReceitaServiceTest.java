package com.harliton.refeicoes_api.service;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import com.harliton.refeicoes_api.dto.ItemDTO;
import com.harliton.refeicoes_api.exception.ResourceNotFoundException;
import com.harliton.refeicoes_api.model.Ingrediente;
import com.harliton.refeicoes_api.model.Passo;
import com.harliton.refeicoes_api.model.Receita;
import com.harliton.refeicoes_api.repository.ReceitaRepository;

class ReceitaServiceTest {
    private final Receita receita = new Receita();
    private int gravacoes;
    private final ReceitaRepository repository = (ReceitaRepository) Proxy.newProxyInstance(
        ReceitaRepository.class.getClassLoader(), new Class<?>[]{ReceitaRepository.class},
        (proxy, method, args) -> {
            if ((method.getName().equals("findById") || method.getName().equals("findForUpdate"))) return Long.valueOf(1L).equals(args[0]) ? Optional.of(receita) : Optional.empty();
            if (method.getName().equals("saveAndFlush")) {
                gravacoes++;
                return args[0];
            }
            throw new UnsupportedOperationException(method.getName());
        });
    private final java.util.Set<String> favoritos = new java.util.HashSet<>();
    private long usuarioId = 1L;
    private final com.harliton.refeicoes_api.security.UsuarioAtual usuario = new com.harliton.refeicoes_api.security.UsuarioAtual() {
        @Override public Long id() { return usuarioId; }
    };
    private final com.harliton.refeicoes_api.repository.ReceitaFavoritaRepository favoritoRepo = (com.harliton.refeicoes_api.repository.ReceitaFavoritaRepository) Proxy.newProxyInstance(
        com.harliton.refeicoes_api.repository.ReceitaFavoritaRepository.class.getClassLoader(),
        new Class<?>[]{com.harliton.refeicoes_api.repository.ReceitaFavoritaRepository.class}, (proxy, method, args) -> {
            if(method.getName().equals("existsByUsuarioIdAndReceitaId")) return favoritos.contains(args[0]+":"+args[1]);
            if(method.getName().equals("deleteByUsuarioIdAndReceitaId")) {favoritos.remove(args[0]+":"+args[1]); return null;}
            if(method.getName().equals("saveAndFlush")) {
                var f=(com.harliton.refeicoes_api.model.ReceitaFavorita)args[0];favoritos.add(f.getUsuarioId()+":"+f.getReceita().getId());return f;
            }
            throw new UnsupportedOperationException(method.getName());
        });
    private final ReceitaService service = new ReceitaService(repository, null, favoritoRepo, usuario);

    ReceitaServiceTest() {
        receita.setId(1L);
        for (long id = 10; id <= 11; id++) {
            Ingrediente ingrediente = new Ingrediente();
            ingrediente.setId(id);
            ingrediente.setItem("Sal");
            ingrediente.setReceita(receita);
            receita.getIngredientes().add(ingrediente);
            Passo passo = new Passo();
            passo.setId(id);
            passo.setItem("Misturar");
            passo.setOrdem((int) id - 10);
            passo.setReceita(receita);
            receita.getPassos().add(passo);
        }
    }

    @Test
    void removeSomenteIngredienteComIdSelecionadoMesmoComTextoRepetido() {
        var itens = service.removeIngrediente(1L, 11L);
        assertEquals(1, itens.size());
        assertEquals(10L, itens.get(0).id());
        assertEquals("Sal", itens.get(0).item());
        assertEquals(1, gravacoes);
    }

    @Test
    void removeSomentePassoComIdSelecionadoMesmoComTextoRepetido() {
        var itens = service.removePasso(1L, 11L);
        assertEquals(1, itens.size());
        assertEquals(10L, itens.get(0).id());
        assertEquals("Misturar", itens.get(0).item());
    }

    @Test
    void editaIngredientePreservandoIdEOutroItemRepetido() {
        ItemDTO dto = new ItemDTO();
        dto.setItem(" Acucar ");
        var itens = service.updateIngrediente(1L, 11L, dto);
        assertEquals(10L, itens.get(0).id());
        assertEquals("Sal", itens.get(0).item());
        assertEquals(11L, itens.get(1).id());
        assertEquals("Acucar", itens.get(1).item());
    }

    @Test
    void editaPassoPreservandoIdEOutroItemRepetido() {
        ItemDTO dto = new ItemDTO();
        dto.setItem(" Assar ");
        var itens = service.updatePasso(1L, 11L, dto);
        assertEquals("Misturar", itens.get(0).item());
        assertEquals(11L, itens.get(1).id());
        assertEquals("Assar", itens.get(1).item());
    }

    @Test
    void rejeitaIdsQueNaoPertencemAReceita() {
        assertThrows(ResourceNotFoundException.class, () -> service.removeIngrediente(1L, 99L));
        assertThrows(ResourceNotFoundException.class, () -> service.removePasso(1L, 99L));
        assertThrows(ResourceNotFoundException.class, () -> service.updateIngrediente(1L, 99L, new ItemDTO()));
        assertThrows(ResourceNotFoundException.class, () -> service.updatePasso(1L, 99L, new ItemDTO()));
        assertEquals(0, gravacoes);
    }

    @Test
    void reordenaMantendoIdsETextos() {
        var itens = service.reordenarPassos(1L, java.util.List.of(11L, 10L));
        assertEquals(java.util.List.of(11L, 10L), itens.stream().map(item -> item.id()).toList());
        assertEquals(0, itens.get(0).ordem());
        assertEquals(1, itens.get(1).ordem());
        assertEquals("Misturar", itens.get(0).item());
        assertEquals(1, gravacoes);
        var recarregados = service.getPassos(1L);
        assertEquals(itens, recarregados);
    }

    @Test
    void rejeitaOrdemIncompletaRepetidaOuDeOutraReceitaSemAlterarLista() {
        for (var ids : java.util.List.of(java.util.List.of(10L), java.util.List.of(10L, 10L), java.util.List.of(10L, 99L))) {
            var erro = assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.reordenarPassos(1L, ids));
            assertEquals(400, erro.getStatusCode().value());
        }
        assertEquals(0, receita.getPassos().get(0).getOrdem());
        assertEquals(1, receita.getPassos().get(1).getOrdem());
        assertEquals(0, gravacoes);
    }

    @Test
    void salvaQuantidadeEUnidadeSeparadasSemMudarId() {
        ItemDTO dto = new ItemDTO();
        dto.setItem("Farinha");
        dto.setQuantidade(new java.math.BigDecimal("200.500"));
        dto.setUnidade(" g ");
        var item = service.updateIngrediente(1L, 11L, dto).get(1);
        assertEquals(11L, item.id());
        assertEquals(new java.math.BigDecimal("200.500"), item.quantidade());
        assertEquals("g", item.unidade());
        assertNull(receita.getIngredientes().get(0).getQuantidade());
    }

    @Test
    void aceitaIngredienteSemQuantidadeEPermiteLimparMedidas() {
        receita.getIngredientes().get(1).setQuantidade(java.math.BigDecimal.ONE);
        ItemDTO dto = new ItemDTO();
        dto.setItem("Sal");
        dto.setUnidade("a gosto");
        var item = service.updateIngrediente(1L, 11L, dto).get(1);
        assertNull(item.quantidade());
        assertEquals("a gosto", item.unidade());
    }

    @Test
    void novoPassoEntraNoFimDaOrdemAtual() {
        receita.getPassos().get(0).setOrdem(8);
        ItemDTO dto = new ItemDTO();
        dto.setItem("Assar");
        var itens = service.addPasso(1L, dto);
        assertEquals("Assar", itens.get(itens.size() - 1).item());
        assertEquals(9, itens.get(itens.size() - 1).ordem());
    }

    @Test
    void editaReceitaPreservandoCategoriaIngredientesEPassos() {
        var categoria = new com.harliton.refeicoes_api.model.Categoria();
        categoria.setId(3L);
        receita.setCategoria(categoria);
        var ingrediente = receita.getIngredientes().get(0);
        var passo = receita.getPassos().get(0);
        var dto = new com.harliton.refeicoes_api.dto.ReceitaUpdateDTO();
        dto.setTitulo(" Bolo ");
        dto.setDescricao(" Bolo caseiro ");
        dto.setImagemUrl("https://example.com/bolo.jpg");
        dto.setTempoPreparo(40);
        dto.setPorcoes(8);
        dto.setDificuldade(com.harliton.refeicoes_api.enumeration.Dificuldade.FACIL);
        var resultado = service.updateReceita(1L, dto);
        assertEquals(1L, resultado.getId());
        assertEquals("Bolo", resultado.getTitulo());
        assertEquals(8, resultado.getPorcoes());
        assertEquals(3L, resultado.getCategoria().getId());
        assertSame(ingrediente, receita.getIngredientes().get(0));
        assertSame(passo, receita.getPassos().get(0));
    }

    @Test
    void rejeitaReceitaInexistente() {
        assertThrows(ResourceNotFoundException.class, () -> service.reordenarPassos(99L, java.util.List.of()));
        assertEquals(0, gravacoes);
    }

    @Test
    void favoritarEDesfavoritarSaoIdempotentesEPreservamIngredientes() {
        var ingrediente = receita.getIngredientes().get(0);
        assertTrue(service.setFavorito(1L, true).isFavorito());
        assertTrue(service.setFavorito(1L, true).isFavorito());
        assertFalse(service.setFavorito(1L, false).isFavorito());
        assertSame(ingrediente, receita.getIngredientes().get(0));
        assertEquals(1L, receita.getId());
    }
    @Test
    void favoritosSaoIsoladosEntreContas() {
        assertTrue(service.setFavorito(1L, true).isFavorito());
        usuarioId=2L;
        assertFalse(service.getReceitaById(1L).isFavorito());
        service.setFavorito(1L,false);
        usuarioId=1L;
        assertTrue(service.getReceitaById(1L).isFavorito());
    }
}
