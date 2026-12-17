package com.venta.sistema_pantallas.business.domain.mappers.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaResponseDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaRequestDto;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ProductoPantallaMapper {

    @Mapping(target = "idProducto", ignore = true)
    @Mapping(target = "stockDisponible", constant = "0")
    @Mapping(target = "stockCondicion", constant = "0")
    @Mapping(target = "stockCuarentena", constant = "0")
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "costoPromedioCompra", ignore = true)
    ProductoPantalla toEntity(ProductoPantallaRequestDto request);

    ProductoPantallaResponseDto toResponseDto(ProductoPantalla producto);

    List<ProductoPantallaResponseDto> toResponseListDto(
            List<ProductoPantalla> productos
    );

    @Mapping(target = "idProducto", ignore = true)
    @Mapping(target = "stockDisponible", ignore = true)
    @Mapping(target = "stockCondicion", ignore = true)
    @Mapping(target = "stockCuarentena", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "costoPromedioCompra", ignore = true)
    void updateEntity(
            ProductoPantallaRequestDto request,
            @MappingTarget ProductoPantalla producto
    );
}
