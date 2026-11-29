package com.harliton.refeicoes_api.controller;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.harliton.refeicoes_api.dto.*;
import com.harliton.refeicoes_api.service.ListaCompraService;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/lista-compras")
@RequiredArgsConstructor
@Tag(name = "Lista de compras")
public class ListaCompraController {
    private final ListaCompraService service;
    @GetMapping
    public List<ListaCompraItemDTO> listar() { return service.listar(); }
    @PostMapping("/receitas")
    public List<ListaCompraItemDTO> adicionarReceitas(@Valid @RequestBody CompraReceitasDTO dto) { return service.adicionarReceitas(dto); }
    @PostMapping
    public List<ListaCompraItemDTO> adicionar(@Valid @RequestBody ItemDTO dto) { return service.adicionarItem(dto); }
    @PutMapping("/{id}")
    public ListaCompraItemDTO marcar(@PathVariable Long id, @Valid @RequestBody CompraStatusDTO dto) { return service.marcar(id, dto.comprado()); }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long id) { service.remover(id); }
    @DeleteMapping("/comprados")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void limparComprados() { service.limparComprados(); }
}
