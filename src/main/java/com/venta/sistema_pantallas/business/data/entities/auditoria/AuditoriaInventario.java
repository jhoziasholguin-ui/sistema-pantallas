
package com.venta.sistema_pantallas.business.data.entities.auditoria;

import com.venta.sistema_pantallas.business.data.entities.enums.EstadoAuditoria;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "auditorias_inventario")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class AuditoriaInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAuditoria;

    @Column(nullable = false)
    private LocalDateTime fechaAuditoria;

    @Column(length = 250)
    private String observacion;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoAuditoria estado = EstadoAuditoria.PENDIENTE;

    // Se relacionarán con la entidad Usuario
    // cuando implementemos el módulo de seguridad.
    private Long idUsuarioResponsable;

    private Long idUsuarioAprobador;

    @Builder.Default
    @OneToMany(
            mappedBy = "auditoria",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<DetalleAuditoria> detalles = new ArrayList<>();

    public void agregarDetalle(DetalleAuditoria detalle) {
        detalles.add(detalle);
        detalle.setAuditoria(this);
    }
}
