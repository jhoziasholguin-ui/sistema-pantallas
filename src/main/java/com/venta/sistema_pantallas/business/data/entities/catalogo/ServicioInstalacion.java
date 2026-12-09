
package com.venta.sistema_pantallas.business.data.entities.catalogo;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import com.venta.sistema_pantallas.business.data.entities.enums.NivelComplejidad;

@Entity
@Table(name = "servicios_instalacion")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class ServicioInstalacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idServicio;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelComplejidad nivelComplejidad;

    @Column(length = 200)
    private String descripcion;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Builder.Default
    @Column(nullable = false)
    private boolean estado = true;
}
