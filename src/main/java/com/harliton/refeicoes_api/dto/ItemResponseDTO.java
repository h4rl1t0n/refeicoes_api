package com.harliton.refeicoes_api.dto;

import java.math.BigDecimal;

public record ItemResponseDTO(Long id, String item, BigDecimal quantidade, String unidade, Integer ordem) {}
