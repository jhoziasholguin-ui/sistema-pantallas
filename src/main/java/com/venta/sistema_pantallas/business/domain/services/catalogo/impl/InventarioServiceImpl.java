package com.venta.sistema_pantallas.business.domain.services.catalogo.impl;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.MovimientoInventarioResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.ProductoPantallaNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.StockInsuficienteException;
import com.venta.sistema_pantallas.business.data.entities.catalogo.MovimientoInventario;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoMovimiento;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoStock;
import com.venta.sistema_pantallas.business.data.entities.seguridad.Usuario;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.MovimientoInventarioRepository;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.data.repositories.seguridad.UsuarioRepository;
import com.venta.sistema_pantallas.business.domain.services.catalogo.InventarioService;
import com.venta.sistema_pantallas.security.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventarioServiceImpl implements InventarioService {



    private final UsuarioActualService usuarioActualService;
    private final UsuarioRepository usuarioRepository;
    private final ProductoPantallaRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    @Override
    @Transactional
    public ProductoPantalla registrarIngreso(Long idProducto, int cantidad, BigDecimal costoUnitario, String referencia) {
        validarCantidad(cantidad);
        ProductoPantalla producto = bloquearProducto(idProducto);
        producto.setCostoPromedioCompra(
                calcularCostoPromedio(producto, cantidad, costoUnitario));

        aplicarMovimiento(producto, cantidad, null, TipoStock.DISPONIBLE,
                TipoMovimiento.INGRESO, costoUnitario, referencia, "Ingreso de mercadería");

        return producto;
    }

    @Override
    @Transactional
    public void moverStock(Long idProducto, int cantidad, TipoStock origen, TipoStock destino, TipoMovimiento tipo, String referencia, String motivo) {
        validarCantidad(cantidad);
        if (origen == null && destino == null) {
            throw new IllegalArgumentException("Un movimiento necesita origen o destino");
        }
        ProductoPantalla producto = bloquearProducto(idProducto);
        aplicarMovimiento(producto, cantidad, origen, destino, tipo,
                producto.getCostoPromedioCompra(), referencia, motivo);
    }

    // ---------- métodos privados ----------

    private ProductoPantalla bloquearProducto(Long idProducto) {
        return productoRepository.buscarParaActualizar(idProducto)
                .orElseThrow(() -> new ProductoPantallaNoEncontradoException(idProducto));
    }

    private void validarCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
    }

    private void aplicarMovimiento(ProductoPantalla producto, int cantidad,
                                   TipoStock origen, TipoStock destino,
                                   TipoMovimiento tipo, BigDecimal costoUnitario,
                                   String referencia, String motivo) {
        if (origen != null) {
            int actual = obtenerStock(producto, origen);
            if (actual < cantidad) {
                throw new StockInsuficienteException(producto.getSku(), origen, actual, cantidad);
            }
            cambiarStock(producto, origen, -cantidad);
        }
        if (destino != null) {
            cambiarStock(producto, destino, cantidad);
        }

        productoRepository.save(producto);

        Long usuarioId = usuarioActualService.obtenerIdUsuario();
        Usuario usuario = usuarioRepository.getReferenceById(usuarioId);

        movimientoRepository.save(MovimientoInventario.builder()
                .producto(producto)
                .tipoMovimiento(tipo)
                .cantidad(cantidad)
                .stockOrigen(origen)
                .stockDestino(destino)
                .costoUnitario(costoUnitario)
                .fechaMovimiento(LocalDateTime.now())
                .motivo(motivo)
                .referencia(referencia)
                .usuario(usuario)
                .build());

        log.info("Movimiento {} de {} unidad(es) del producto {}", tipo, cantidad, producto.getSku());
    }

    private int obtenerStock(ProductoPantalla producto, TipoStock tipo) {
        return switch (tipo) {
            case DISPONIBLE -> producto.getStockDisponible();
            case CONDICION -> producto.getStockCondicion();
            case CUARENTENA -> producto.getStockCuarentena();
        };
    }

    private void cambiarStock(ProductoPantalla producto, TipoStock tipo, int delta) {
        switch (tipo) {
            case DISPONIBLE -> producto.setStockDisponible(producto.getStockDisponible() + delta);
            case CONDICION -> producto.setStockCondicion(producto.getStockCondicion() + delta);
            case CUARENTENA -> producto.setStockCuarentena(producto.getStockCuarentena() + delta);
        }
    }

    private BigDecimal calcularCostoPromedio(ProductoPantalla producto, int cantidad,
                                             BigDecimal costoNuevo) {
        int stockPropio = producto.getStockDisponible() + producto.getStockCondicion();
        BigDecimal costoActual = producto.getCostoPromedioCompra();

        if (costoActual == null || stockPropio == 0) {
            return costoNuevo.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal valorActual = costoActual.multiply(BigDecimal.valueOf(stockPropio));
        BigDecimal valorNuevo = costoNuevo.multiply(BigDecimal.valueOf(cantidad));

        return valorActual.add(valorNuevo)
                .divide(BigDecimal.valueOf(stockPropio + cantidad), 2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional
    public void ajustarStock(Long idProducto, TipoStock tipo, int cantidadReal,
                             String motivo, String referencia) {
        if (cantidadReal < 0) {
            throw new IllegalArgumentException("La cantidad real no puede ser negativa");
        }
        ProductoPantalla producto = bloquearProducto(idProducto);
        int diferencia = cantidadReal - obtenerStock(producto, tipo);
        if (diferencia == 0) {
            return;
        }
        aplicarMovimiento(producto, Math.abs(diferencia),
                diferencia < 0 ? tipo : null,   // faltante: sale de ese stock
                diferencia > 0 ? tipo : null,   // sobrante: entra a ese stock
                TipoMovimiento.AJUSTE_INVENTARIO, producto.getCostoPromedioCompra(), referencia, motivo);
    }
    @Override
    @Transactional(readOnly = true)
    public Page<MovimientoInventarioResponseDto> listarMovimientos(Long idProducto, int pagina, int tamanio) {
        if (!productoRepository.existsById(idProducto)) {
            throw new ProductoPantallaNoEncontradoException(idProducto);
        }
        return movimientoRepository.buscarPorProducto(idProducto, PageRequest.of(pagina, tamanio))
                .map(m -> new MovimientoInventarioResponseDto(m.getIdMovimiento(), m.getTipoMovimiento(),
                        m.getCantidad(), m.getStockOrigen(), m.getStockDestino(), m.getCostoUnitario(),
                        m.getFechaMovimiento(), m.getMotivo(), m.getReferencia()));
    }


}
