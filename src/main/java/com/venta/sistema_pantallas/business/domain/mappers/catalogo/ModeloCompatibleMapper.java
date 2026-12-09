package com.venta.sistema_pantallas.business.domain.mappers.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleResponseDto;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ModeloCompatible;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ModeloCompatibleMapper {

    @Mapping(target  = "idModelo", ignore = true)
    ModeloCompatible toEntity(ModeloCompatibleRequestDto request);

    List<ModeloCompatibleResponseDto> toResponseListDto(
            List<ModeloCompatible> modelos
    );

    ModeloCompatibleResponseDto toResponseDto(ModeloCompatible modelo);



}
