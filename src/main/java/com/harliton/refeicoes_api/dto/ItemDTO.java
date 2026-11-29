package com.harliton.refeicoes_api.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ItemDTO {
    @NotBlank
    @Size(max = 255)
    private String item;
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 9, fraction = 3)
    private BigDecimal quantidade;
    @Size(max = 30)
    private String unidade;
}
