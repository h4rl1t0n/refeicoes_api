package com.harliton.refeicoes_api.model;
import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="cardapio_item",uniqueConstraints=@UniqueConstraint(columnNames={"usuario_id","dia","refeicao"})) @Getter @Setter
public class CardapioItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="usuario_id",nullable=false) private Long usuarioId;
 @Column(nullable=false) private LocalDate dia;
 @Column(nullable=false,length=16) private String refeicao;
 @Column(name="receita_id") private Long receitaId;
 @Column(name="receita_titulo",nullable=false,length=255) private String receitaTitulo;
 @Column(nullable=false) private int porcoes;
 @Column(name="compras_geradas",nullable=false) private boolean comprasGeradas;
}
