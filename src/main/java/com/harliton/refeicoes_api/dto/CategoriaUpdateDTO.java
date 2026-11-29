package com.harliton.refeicoes_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CategoriaUpdateDTO {
     @NotBlank
     private String titulo;
     @NotBlank
     private String descricao;
     @NotBlank
     @Pattern(regexp = "(?i)^https?://[^\\s/]+(?:/[^\\s]*)?$", message = "Informe uma URL HTTP ou HTTPS válida")
     private String imagemUrl;
}
