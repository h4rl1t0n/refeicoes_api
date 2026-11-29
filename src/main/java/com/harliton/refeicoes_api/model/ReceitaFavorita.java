package com.harliton.refeicoes_api.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Table(name="receita_favorita",uniqueConstraints=@UniqueConstraint(columnNames={"usuario_id","receita_id"})) @Getter @Setter
public class ReceitaFavorita {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long usuarioId;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="receita_id",nullable=false) private Receita receita;
}
