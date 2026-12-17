package com.venta.sistema_pantallas.business.domain.services.comercial.impl;

import com.venta.sistema_pantallas.business.api.dtos.comercial.*;
import com.venta.sistema_pantallas.business.api.exceptions.ClienteNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ConflictoNegocioException;
import com.venta.sistema_pantallas.business.api.exceptions.RecursoNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ReglaNegocioException;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.data.entities.comercial.*;
import com.venta.sistema_pantallas.business.data.entities.enums.*;
import com.venta.sistema_pantallas.business.data.entities.seguridad.Usuario;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.*;
import com.venta.sistema_pantallas.business.data.repositories.seguridad.UsuarioRepository;
import com.venta.sistema_pantallas.business.domain.mappers.comercial.SalidaCondicionMapper;
import com.venta.sistema_pantallas.business.domain.services.catalogo.InventarioService;
import com.venta.sistema_pantallas.business.domain.services.comercial.SalidaCondicionService;
import com.venta.sistema_pantallas.business.domain.utils.PaginacionHelper;
import com.venta.sistema_pantallas.security.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalidaCondicionServiceImpl implements SalidaCondicionService {

    private static final List<String> CAMPOS_ORDENAMIENTO = List.of(
            "idSalida", "fechaSalida", "fechaLimiteRetorno", "estado", "montoGarantiaPrevia"
    );

    private final SalidaCondicionRepository salidaCondicionRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoPantallaRepository productoPantallaRepository;
    private final TurnoCajaRepository turnoCajaRepository;
    private final VentaRepository ventaRepository;
    private final LineaCreditoRepository lineaCreditoRepository;
    private final CuentaPorCobrarRepository cuentaPorCobrarRepository;
    private final PagoRepository pagoRepository;
    private final InventarioService inventarioService;
    private final SalidaCondicionMapper salidaCondicionMapper;
    private final UsuarioActualService usuarioActualService;

    @Override
    @Transactional
    public SalidaCondicionResponseDto registrar(SalidaCondicionRequestDto request) {
        Cliente cliente = clienteRepository.findById(request.getIdCliente())
                .orElseThrow(() -> new ClienteNoEncontradoException(request.getIdCliente()));
        if (!Boolean.TRUE.equals(cliente.getEstado())) {
            throw new ReglaNegocioException("El cliente seleccionado se encuentra inactivo.");
        }

        if (salidaCondicionRepository.existsByClienteIdClienteAndEstado(
                cliente.getIdCliente(), EstadoSalidaCondicion.VENCIDA)) {
            throw new ConflictoNegocioException(
                    "El cliente tiene una salida a condición VENCIDA. Debe regularizarla antes de solicitar otra.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioActualService.obtenerIdUsuario())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + usuarioActualService.obtenerIdUsuario()));
        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new ReglaNegocioException("El usuario responsable se encuentra inactivo.");
        }

        int horasPlazo = request.getHorasPlazo() != null ? request.getHorasPlazo() : 24;
        if (horasPlazo < 1 || horasPlazo > 24) {
            throw new ReglaNegocioException("El plazo para salidas a condición debe estar entre 1 y 24 horas.");
        }

        boolean requierePagoPrevio = Boolean.TRUE.equals(request.getRequierePagoPrevio());
        BigDecimal montoGarantia = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        TurnoCaja turnoAbierto = null;

        if (requierePagoPrevio) {
            if (request.getMontoGarantiaPrevia() == null
                    || request.getMontoGarantiaPrevia().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ReglaNegocioException(
                        "Si requiere pago previo, el monto de garantía debe ser mayor a cero.");
            }
            if (request.getMedioPagoGarantia() == null
                    || request.getMedioPagoGarantia() == MedioPago.SALDO_CONSIGNACION) {
                throw new ReglaNegocioException(
                        "Debe indicar un medio de pago válido para la garantía previa (EFECTIVO, YAPE_PLIN o TRANSFERENCIA).");
            }
            if ((request.getMedioPagoGarantia() == MedioPago.YAPE_PLIN
                    || request.getMedioPagoGarantia() == MedioPago.TRANSFERENCIA)
                    && (request.getReferenciaGarantia() == null || request.getReferenciaGarantia().isBlank())) {
                throw new ReglaNegocioException(
                        "La garantía previa por " + request.getMedioPagoGarantia() + " requiere referencia de operación.");
            }
            turnoAbierto = turnoCajaRepository
                    .findFirstByUsuarioIdUsuarioAndEstadoOrderByFechaAperturaDesc(
                            usuario.getIdUsuario(), EstadoTurnoCaja.ABIERTO)
                    .orElseThrow(() -> new ReglaNegocioException(
                            "El usuario " + usuario.getUsername()
                                    + " debe tener un turno de caja ABIERTO para recibir depósitos de garantía."));

            montoGarantia = request.getMontoGarantiaPrevia().setScale(2, RoundingMode.HALF_UP);
        }

        LocalDateTime ahora = LocalDateTime.now();
        SalidaCondicion salida = SalidaCondicion.builder()
                .cliente(cliente)
                .usuario(usuario)
                .fechaSalida(ahora)
                .fechaLimiteRetorno(ahora.plusHours(horasPlazo))
                .requierePagoPrevio(requierePagoPrevio)
                .montoGarantiaPrevia(montoGarantia)
                .estado(EstadoSalidaCondicion.PENDIENTE)
                .build();

        Set<Long> productosVistos = new HashSet<>();
        for (DetalleSalidaCondicionRequestDto item : request.getDetalles()) {
            if (!productosVistos.add(item.getIdProducto())) {
                throw new ReglaNegocioException(
                        "El producto ID " + item.getIdProducto() + " está repetido en el detalle de la salida.");
            }

            ProductoPantalla producto = productoPantallaRepository.findById(item.getIdProducto())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No se encontró el producto con ID: " + item.getIdProducto()));
            if (!producto.isEstado()) {
                throw new ReglaNegocioException("El producto SKU " + producto.getSku() + " se encuentra inactivo.");
            }

            BigDecimal precioPactado = producto.getPrecioVenta().setScale(2, RoundingMode.HALF_UP);

            DetalleSalidaCondicion detalle = DetalleSalidaCondicion.builder()
                    .salidaCondicion(salida)
                    .producto(producto)
                    .cantidadEntregada(item.getCantidadEntregada())
                    .cantidadVendida(0)
                    .cantidadDevuelta(0)
                    .precioUnitarioPactado(precioPactado)
                    .resultadoCierre(ResultadoCierreCondicion.PENDIENTE)
                    .build();
            salida.getDetalles().add(detalle);
        }

        SalidaCondicion salidaGuardada = salidaCondicionRepository.save(salida);

        if (requierePagoPrevio && turnoAbierto != null) {
            Pago deposito = Pago.builder()
                    .turnoCaja(turnoAbierto)
                    .salidaCondicion(salidaGuardada)
                    .tipoOperacion(TipoOperacionPago.DEPOSITO_CONDICION)
                    .medioPago(request.getMedioPagoGarantia())
                    .monto(montoGarantia)
                    .referenciaOperacion(request.getReferenciaGarantia() != null
                            ? request.getReferenciaGarantia().trim()
                            : null)
                    .fechaPago(LocalDateTime.now())
                    .build();
            pagoRepository.save(deposito);
        }

        String referencia = "COND-" + salidaGuardada.getIdSalida();
        for (DetalleSalidaCondicion detalle : salidaGuardada.getDetalles()) {
            inventarioService.moverStock(
                    detalle.getProducto().getIdProducto(),
                    detalle.getCantidadEntregada(),
                    TipoStock.DISPONIBLE,
                    TipoStock.CONDICION,
                    TipoMovimiento.SALIDA_CONDICION,
                    referencia,
                    "Salida a condición #" + salidaGuardada.getIdSalida()
            );
        }

        log.info("Salida a condición #{} registrada para cliente ID {} (límite: {})",
                salidaGuardada.getIdSalida(), cliente.getIdCliente(), salidaGuardada.getFechaLimiteRetorno());

        return salidaCondicionMapper.toResponseDto(salidaGuardada);
    }

    @Override
    @Transactional(readOnly = true)
    public SalidaCondicionResponseDto buscarPorId(Long id) {
        SalidaCondicion salida = salidaCondicionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la salida a condición con ID: " + id));
        return salidaCondicionMapper.toResponseDto(salida);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SalidaCondicionResponseDto> listarPaginado(
            Long idCliente,
            EstadoSalidaCondicion estado,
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
                pagina, tamanio, ordenarPor, direccion, CAMPOS_ORDENAMIENTO, "idSalida");

        return salidaCondicionRepository
                .buscarPaginado(idCliente, estado, desde, hasta, pageable)
                .map(salidaCondicionMapper::toResponseDto);
    }

    @Override
    @Transactional
    public SalidaCondicionResponseDto cerrar(Long idSalida, CierreSalidaCondicionRequestDto request) {
        SalidaCondicion salida = salidaCondicionRepository.findByIdForUpdate(idSalida)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la salida a condición con ID: " + idSalida));

        if (salida.getEstado() == EstadoSalidaCondicion.CERRADA) {
            throw new ConflictoNegocioException("La salida a condición #" + idSalida + " ya se encuentra cerrada.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioActualService.obtenerIdUsuario())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + usuarioActualService.obtenerIdUsuario()));
        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new ReglaNegocioException("El usuario responsable se encuentra inactivo.");
        }

        Map<Long, CierreDetalleSalidaRequestDto> mapaCierre = new HashMap<>();
        for (CierreDetalleSalidaRequestDto item : request.getDetalles()) {
            if (mapaCierre.put(item.getIdDetalleSalida(), item) != null) {
                throw new ReglaNegocioException(
                        "El detalle ID " + item.getIdDetalleSalida() + " está repetido en el cierre.");
            }
        }

        if (mapaCierre.size() != salida.getDetalles().size()) {
            throw new ReglaNegocioException(
                    "Debe liquidar todos los ítems de la salida a condición (esperados: "
                            + salida.getDetalles().size() + ", enviados: " + mapaCierre.size() + ").");
        }

        BigDecimal totalVenta = BigDecimal.ZERO;
        List<DetalleSalidaCondicion> detallesVendidos = new ArrayList<>();
        String referenciaCondicion = "COND-" + salida.getIdSalida();

        for (DetalleSalidaCondicion detalle : salida.getDetalles()) {
            CierreDetalleSalidaRequestDto item = mapaCierre.get(detalle.getIdDetalleSalida());
            if (item == null) {
                throw new ReglaNegocioException(
                        "Falta liquidar el detalle ID " + detalle.getIdDetalleSalida() + ".");
            }

            int vendida = item.getCantidadVendida();
            int devuelta = item.getCantidadDevuelta();
            if (vendida + devuelta != detalle.getCantidadEntregada()) {
                throw new ReglaNegocioException(
                        "Para el detalle ID " + detalle.getIdDetalleSalida()
                                + ", cantidad vendida (" + vendida + ") + devuelta (" + devuelta
                                + ") debe ser igual a la cantidad entregada (" + detalle.getCantidadEntregada() + ").");
            }

            if (devuelta > 0 && !Boolean.TRUE.equals(item.getStickerIntactoVerificado())) {
                throw new ReglaNegocioException(
                        "No se puede devolver el producto SKU " + detalle.getProducto().getSku()
                                + " sin verificar que el sticker de garantía esté intacto (stickerIntactoVerificado = true).");
            }

            if (devuelta > 0) {
                inventarioService.moverStock(
                        detalle.getProducto().getIdProducto(),
                        devuelta,
                        TipoStock.CONDICION,
                        TipoStock.DISPONIBLE,
                        TipoMovimiento.DEVOLUCION_CONDICION,
                        referenciaCondicion,
                        "Devolución de salida a condición #" + salida.getIdSalida()
                );
            }

            if (vendida > 0) {
                BigDecimal subtotal = detalle.getPrecioUnitarioPactado()
                        .multiply(BigDecimal.valueOf(vendida))
                        .setScale(2, RoundingMode.HALF_UP);
                totalVenta = totalVenta.add(subtotal);
                detallesVendidos.add(detalle);
            }

            detalle.setCantidadVendida(vendida);
            detalle.setCantidadDevuelta(devuelta);
            detalle.setStickerIntactoVerificado(item.getStickerIntactoVerificado());
            if (vendida == detalle.getCantidadEntregada()) {
                detalle.setResultadoCierre(ResultadoCierreCondicion.VENDIDO);
            } else if (devuelta == detalle.getCantidadEntregada()) {
                detalle.setResultadoCierre(ResultadoCierreCondicion.DEVUELTO);
            } else {
                detalle.setResultadoCierre(ResultadoCierreCondicion.PARCIAL);
            }
        }

        totalVenta = totalVenta.setScale(2, RoundingMode.HALF_UP);
        BigDecimal garantiaPrevia = Boolean.TRUE.equals(salida.getRequierePagoPrevio())
                ? salida.getMontoGarantiaPrevia().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        Long idVentaGenerada = null;
        BigDecimal montoReembolsado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        if (totalVenta.compareTo(BigDecimal.ZERO) > 0) {
            if (request.getNumeroComprobante() == null || request.getNumeroComprobante().isBlank()) {
                throw new ReglaNegocioException(
                        "Debe indicar el número de comprobante para generar la venta de los productos vendidos.");
            }
            String comprobante = request.getNumeroComprobante().trim();
            if (ventaRepository.existsByNumeroComprobanteIgnoreCase(comprobante)) {
                throw new ConflictoNegocioException(
                        "Ya existe una venta registrada con el comprobante: " + comprobante);
            }
            if (request.getCondicionPago() == null) {
                throw new ReglaNegocioException("Debe indicar la condición de pago (CONTADO o CREDITO) para la venta.");
            }

            Venta venta = Venta.builder()
                    .numeroComprobante(comprobante)
                    .cliente(salida.getCliente())
                    .usuario(usuario)
                    .salidaOrigen(salida)
                    .fechaEmision(LocalDateTime.now())
                    .condicionPago(request.getCondicionPago())
                    .totalVenta(totalVenta)
                    .estado(EstadoVenta.EMITIDA)
                    .build();

            for (DetalleSalidaCondicion det : detallesVendidos) {
                BigDecimal subtotal = det.getPrecioUnitarioPactado()
                        .multiply(BigDecimal.valueOf(det.getCantidadVendida()))
                        .setScale(2, RoundingMode.HALF_UP);
                DetalleVenta dv = DetalleVenta.builder()
                        .venta(venta)
                        .producto(det.getProducto())
                        .cantidad(det.getCantidadVendida())
                        .precioUnitario(det.getPrecioUnitarioPactado())
                        .subtotal(subtotal)
                        .build();
                venta.getDetalles().add(dv);
            }

            Venta ventaGuardada;

            if (request.getCondicionPago() == CondicionPago.CONTADO) {
                TurnoCaja turnoAbierto = obtenerTurnoAbierto(usuario);
                ventaGuardada = ventaRepository.save(venta);

                BigDecimal cubiertoPorGarantia = garantiaPrevia.min(totalVenta).setScale(2, RoundingMode.HALF_UP);
                if (cubiertoPorGarantia.compareTo(BigDecimal.ZERO) > 0) {
                    Pago pagoGarantia = Pago.builder()
                            .turnoCaja(turnoAbierto)
                            .venta(ventaGuardada)
                            .tipoOperacion(TipoOperacionPago.PAGO_VENTA)
                            .medioPago(MedioPago.SALDO_CONSIGNACION)
                            .monto(cubiertoPorGarantia)
                            .referenciaOperacion(referenciaCondicion)
                            .fechaPago(LocalDateTime.now())
                            .build();
                    pagoRepository.save(pagoGarantia);
                }

                BigDecimal saldoPorCobrar = totalVenta.subtract(cubiertoPorGarantia).setScale(2, RoundingMode.HALF_UP);
                if (saldoPorCobrar.compareTo(BigDecimal.ZERO) > 0) {
                    if (request.getPagosAdicionales() == null || request.getPagosAdicionales().isEmpty()) {
                        throw new ReglaNegocioException(
                                "Falta cubrir " + saldoPorCobrar + " del total de la venta. Debe enviar pagosAdicionales.");
                    }
                    BigDecimal sumaAdicional = BigDecimal.ZERO;
                    for (PagoItemRequestDto pagoReq : request.getPagosAdicionales()) {
                        if (pagoReq.getMedioPago() == MedioPago.SALDO_CONSIGNACION) {
                            throw new ReglaNegocioException("No puede incluir SALDO_CONSIGNACION en pagosAdicionales.");
                        }
                        if ((pagoReq.getMedioPago() == MedioPago.YAPE_PLIN || pagoReq.getMedioPago() == MedioPago.TRANSFERENCIA)
                                && (pagoReq.getReferenciaOperacion() == null || pagoReq.getReferenciaOperacion().isBlank())) {
                            throw new ReglaNegocioException(
                                    "Los pagos por " + pagoReq.getMedioPago() + " requieren referencia de operación.");
                        }
                        sumaAdicional = sumaAdicional.add(pagoReq.getMonto().setScale(2, RoundingMode.HALF_UP));
                    }
                    if (sumaAdicional.compareTo(saldoPorCobrar) != 0) {
                        throw new ReglaNegocioException(
                                "La suma de pagosAdicionales (" + sumaAdicional
                                        + ") debe coincidir exactamente con el saldo pendiente (" + saldoPorCobrar + ").");
                    }
                    for (PagoItemRequestDto pagoReq : request.getPagosAdicionales()) {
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
                }

                BigDecimal excedente = garantiaPrevia.subtract(cubiertoPorGarantia).setScale(2, RoundingMode.HALF_UP);
                if (excedente.compareTo(BigDecimal.ZERO) > 0) {
                    registrarReembolso(turnoAbierto, salida, excedente,
                            request.getMedioPagoReembolso(), request.getReferenciaReembolso());
                    montoReembolsado = excedente;
                }
            } else {
                // Venta a CREDITO desde consignación
                Object unproxiedCliente = Hibernate.unproxy(salida.getCliente());
                if (!(unproxiedCliente instanceof ClientePunto clientePunto)) {
                    throw new ReglaNegocioException("Solo los clientes de tipo PUNTO pueden liquidar a CREDITO.");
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
                            "Crédito insuficiente. Disponible: " + disponible + ", total venta: " + totalVenta);
                }

                LocalDate fechaVenc = request.getFechaVencimiento() != null
                        ? request.getFechaVencimiento()
                        : LocalDate.now().plusDays(15);
                if (fechaVenc.isBefore(LocalDate.now())) {
                    throw new ReglaNegocioException("La fecha de vencimiento no puede ser anterior a hoy.");
                }

                lineaCredito.setSaldoUtilizado(
                        lineaCredito.getSaldoUtilizado().add(totalVenta).setScale(2, RoundingMode.HALF_UP));
                lineaCreditoRepository.save(lineaCredito);

                ventaGuardada = ventaRepository.save(venta);

                CuentaPorCobrar cxc = CuentaPorCobrar.builder()
                        .venta(ventaGuardada)
                        .cliente(clientePunto)
                        .montoOriginal(totalVenta)
                        .saldoPendiente(totalVenta)
                        .fechaVencimiento(fechaVenc)
                        .estado(EstadoCuentaPorCobrar.PENDIENTE)
                        .build();
                cuentaPorCobrarRepository.save(cxc);

                if (garantiaPrevia.compareTo(BigDecimal.ZERO) > 0) {
                    TurnoCaja turnoAbierto = obtenerTurnoAbierto(usuario);
                    registrarReembolso(turnoAbierto, salida, garantiaPrevia,
                            request.getMedioPagoReembolso(), request.getReferenciaReembolso());
                    montoReembolsado = garantiaPrevia;
                }
            }

            idVentaGenerada = ventaGuardada.getIdVenta();

            for (DetalleSalidaCondicion det : detallesVendidos) {
                inventarioService.moverStock(
                        det.getProducto().getIdProducto(),
                        det.getCantidadVendida(),
                        TipoStock.CONDICION,
                        null,
                        TipoMovimiento.VENTA,
                        ventaGuardada.getNumeroComprobante(),
                        "Venta generada desde salida a condición #" + salida.getIdSalida()
                );
            }
        } else if (garantiaPrevia.compareTo(BigDecimal.ZERO) > 0) {
            // 100% devuelto y hubo garantía previa -> reembolsar toda la garantía
            TurnoCaja turnoAbierto = obtenerTurnoAbierto(usuario);
            registrarReembolso(turnoAbierto, salida, garantiaPrevia,
                    request.getMedioPagoReembolso(), request.getReferenciaReembolso());
            montoReembolsado = garantiaPrevia;
        }

        salida.setEstado(EstadoSalidaCondicion.CERRADA);
        SalidaCondicion cerrada = salidaCondicionRepository.save(salida);

        log.info("Salida a condición #{} cerrada - Venta generada: {}, Reembolso: {}",
                idSalida, idVentaGenerada, montoReembolsado);

        SalidaCondicionResponseDto response = salidaCondicionMapper.toResponseDto(cerrada);
        response.setIdVentaGenerada(idVentaGenerada);
        response.setMontoReembolsado(montoReembolsado);
        return response;
    }

    @Override
    @Scheduled(fixedRate = 300_000)
    @Transactional
    public int marcarVencidas() {
        List<SalidaCondicion> expiradas = salidaCondicionRepository
                .findByEstadoAndFechaLimiteRetornoBefore(EstadoSalidaCondicion.PENDIENTE, LocalDateTime.now());

        if (expiradas.isEmpty()) {
            return 0;
        }

        for (SalidaCondicion salida : expiradas) {
            salida.setEstado(EstadoSalidaCondicion.VENCIDA);
        }
        salidaCondicionRepository.saveAll(expiradas);

        log.warn("Se marcaron {} salidas a condición como VENCIDAS por superar el plazo de retorno.", expiradas.size());
        return expiradas.size();
    }

    private TurnoCaja obtenerTurnoAbierto(Usuario usuario) {
        return turnoCajaRepository
                .findFirstByUsuarioIdUsuarioAndEstadoOrderByFechaAperturaDesc(
                        usuario.getIdUsuario(), EstadoTurnoCaja.ABIERTO)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El usuario " + usuario.getUsername() + " debe tener un turno de caja ABIERTO para esta operación."));
    }

    private void registrarReembolso(
            TurnoCaja turnoAbierto,
            SalidaCondicion salida,
            BigDecimal monto,
            MedioPago medioPago,
            String referencia
    ) {
        MedioPago medioFinal = medioPago != null ? medioPago : MedioPago.EFECTIVO;
        if (medioFinal == MedioPago.SALDO_CONSIGNACION) {
            throw new ReglaNegocioException("El medio de pago para reembolso no puede ser SALDO_CONSIGNACION.");
        }
        if ((medioFinal == MedioPago.YAPE_PLIN || medioFinal == MedioPago.TRANSFERENCIA)
                && (referencia == null || referencia.isBlank())) {
            throw new ReglaNegocioException("El reembolso por " + medioFinal + " requiere referencia de operación.");
        }

        Pago reembolso = Pago.builder()
                .turnoCaja(turnoAbierto)
                .salidaCondicion(salida)
                .tipoOperacion(TipoOperacionPago.REEMBOLSO_CONDICION)
                .medioPago(medioFinal)
                .monto(monto.setScale(2, RoundingMode.HALF_UP))
                .referenciaOperacion(referencia != null ? referencia.trim() : null)
                .fechaPago(LocalDateTime.now())
                .build();
        pagoRepository.save(reembolso);
    }
}
