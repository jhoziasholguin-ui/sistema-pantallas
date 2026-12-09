package com.venta.sistema_pantallas.business.data.entities.catalogo;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "producto_compatibilidad")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter

public class ProductoCompatibilidad {
    @EmbeddedId
    private ProductoCompatibilidadId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idProducto")
    @JoinColumn(name = "id_producto", nullable = false)
    private ProductoPantalla producto;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idModelo")
    @JoinColumn(name = "id_modelo", nullable = false)
    private ModeloCompatible modelo;

}
