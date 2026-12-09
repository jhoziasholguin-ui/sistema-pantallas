package com.venta.sistema_pantallas.business.data.entities.catalogo;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "modelos_compatibles")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class ModeloCompatible {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idModelo;

    @Column(nullable = false,unique = true, length = 60)
    private String nombreModelo;



}
