package com.venta.sistema_pantallas.business.data.entities.catalogo;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "producto_compatibilidad")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ProductoCompatibilidad implements Persistable<ProductoCompatibilidadId> {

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

    @Transient
    @Builder.Default
    private boolean nuevo = true;

    @Override
    public boolean isNew() {
        return this.nuevo || this.id == null;
    }

    @PostLoad
    @PostPersist
    void marcarNoNuevo() {
        this.nuevo = false;
    }
}
