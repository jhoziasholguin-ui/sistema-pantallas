package com.venta.sistema_pantallas.business.domain.mappers.catalogo;


import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoCompatibilidadResponseDto;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidad;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ProductoCompatibilidadMapper {

    @Mapping(target = "idProducto", source = "producto.id")
    @Mapping(target = "skuProducto", source = "producto.sku")
    @Mapping(target = "idModelo", source = "modelo.idModelo")
    @Mapping(target = "nombreModelo", source = "modelo.nombreModelo")
    ProductoCompatibilidadResponseDto toResponseDto(ProductoCompatibilidad compatibilidad);

    List<ProductoCompatibilidadResponseDto> toResponseListDto(
            List<ProductoCompatibilidad> compatibilidades);

}
