package com.venta.sistema_pantallas.business.data.entities.auditoria;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

@Entity
@Immutable
@Table(name = "bitacora_auditoria")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
public class BitacoraOperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idBitacora;

    @Column(nullable = false)
    private Long idUsuario;

    @Column(nullable = false, length = 50)
    private String modulo;

    @Column(nullable = false, length = 100)
    private String accion;

    @Column(length = 500)
    private String valorAnterior;

    @Column(length = 500)
    private String valorNuevo;

    @Column(length = 255)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime fechaEvento;
}