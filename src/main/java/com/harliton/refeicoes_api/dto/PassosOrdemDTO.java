package com.harliton.refeicoes_api.dto;

import java.util.List;
import jakarta.validation.constraints.*;

public record PassosOrdemDTO(@NotNull List<@NotNull @Positive Long> ids) {}
