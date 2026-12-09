package com.venta.sistema_pantallas.business.data.entities.catalogo;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode
public class ProductoCompatibilidadId implements Serializable {

    private Long idProducto;
    private Long idModelo;
}