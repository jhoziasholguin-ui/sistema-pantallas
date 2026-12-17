package com.venta.sistema_pantallas.business.domain.services.comercial.impl;

import com.venta.sistema_pantallas.business.api.dtos.comercial.DetalleVentaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.PagoItemRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.VentaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.VentaResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.ClienteNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ConflictoNegocioException;
import com.venta.sistema_pantallas.business.api.exceptions.RecursoNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ReglaNegocioException;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ServicioInstalacion;
import com.venta.sistema_pantallas.business.data.entities.comercial.*;
import com.venta.sistema_pantallas.business.data.entities.enums.*;
import com.venta.sistema_pantallas.business.data.entities.seguridad.Usuario;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ServicioInstalacionRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.*;
import com.venta.sistema_pantallas.business.data.repositories.seguridad.UsuarioRepository;
import com.venta.sistema_pantallas.business.domain.mappers.comercial.VentaMapper;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import com.venta.sistema_pantallas.business.domain.services.catalogo.InventarioService;
import com.venta.sistema_pantallas.business.domain.services.comercial.VentaService;
import com.venta.sistema_pantallas.business.domain.utils.PaginacionHelper;
import com.venta.sistema_pantallas.security.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VentaServiceImpl implements VentaService {

    private static final List<String> CAMPOS_ORDENAMIENTO = List.of(
            "idVenta", "fechaEmision", "totalVenta", "condicionPago", "estado", "numeroComprobante"
    );

    private final VentaRepository ventaRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoPantallaRepository productoPantallaRepository;
    private final ServicioInstalacionRepository servicioInstalacionRepository;
    private final TurnoCajaRepository turnoCajaRepository;
    private final LineaCreditoRepository lineaCreditoRepository;
    private final CuentaPorCobrarRepository cuentaPorCobrarRepository;
    private final PagoRepository pagoRepository;
    private final InventarioService inventarioService;
    private final BitacoraService bitacoraService;
    private final VentaMapper ventaMapper;
    private final UsuarioActualService usuarioActualService;

    @Override
    @Transactional
    public VentaResponseDto registrar(VentaRequestDto request) {
        String comprobante = request.getNumeroComprobante().trim();
        if (ventaRepository.existsByNumeroComprobanteIgnoreCase(comprobante)) {
            throw new ConflictoNegocioException("Ya existe una venta registrada con el comprobante: " + comprobante);
        }

        Cliente cliente = clienteRepository.findById(request.getIdCliente())
                .orElseThrow(() -> new ClienteNoEncontradoException(request.getIdCliente()));
        if (!Boolean.TRUE.equals(cliente.getEstado())) {
            throw new ReglaNegocioException("El cliente seleccionado se encuentra inactivo.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioActualService.obtenerIdUsuario())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + usuarioActualService.obtenerIdUsuario()));
        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new ReglaNegocioException("El usuario vendedor se encuentra inactivo.");
        }

        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new ReglaNegocioException("La venta debe contener al menos un producto o servicio.");
        }

        Venta venta = Venta.builder()
                .numeroComprobante(comprobante)
                .cliente(cliente)
                .usuario(usuario)
                .fechaEmision(LocalDateTime.now())
                .condicionPago(request.getCondicionPago())
                .estado(EstadoVenta.EMITIDA)
                .totalVenta(BigDecimal.ZERO)
                .build();

        BigDecimal totalVenta = BigDecimal.ZERO;

        for (DetalleVentaRequestDto item : request.getDetalles()) {
            boolean tieneProducto = item.getIdProducto() != null;
            boolean tieneServicio = item.getIdServicio() != null;
            if (tieneProducto == tieneServicio) {
                throw new ReglaNegocioException(
                        "Cada detalle de venta debe indicar exclusivamente un producto o un servicio, no ambos ni ninguno.");
            }
            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new ReglaNegocioException("La cantidad en el detalle debe ser mayor a cero.");
            }

            DetalleVenta detalle;
            ProductoPantalla producto;
            if (tieneProducto) {
                producto = productoPantallaRepository.findById(item.getIdProducto())
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "No se encontró el producto con ID: " + item.getIdProducto()));
                if (!producto.isEstado()) {
                    throw new ReglaNegocioException("El producto SKU " + producto.getSku() + " se encuentra inactivo.");
                }

                BigDecimal precio = producto.getPrecioVenta().setScale(2, RoundingMode.HALF_UP);
                BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(item.getCantidad()))
                        .setScale(2, RoundingMode.HALF_UP);

                detalle = DetalleVenta.builder()
                        .venta(venta)
                        .producto(producto)
                        .cantidad(item.getCantidad())
                        .precioUnitario(precio)
                        .subtotal(subtotal)
                        .build();
            } else {
                ServicioInstalacion servicio = servicioInstalacionRepository.findById(item.getIdServicio())
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "No se encontró el servicio de instalación con ID: " + item.getIdServicio()));
                if (!servicio.isEstado()) {
                    throw new ReglaNegocioException("El servicio '" + servicio.getNombre() + "' se encuentra inactivo.");
                }

                BigDecimal precio = servicio.getPrecio().setScale(2, RoundingMode.HALF_UP);

                BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(item.getCantidad()))
                        .setScale(2, RoundingMode.HALF_UP);

                detalle = DetalleVenta.builder()
                        .venta(venta)
                        .servicio(servicio)
                        .cantidad(item.getCantidad())
                        .precioUnitario(precio)
                        .subtotal(subtotal)
                        .build();
            }

            venta.getDetalles().add(detalle);
            totalVenta = totalVenta.add(detalle.getSubtotal());
        }

        totalVenta = totalVenta.setScale(2, RoundingMode.HALF_UP);
        if (totalVenta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El total de la venta debe ser mayor a cero.");
        }
        venta.setTotalVenta(totalVenta);

        Venta ventaGuardada;

        if (request.getCondicionPago() == CondicionPago.CONTADO) {
            TurnoCaja turnoAbierto = turnoCajaRepository
                    .findFirstByUsuarioIdUsuarioAndEstadoOrderByFechaAperturaDesc(
                            usuario.getIdUsuario(), EstadoTurnoCaja.ABIERTO)
                    .orElseThrow(() -> new ReglaNegocioException(
                            "El usuario " + usuario.getUsername() + " debe tener un turno de caja ABIERTO para registrar ventas al contado."));

            if (request.getPagos() == null || request.getPagos().isEmpty()) {
                throw new ReglaNegocioException("Una venta al CONTADO requiere al menos un pago registrado.");
            }

            BigDecimal sumaPagos = BigDecimal.ZERO;
            for (PagoItemRequestDto pagoReq : request.getPagos()) {
                if (pagoReq.getMedioPago() == MedioPago.SALDO_CONSIGNACION) {
                    throw new ReglaNegocioException(
                            "El medio de pago SALDO_CONSIGNACION solo es válido al liquidar una salida a condición.");
                }
                if ((pagoReq.getMedioPago() == MedioPago.YAPE_PLIN || pagoReq.getMedioPago() == MedioPago.TRANSFERENCIA)
                        && (pagoReq.getReferenciaOperacion() == null || pagoReq.getReferenciaOperacion().isBlank())) {
                    throw new ReglaNegocioException(
                            "Los pagos por " + pagoReq.getMedioPago() + " requieren número de referencia de operación.");
                }
                sumaPagos = sumaPagos.add(pagoReq.getMonto().setScale(2, RoundingMode.HALF_UP));
            }

            if (sumaPagos.compareTo(totalVenta) != 0) {
                throw new ReglaNegocioException(
                        "La suma de los pagos (" + sumaPagos + ") debe coincidir exactamente con el total de la venta (" + totalVenta + ").");
            }

            ventaGuardada = ventaRepository.save(venta);

            for (PagoItemRequestDto pagoReq : request.getPagos()) {
                Pago pago = Pago.builder()
                        .turnoCaja(turnoAbierto)
                        .venta(ventaGuardada)
                        .tipoOperacion(TipoOperacionPago.PAGO_VENTA)
                        .medioPago(pagoReq.getMedioPago())
                        .monto(pagoReq.getMonto().setScale(2, RoundingMode.HALF_UP))
                        .referenciaOperacion(pagoReq.getReferenciaOperacion() != null
                                ? pagoReq.getReferenciaOperacion().trim()
                                : null)
                        .fechaPago(LocalDateTime.now())
                        .build();
                pagoRepository.save(pago);
            }
        } else {
            // Venta a CREDITO: exclusiva para ClientePunto con LineaCredito ACTIVA y saldo suficiente
            Object unproxiedCliente = Hibernate.unproxy(cliente);
            if (!(unproxiedCliente instanceof ClientePunto clientePunto)) {
                throw new ReglaNegocioException("Solo los clientes de tipo PUNTO pueden realizar compras a CREDITO.");
            }

            LineaCredito lineaCredito = lineaCreditoRepository
                    .findByClientePuntoIdForUpdate(clientePunto.getIdCliente())
                    .orElseThrow(() -> new ReglaNegocioException(
                            "El cliente PUNTO no cuenta con una línea de crédito aprobada."));

            if (lineaCredito.getEstado() != EstadoLineaCredito.ACTIVA) {
                throw new ReglaNegocioException("La línea de crédito del cliente se encuentra SUSPENDIDA.");
            }

            BigDecimal disponible = lineaCredito.getMontoMaximo().subtract(lineaCredito.getSaldoUtilizado());
            if (disponible.compareTo(totalVenta) < 0) {
                throw new ReglaNegocioException(
                        "Crédito insuficiente. Disponible: " + disponible + ", total de venta: " + totalVenta);
            }

            LocalDate fechaVencimiento = request.getFechaVencimiento() != null
                    ? request.getFechaVencimiento()
                    : LocalDate.now().plusDays(15);
            if (fechaVencimiento.isBefore(LocalDate.now())) {
                throw new ReglaNegocioException("La fecha de vencimiento del crédito no puede ser anterior a hoy.");
            }

            lineaCredito.setSaldoUtilizado(lineaCredito.getSaldoUtilizado().add(totalVenta).setScale(2, RoundingMode.HALF_UP));
            lineaCreditoRepository.save(lineaCredito);

            ventaGuardada = ventaRepository.save(venta);

            CuentaPorCobrar cxc = CuentaPorCobrar.builder()
                    .venta(ventaGuardada)
                    .cliente(clientePunto)
                    .montoOriginal(totalVenta)
                    .saldoPendiente(totalVenta)
                    .fechaVencimiento(fechaVencimiento)
                    .estado(EstadoCuentaPorCobrar.PENDIENTE)
                    .build();
            CuentaPorCobrar cxcGuardada = cuentaPorCobrarRepository.save(cxc);
            ventaGuardada.setCuentaPorCobrar(cxcGuardada);
        }

        // Descontar stock y registrar Kardex atómicamente vía InventarioService
        for (DetalleVenta detalle : ventaGuardada.getDetalles()) {
            if (detalle.getProducto() != null) {
                inventarioService.moverStock(
                        detalle.getProducto().getIdProducto(),
                        detalle.getCantidad(),
                        TipoStock.DISPONIBLE,
                        null,
                        TipoMovimiento.VENTA,
                        ventaGuardada.getNumeroComprobante(),
                        "Venta #" + ventaGuardada.getIdVenta() + " (" + ventaGuardada.getCondicionPago() + ")"
                );
            }
        }

        log.info("Venta #{} ({}) emitida por {} - Total: {} ({})",
                ventaGuardada.getIdVenta(), ventaGuardada.getNumeroComprobante(),
                usuario.getUsername(), ventaGuardada.getTotalVenta(), ventaGuardada.getCondicionPago());

        return ventaMapper.toResponseDto(ventaGuardada);
    }

    @Override
    @Transactional(readOnly = true)
    public VentaResponseDto buscarPorId(Long id) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la venta con ID: " + id));
        return ventaMapper.toResponseDto(venta);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VentaResponseDto> listarPaginado(
            Long idCliente,
            CondicionPago condicionPago,
            EstadoVenta estado,
            LocalDateTime desde,
            LocalDateTime hasta,
            int pagina,
            int tamanio,
            String ordenarPor,
            String direccion
    ) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ReglaNegocioException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'.");
        }

        Pageable pageable = PaginacionHelper.crearPageable(
                pagina, tamanio, ordenarPor, direccion, CAMPOS_ORDENAMIENTO, "idVenta");

        return ventaRepository
                .buscarPaginado(idCliente, condicionPago, estado, desde, hasta, pageable)
                .map(ventaMapper::toResponseDto);
    }

    @Override
    @Transactional
    public VentaResponseDto anular(Long idVenta, Long idUsuario, String motivo) {
        Venta venta = ventaRepository.findById(idVenta)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la venta con ID: " + idVenta));

        if (venta.getEstado() == EstadoVenta.ANULADA) {
            throw new ConflictoNegocioException("La venta #" + idVenta + " ya se encuentra anulada.");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el usuario con ID: " + idUsuario));

        if (venta.getCondicionPago() == CondicionPago.CREDITO) {
            CuentaPorCobrar cxc = cuentaPorCobrarRepository.findByVentaIdForUpdate(idVenta)
                    .orElseThrow(() -> new ReglaNegocioException("No se encontró la cuenta por cobrar asociada a esta venta a crédito."));

            if (cxc.getSaldoPendiente().compareTo(cxc.getMontoOriginal()) < 0) {
                throw new ReglaNegocioException(
                        "No se puede anular una venta a crédito que ya tiene abonos registrados.");
            }

            LineaCredito lineaCredito = lineaCreditoRepository
                    .findByClientePuntoIdForUpdate(venta.getCliente().getIdCliente())
                    .orElseThrow(() -> new ReglaNegocioException("No se encontró la línea de crédito del cliente."));

            BigDecimal nuevoSaldoUtilizado = lineaCredito.getSaldoUtilizado().subtract(cxc.getSaldoPendiente());
            if (nuevoSaldoUtilizado.compareTo(BigDecimal.ZERO) < 0) {
                nuevoSaldoUtilizado = BigDecimal.ZERO;
            }
            lineaCredito.setSaldoUtilizado(nuevoSaldoUtilizado.setScale(2, RoundingMode.HALF_UP));
            lineaCreditoRepository.save(lineaCredito);

            cxc.setSaldoPendiente(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            cxc.setEstado(EstadoCuentaPorCobrar.PAGADA);
            cuentaPorCobrarRepository.save(cxc);
        }

        String motivoFinal = (motivo != null && !motivo.isBlank())
                ? "Anulación de venta #" + idVenta + ": " + motivo.trim()
                : "Anulación de venta #" + idVenta;

        for (DetalleVenta detalle : venta.getDetalles()) {
            if (detalle.getProducto() != null) {
                inventarioService.moverStock(
                        detalle.getProducto().getIdProducto(),
                        detalle.getCantidad(),
                        null,
                        TipoStock.DISPONIBLE,
                        TipoMovimiento.AJUSTE_INVENTARIO,
                        venta.getNumeroComprobante(),
                        motivoFinal
                );
            }
        }

        venta.setEstado(EstadoVenta.ANULADA);
        Venta anulada = ventaRepository.save(venta);

        bitacoraService.registrar(
                usuario.getIdUsuario(),
                "VENTAS",
                "ANULACION_VENTA",
                "venta=" + venta.getNumeroComprobante() + ", estado=EMITIDA, total=" + venta.getTotalVenta(),
                "estado=ANULADA",
                motivoFinal
        );

        log.info("Venta #{} anulada por usuario {}", idVenta, usuario.getUsername());
        return ventaMapper.toResponseDto(anulada);
    }
}
