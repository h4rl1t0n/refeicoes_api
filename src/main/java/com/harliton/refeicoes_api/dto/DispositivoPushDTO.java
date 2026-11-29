package com.harliton.refeicoes_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DispositivoPushDTO(
    @NotBlank @Size(max = 4096) @Pattern(regexp = "[A-Za-z0-9_:\\-]+") String token,
    @Pattern(regexp = "TOKEN|FID") String tipoAlvo
) {}
