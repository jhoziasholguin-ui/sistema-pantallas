package com.venta.sistema_pantallas.business.api.dtos.catalogo;


import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ModeloCompatibleResponseDto {
    private Long idModelo;
    private String nombreModelo;
}
