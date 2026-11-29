package com.harliton.refeicoes_api.dto;

import java.util.ArrayList; // Importe
import java.util.List;

import com.harliton.refeicoes_api.enumeration.Dificuldade;

import lombok.Data;

@Data
public class ReceitaDTO {
    private Long id;
    private String titulo;
    private String descricao;
    private String imagemUrl;
    private int tempoPreparo;
    private int porcoes = 1;
    private boolean favorito;
    private Dificuldade dificuldade;
    private List<ItemResponseDTO> ingredientes = new ArrayList<>();
    private List<ItemResponseDTO> passos = new ArrayList<>();
    private CategoriaDTO categoria;
}