package com.venta.sistema_pantallas.business.domain.services.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleResponseDto;
import java.util.List;

public interface ModeloCompatibleService {

    ModeloCompatibleResponseDto registrar(ModeloCompatibleRequestDto request);

    List<ModeloCompatibleResponseDto> listarTodos();

    ModeloCompatibleResponseDto buscarPorId(Long id);
}
