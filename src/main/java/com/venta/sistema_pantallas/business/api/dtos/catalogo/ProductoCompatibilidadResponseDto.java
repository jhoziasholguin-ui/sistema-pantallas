package com.venta.sistema_pantallas.business.api.dtos.catalogo;


import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Builder
public class ProductoCompatibilidadResponseDto {

    private Long idProducto;
    private String skuProducto;
    private Long idModelo;
    private String nombreModelo;

}
