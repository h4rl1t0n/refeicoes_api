package com.harliton.refeicoes_api.controller;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import com.harliton.refeicoes_api.dto.CardapioDTO;
import com.harliton.refeicoes_api.service.CardapioService;
import lombok.RequiredArgsConstructor;
@RestController @RequestMapping("/api/cardapio") @RequiredArgsConstructor
public class CardapioController {
 private final CardapioService service;
 @GetMapping public List<CardapioDTO.Item> listar(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate inicio){return service.listar(inicio);}
 @PutMapping public CardapioDTO.Item salvar(@Valid @RequestBody CardapioDTO.Salvar dto){return service.salvar(dto);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remover(@PathVariable Long id){service.remover(id);}
 @PostMapping("/compras") public CardapioDTO.ResultadoCompras compras(@Valid @RequestBody CardapioDTO.Compras dto){return service.gerarCompras(dto.inicio());}
}
