package com.harliton.refeicoes_api.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
public final class CardapioDTO {
 public record Salvar(@NotNull LocalDate dia,@NotNull @Pattern(regexp="CAFE|ALMOCO|LANCHE|JANTAR") String refeicao,
  @NotNull @Positive Long receitaId,@Min(1) @Max(10000) int porcoes) {}
 public record Item(Long id,LocalDate dia,String refeicao,Long receitaId,String titulo,int porcoes,boolean disponivel,boolean comprasGeradas) {}
 public record Compras(@NotNull LocalDate inicio) {}
 public record ResultadoCompras(int refeicoesAdicionadas) {}
}
