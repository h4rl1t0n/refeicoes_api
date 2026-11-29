package com.harliton.refeicoes_api.dto;

import java.util.ArrayList;
import java.util.List;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReceitaCreateDTO extends ReceitaUpdateDTO {
    @NotNull
    private List<@NotBlank @Size(max = 255) String> ingredientes = new ArrayList<>();
    @NotNull
    private List<@NotBlank @Size(max = 255) String> passos = new ArrayList<>();
}
