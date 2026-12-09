package com.venta.sistema_pantallas.business.domain.services.catalogo.impl;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaResponseDto;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.domain.mappers.catalogo.ProductoPantallaMapper;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ProductoPantallaService;
import org.springframework.stereotype.Service;
import com.venta.sistema_pantallas.business.api.exceptions.ProductoPantallaNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.SkuDuplicadoException;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class ProductoPantallaImpl implements ProductoPantallaService {

    private final ProductoPantallaRepository productoPantallaRepository;
    private final ProductoPantallaMapper productoPantallaMapper;


    @Override
    @Transactional
    public ProductoPantallaResponseDto crear(ProductoPantallaRequestDto request) {

        // Verificar si el SKU ya existe
        boolean skuExiste = productoPantallaRepository.existsBySku(request.getSku());

        if (skuExiste) {
            throw new SkuDuplicadoException(request.getSku());
        }

        // Convertir el DTO en una entidad
        ProductoPantalla producto = productoPantallaMapper.toEntity(request);

        // Guardar el producto en la base de datos
        ProductoPantalla productoGuardado = productoPantallaRepository.save(producto);

        log.info("Producto registrado con ID {}", productoGuardado.getId());

        // Convertir la entidad guardada en DTO de respuesta
        return productoPantallaMapper.toResponseDto(productoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoPantallaResponseDto> listar() {
        return productoPantallaMapper.toResponseListDto(productoPantallaRepository.findAll());
    }


    @Override
    @Transactional
    public ProductoPantallaResponseDto buscarPorId(Long id) {

        ProductoPantalla producto = productoPantallaRepository.findById(id)
                .orElseThrow(() -> new ProductoPantallaNoEncontradoException(id));

        return productoPantallaMapper.toResponseDto(producto);
    }

    @Override
    @Transactional
    public ProductoPantallaResponseDto actualizar(Long id, ProductoPantallaRequestDto request) {

        ProductoPantalla producto = productoPantallaRepository.findById(id)
                .orElseThrow(() -> new ProductoPantallaNoEncontradoException(id));

        if (!producto.getSku().equals(request.getSku())
                && productoPantallaRepository.existsBySku(request.getSku())) {

            throw new SkuDuplicadoException(request.getSku());
        }

        productoPantallaMapper.updateEntity(request, producto);

        ProductoPantalla productoActualizado = productoPantallaRepository.save(producto);

        log.info("Producto actualizado con ID {}", id);

        return productoPantallaMapper.toResponseDto(productoActualizado);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {

        ProductoPantalla producto = productoPantallaRepository.findById(id)
                .orElseThrow(() -> new ProductoPantallaNoEncontradoException(id));

        productoPantallaRepository.delete(producto);

        log.info("Producto eliminado con ID {}", id);
    }
}
