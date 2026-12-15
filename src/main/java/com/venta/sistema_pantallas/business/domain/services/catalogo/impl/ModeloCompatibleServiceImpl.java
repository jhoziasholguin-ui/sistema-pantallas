package com.venta.sistema_pantallas.business.domain.services.catalogo.impl;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.ModeloNoEncontradoException;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ModeloCompatible;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ModeloCompatibleRepository;
import com.venta.sistema_pantallas.business.domain.mappers.catalogo.ModeloCompatibleMapper;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ModeloCompatibleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ModeloCompatibleServiceImpl implements ModeloCompatibleService {

    private final ModeloCompatibleRepository repository;
    private final ModeloCompatibleMapper mapper;

    @Override
    @Transactional
    public ModeloCompatibleResponseDto registrar(ModeloCompatibleRequestDto request) {

        if(repository.existsByNombreModeloIgnoreCase(request.getNombreModelo())){
          throw new IllegalArgumentException("El modelo compatible ya se encuentra registrado");
        }
        ModeloCompatible modelo = mapper.toEntity(request);
        ModeloCompatible modeloGuardado = repository.save(modelo);
        return mapper.toResponseDto(modeloGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModeloCompatibleResponseDto> listarTodos() {
        return mapper.toResponseListDto(repository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public ModeloCompatibleResponseDto buscarPorId(Long id) {
        ModeloCompatible modelo = repository.findById(id)
                .orElseThrow(() -> new ModeloNoEncontradoException(id));
        return mapper.toResponseDto(modelo);
    }
}
