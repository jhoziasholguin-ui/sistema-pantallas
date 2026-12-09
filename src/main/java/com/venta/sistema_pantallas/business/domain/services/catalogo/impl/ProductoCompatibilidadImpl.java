package com.venta.sistema_pantallas.business.domain.services.catalogo.impl;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoCompatibilidadRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoCompatibilidadResponseDto;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidad;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoCompatibilidadId;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ModeloCompatibleRepository;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoCompatibilidadRepository;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.domain.mappers.catalogo.ProductoCompatibilidadMapper;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ProductoCompatibilidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductoCompatibilidadImpl implements ProductoCompatibilidadService {


    private final ProductoCompatibilidadRepository compatibilidadRepository;
    private final ProductoPantallaRepository productoRepository;
    private final ModeloCompatibleRepository modeloRepository;
    private final ProductoCompatibilidadMapper mapper;

    @Override
    @Transactional
    public ProductoCompatibilidadResponseDto asociar(Long idProducto, ProductoCompatibilidadRequestDto request) {
        var producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el producto con ID: " + idProducto));

        var modelo = modeloRepository.findById(request.getIdModelo())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe el modelo compatible con ID: " + request.getIdModelo()));

        ProductoCompatibilidadId  id = new ProductoCompatibilidadId(
                idProducto,
                request.getIdModelo()
        );

        if (compatibilidadRepository.existsById(id)) {
            throw new IllegalArgumentException(
                    "Este modelo ya está asociado al producto");
        }

        ProductoCompatibilidad compatibilidad = ProductoCompatibilidad.builder()
                .id(id)
                .producto(producto)
                .modelo(modelo)
                .build();

        ProductoCompatibilidad guardada =
                compatibilidadRepository.save(compatibilidad);

        return mapper.toResponseDto(guardada);
    }

    @Override
    public List<ProductoCompatibilidadResponseDto> listarPorProducto(Long idProducto) {
        if (!productoRepository.existsById(idProducto)) {
            throw new IllegalArgumentException(
                    "No existe el producto con ID: " + idProducto);
        }

        List<ProductoCompatibilidad> compatibilidades =
                compatibilidadRepository.findAll().stream()
                        .filter(c -> c.getProducto().getId().equals(idProducto))
                        .toList();

        return mapper.toResponseListDto(compatibilidades);
    }

    @Override
    public void eliminar(Long idProducto, Long idModelo) {
        ProductoCompatibilidadId id =
                new ProductoCompatibilidadId(idProducto, idModelo);

        if (!compatibilidadRepository.existsById(id)) {
            throw new IllegalArgumentException(
                    "No existe esta asociación de compatibilidad");
        }

        compatibilidadRepository.deleteById(id);

    }
}
