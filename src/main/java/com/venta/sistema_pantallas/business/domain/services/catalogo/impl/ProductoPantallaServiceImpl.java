package com.venta.sistema_pantallas.business.domain.services.catalogo.impl;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoFichaResponseDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaResponseDto;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoCompatibilidadRepository;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.domain.mappers.catalogo.ProductoPantallaMapper;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ProductoPantallaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import com.venta.sistema_pantallas.business.api.exceptions.ProductoPantallaNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.SkuDuplicadoException;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Slf4j
@Service
@RequiredArgsConstructor
public class ProductoPantallaServiceImpl implements ProductoPantallaService {

    private final ProductoPantallaRepository productoPantallaRepository;
    private final ProductoPantallaMapper productoPantallaMapper;
    private final ProductoCompatibilidadRepository compatibilidadRepository;
    private final BitacoraService bitacoraService;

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

        log.info("Producto registrado con ID {}", productoGuardado.getIdProducto());

        // Convertir la entidad guardada en DTO de respuesta
        return productoPantallaMapper.toResponseDto(productoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoPantallaResponseDto> listar(boolean estado) {
        return productoPantallaMapper.toResponseListDto(productoPantallaRepository.findByEstado(estado));
    }


    @Override
    @Transactional(readOnly = true)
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
        BigDecimal precioAnterior = producto.getPrecioVenta();

        productoPantallaMapper.updateEntity(request, producto);
        if (precioAnterior.compareTo(request.getPrecioVenta()) != 0) {
            bitacoraService.registrar(BitacoraService.USUARIO_SISTEMA, "PRECIOS", "CAMBIO_PRECIO_VENTA",
                    producto.getSku() + ": S/ " + precioAnterior,
                    producto.getSku() + ": S/ " + request.getPrecioVenta(), null);
        }

        ProductoPantalla productoActualizado = productoPantallaRepository.save(producto);

        log.info("Producto actualizado con ID {}", id);

        return productoPantallaMapper.toResponseDto(productoActualizado);
    }


    @Override
    @Transactional
    public void desactivar(Long id) {
        ProductoPantalla producto = productoPantallaRepository.findById(id)
                .orElseThrow(() -> new ProductoPantallaNoEncontradoException(id));
        producto.setEstado(false);
        log.info("Producto desactivado con ID {}", id);
    }

    @Override
    @Transactional
    public void activar(Long id) {
        ProductoPantalla producto = productoPantallaRepository.findById(id)
                .orElseThrow(() -> new ProductoPantallaNoEncontradoException(id));
        producto.setEstado(true);
        log.info("Producto activado con ID {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductoFichaResponseDto> buscar(String texto, boolean estado,
                                                 int pagina, int tamanio, String ordenarPor, String direccion) {

        Sort sort = direccion.equalsIgnoreCase("desc")
                ? Sort.by(ordenarPor).descending()
                : Sort.by(ordenarPor).ascending();
        Pageable pageable = PageRequest.of(pagina, tamanio, sort);

        Page<ProductoPantalla> productos = productoPantallaRepository.buscar(texto, estado, pageable);

        List<Long> ids = productos.getContent().stream().map(ProductoPantalla::getIdProducto).toList();

        // Una sola consulta para traer los modelos de TODOS los productos de la página
        Map<Long, List<String>> modelosPorProducto = ids.isEmpty()
                ? Map.of()
                : compatibilidadRepository.buscarPorProductos(ids).stream()
                .collect(Collectors.groupingBy(
                        pc -> pc.getId().getIdProducto(),
                        Collectors.mapping(pc -> pc.getModelo().getNombreModelo(), Collectors.toList())));

        return productos.map(p -> new ProductoFichaResponseDto(
                p.getIdProducto(), p.getSku(), p.getMarca(), p.getNombreBase(), p.getCalidad(),
                p.isTieneMarco(), p.getPrecioVenta(), p.getStockDisponible(), p.getStockCondicion(),
                modelosPorProducto.getOrDefault(p.getIdProducto(), List.of())));
    }
}
