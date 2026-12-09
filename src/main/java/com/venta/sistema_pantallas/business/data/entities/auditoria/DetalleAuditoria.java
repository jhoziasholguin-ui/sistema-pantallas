
package com.venta.sistema_pantallas.business.data.entities.auditoria;

import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import jakarta.persistence.*;
import lombok.*;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoStock;

@Entity
@Table(name = "detalles_auditoria")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class DetalleAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDetalleAuditoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_auditoria", nullable = false)
    private AuditoriaInventario auditoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_producto", nullable = false)
    private ProductoPantalla producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoStock tipoStock;

    @Column(nullable = false)
    private Integer cantidadSistema;

    @Column(nullable = false)
    private Integer cantidadFisica;

    @Column(nullable = false)
    private Integer diferencia;

    @Column(length = 250)
    private String motivo;
}
