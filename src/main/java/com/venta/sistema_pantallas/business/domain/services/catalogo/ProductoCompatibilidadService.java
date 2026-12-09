package com.venta.sistema_pantallas.business.domain.services.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoCompatibilidadRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoCompatibilidadResponseDto;

import java.util.List;

public interface ProductoCompatibilidadService {
    ProductoCompatibilidadResponseDto asociar(
            Long idProducto,
            ProductoCompatibilidadRequestDto request
    );

    List<ProductoCompatibilidadResponseDto> listarPorProducto(Long idProducto);

    void eliminar(Long idProducto, Long idModelo);
}
