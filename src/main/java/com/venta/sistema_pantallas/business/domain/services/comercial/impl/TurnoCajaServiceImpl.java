package com.venta.sistema_pantallas.business.domain.services.comercial.impl;

import com.venta.sistema_pantallas.business.api.dtos.comercial.AperturaTurnoRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.CierreTurnoRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.TurnoCajaResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.ConflictoNegocioException;
import com.venta.sistema_pantallas.business.api.exceptions.RecursoNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ReglaNegocioException;
import com.venta.sistema_pantallas.business.data.entities.comercial.Pago;
import com.venta.sistema_pantallas.business.data.entities.comercial.TurnoCaja;
import com.venta.sistema_pantallas.business.data.entities.enums.EstadoTurnoCaja;
import com.venta.sistema_pantallas.business.data.entities.enums.MedioPago;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoOperacionPago;
import com.venta.sistema_pantallas.business.data.entities.seguridad.Usuario;
import com.venta.sistema_pantallas.business.data.repositories.comercial.PagoRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.TurnoCajaRepository;
import com.venta.sistema_pantallas.business.data.repositories.seguridad.UsuarioRepository;
import com.venta.sistema_pantallas.business.domain.mappers.comercial.TurnoCajaMapper;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import com.venta.sistema_pantallas.business.domain.services.comercial.TurnoCajaService;
import com.venta.sistema_pantallas.business.domain.utils.PaginacionHelper;
import com.venta.sistema_pantallas.security.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TurnoCajaServiceImpl implements TurnoCajaService {

    private static final List<String> CAMPOS_ORDENAMIENTO = List.of(
            "idTurno", "fechaApertura", "fechaCierre", "estado", "montoApertura"
    );

    private final TurnoCajaRepository turnoCajaRepository;
    private final PagoRepository pagoRepository;
    private final UsuarioRepository usuarioRepository;
    private final TurnoCajaMapper turnoCajaMapper;
    private final UsuarioActualService usuarioActualService;
    private final BitacoraService bitacoraService;

    @Override
    @Transactional
    public TurnoCajaResponseDto abrirTurno(AperturaTurnoRequestDto request) {
        Usuario usuario = usuarioRepository.findById(usuarioActualService.obtenerIdUsuario())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + usuarioActualService.obtenerIdUsuario()));

        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new ReglaNegocioException("El usuario se encuentra inactivo y no puede abrir turno de caja.");
        }

        if (turnoCajaRepository.existsByUsuarioIdUsuarioAndEstado(usuario.getIdUsuario(), EstadoTurnoCaja.ABIERTO)) {
            throw new ConflictoNegocioException(
                    "El usuario " + usuario.getUsername() + " ya tiene un turno de caja ABIERTO.");
        }

        TurnoCaja turno = TurnoCaja.builder()
                .usuario(usuario)
                .fechaApertura(LocalDateTime.now())
                .montoApertura(request.getMontoApertura().setScale(2, RoundingMode.HALF_UP))
                .estado(EstadoTurnoCaja.ABIERTO)
                .build();

        TurnoCaja guardado = turnoCajaRepository.save(turno);
        log.info("Turno de caja #{} abierto por usuario {} con monto {}",
                guardado.getIdTurno(), usuario.getUsername(), guardado.getMontoApertura());

        return construirResumen(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public TurnoCajaResponseDto obtenerTurnoActual(Long idUsuario) {
        TurnoCaja turno = turnoCajaRepository
                .findFirstByUsuarioIdUsuarioAndEstadoOrderByFechaAperturaDesc(idUsuario, EstadoTurnoCaja.ABIERTO)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El usuario con ID " + idUsuario + " no tiene un turno de caja abierto."));

        return construirResumen(turno);
    }

    @Override
    @Transactional(readOnly = true)
    public TurnoCajaResponseDto buscarPorId(Long idTurno) {
        TurnoCaja turno = turnoCajaRepository.findById(idTurno)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el turno de caja con ID: " + idTurno));
        return construirResumen(turno);
    }

    @Override
    @Transactional
    public TurnoCajaResponseDto cerrarTurno(Long idTurno, CierreTurnoRequestDto request) {
        TurnoCaja turno = turnoCajaRepository.findById(idTurno)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el turno de caja con ID: " + idTurno));

        if (turno.getEstado() == EstadoTurnoCaja.CERRADO) {
            throw new ConflictoNegocioException("El turno de caja #" + idTurno + " ya se encuentra cerrado.");
        }

        Long idUsuarioActual = usuarioActualService.obtenerIdUsuario();
        if (!turno.getUsuario().getIdUsuario().equals(idUsuarioActual) && !usuarioActualService.esAdministrador()) {
            throw new AccessDeniedException("Solo el usuario dueño del turno o un ADMINISTRADOR puede cerrarlo.");
        }

        ResumenPagos resumen = calcularResumenPagos(turno);
        BigDecimal efectivoTeorico = turno.getMontoApertura()
                .add(resumen.efectivoIngresos)
                .subtract(resumen.efectivoReembolsos)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal fisicoDeclarado = request.getEfectivoFisicoDeclarado().setScale(2, RoundingMode.HALF_UP);
        BigDecimal diferencia = fisicoDeclarado.subtract(efectivoTeorico).setScale(2, RoundingMode.HALF_UP);

        String observacion = request.getObservacionDescuadre() != null
                ? request.getObservacionDescuadre().trim()
                : null;
        if (diferencia.compareTo(BigDecimal.ZERO) != 0 && (observacion == null || observacion.isBlank())) {
            throw new ReglaNegocioException(
                    "Existe una diferencia de arqueo de " + diferencia
                            + ". Debe registrar obligatoriamente una observación de descuadre.");
        }

        turno.setFechaCierre(LocalDateTime.now());
        turno.setEfectivoTeorico(efectivoTeorico);
        turno.setEfectivoFisicoDeclarado(fisicoDeclarado);
        turno.setDiferenciaArqueo(diferencia);
        turno.setObservacionDescuadre(observacion != null && !observacion.isBlank() ? observacion : null);
        turno.setEstado(EstadoTurnoCaja.CERRADO);

        TurnoCaja cerrado = turnoCajaRepository.save(turno);

        if (diferencia.compareTo(BigDecimal.ZERO) != 0) {
            bitacoraService.registrar(
                    idUsuarioActual,
                    "CAJA",
                    "DESCUADRE_CIERRE_CAJA",
                    "turnoId=" + idTurno + ", efectivoTeorico=" + efectivoTeorico,
                    "efectivoFisicoDeclarado=" + fisicoDeclarado + ", diferencia=" + diferencia,
                    observacion
            );
        }

        log.info("Turno de caja #{} cerrado - Teórico: {}, Físico: {}, Diferencia: {}",
                idTurno, efectivoTeorico, fisicoDeclarado, diferencia);

        return construirResumenConDatos(cerrado, resumen);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TurnoCajaResponseDto> listarPaginado(
            Long idUsuario,
            EstadoTurnoCaja estado,
            int pagina,
            int tamanio,
            String ordenarPor,
            String direccion
    ) {
        Pageable pageable = PaginacionHelper.crearPageable(
                pagina, tamanio, ordenarPor, direccion, CAMPOS_ORDENAMIENTO, "idTurno");

        return turnoCajaRepository
                .buscarPaginado(idUsuario, estado, pageable)
                .map(this::construirResumen);
    }

    private TurnoCajaResponseDto construirResumen(TurnoCaja turno) {
        ResumenPagos resumen = calcularResumenPagos(turno);
        return construirResumenConDatos(turno, resumen);
    }

    private TurnoCajaResponseDto construirResumenConDatos(TurnoCaja turno, ResumenPagos resumen) {
        TurnoCajaResponseDto dto = turnoCajaMapper.toResponseDto(turno);
        dto.setTotalEfectivoIngresos(resumen.efectivoIngresos);
        dto.setTotalEfectivoReembolsos(resumen.efectivoReembolsos);
        dto.setTotalYapePlin(resumen.yapePlin);
        dto.setTotalTransferencia(resumen.transferencia);
        dto.setTotalSaldoConsignacion(resumen.saldoConsignacion);

        if (turno.getEstado() == EstadoTurnoCaja.ABIERTO) {
            dto.setEfectivoTeorico(turno.getMontoApertura()
                    .add(resumen.efectivoIngresos)
                    .subtract(resumen.efectivoReembolsos)
                    .setScale(2, RoundingMode.HALF_UP));
        }
        return dto;
    }

    private ResumenPagos calcularResumenPagos(TurnoCaja turno) {
        List<Pago> pagos = pagoRepository.findByTurnoCajaIdTurno(turno.getIdTurno());
        BigDecimal efectivoIngresos = BigDecimal.ZERO;
        BigDecimal efectivoReembolsos = BigDecimal.ZERO;
        BigDecimal yapePlin = BigDecimal.ZERO;
        BigDecimal transferencia = BigDecimal.ZERO;
        BigDecimal saldoConsignacion = BigDecimal.ZERO;

        for (Pago pago : pagos) {
            BigDecimal monto = pago.getMonto();
            if (pago.getMedioPago() == MedioPago.EFECTIVO) {
                if (pago.getTipoOperacion() == TipoOperacionPago.REEMBOLSO_CONDICION) {
                    efectivoReembolsos = efectivoReembolsos.add(monto);
                } else {
                    efectivoIngresos = efectivoIngresos.add(monto);
                }
            } else if (pago.getMedioPago() == MedioPago.YAPE_PLIN) {
                yapePlin = yapePlin.add(monto);
            } else if (pago.getMedioPago() == MedioPago.TRANSFERENCIA) {
                transferencia = transferencia.add(monto);
            } else if (pago.getMedioPago() == MedioPago.SALDO_CONSIGNACION) {
                saldoConsignacion = saldoConsignacion.add(monto);
            }
        }

        return new ResumenPagos(
                efectivoIngresos.setScale(2, RoundingMode.HALF_UP),
                efectivoReembolsos.setScale(2, RoundingMode.HALF_UP),
                yapePlin.setScale(2, RoundingMode.HALF_UP),
                transferencia.setScale(2, RoundingMode.HALF_UP),
                saldoConsignacion.setScale(2, RoundingMode.HALF_UP)
        );
    }

    private record ResumenPagos(
            BigDecimal efectivoIngresos,
            BigDecimal efectivoReembolsos,
            BigDecimal yapePlin,
            BigDecimal transferencia,
            BigDecimal saldoConsignacion
    ) {
    }
}
