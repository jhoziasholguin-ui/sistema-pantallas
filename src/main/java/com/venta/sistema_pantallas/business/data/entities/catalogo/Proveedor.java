
package com.venta.sistema_pantallas.business.data.entities.catalogo;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "proveedores")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idProveedor;

    @Column(nullable = false, length = 120)
    private String razonSocial;

    @Column(nullable = false, unique = true, length = 11)
    private String ruc;

    @Column(length = 20)
    private String telefono;

    @Column(length = 150)
    private String direccion;

    @Column(length = 100)
    private String correo;

    @Builder.Default
    @Column(nullable = false)
    private boolean estado = true;
}
