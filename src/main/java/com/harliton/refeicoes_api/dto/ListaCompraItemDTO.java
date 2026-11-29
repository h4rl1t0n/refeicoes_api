package com.harliton.refeicoes_api.dto;
import java.math.BigDecimal;
public record ListaCompraItemDTO(Long id, String item, BigDecimal quantidade, String unidade, boolean comprado) {}
