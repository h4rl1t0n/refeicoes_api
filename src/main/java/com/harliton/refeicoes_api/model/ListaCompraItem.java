package com.harliton.refeicoes_api.model;

import java.math.BigDecimal;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "lista_compra_item")
@Getter
@Setter
public class ListaCompraItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    @Column(nullable = false)
    private String item;
    @Column(precision = 18, scale = 3)
    private BigDecimal quantidade;
    @Column(length = 30)
    private String unidade;
    @Column(nullable = false)
    private boolean comprado;
}
