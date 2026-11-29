package com.harliton.refeicoes_api.dto;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
public record CompraReceitasDTO(@NotEmpty @Size(max = 100) List<@NotNull @Valid Selecao> receitas) {
    public record Selecao(@NotNull @Positive Long receitaId, @Positive @Max(10000) Integer porcoes) {}
}
