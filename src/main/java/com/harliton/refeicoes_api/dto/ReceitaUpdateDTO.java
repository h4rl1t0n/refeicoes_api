package com.harliton.refeicoes_api.dto;

import com.harliton.refeicoes_api.enumeration.Dificuldade;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ReceitaUpdateDTO {
    @NotBlank
    @Size(max = 255)
    private String titulo;
    @NotBlank
    private String descricao;
    @NotBlank
    @Pattern(regexp = "(?i)^https?://[^\\s/]+(?:/[^\\s]*)?$", message = "Informe uma URL HTTP ou HTTPS valida")
    private String imagemUrl;
    @Positive
    private int tempoPreparo;
    @Positive
    private int porcoes = 1;
    @NotNull
    private Dificuldade dificuldade;
}
