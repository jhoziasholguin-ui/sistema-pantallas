package com.venta.sistema_pantallas.business.domain.services.auditoria.impl;

import com.venta.sistema_pantallas.business.api.dtos.auditoria.*;
import com.venta.sistema_pantallas.business.api.exceptions.AuditoriaEstadoInvalidoException;
import com.venta.sistema_pantallas.business.api.exceptions.AuditoriaNoEncontradaException;
import com.venta.sistema_pantallas.business.data.entities.auditoria.AuditoriaInventario;
import com.venta.sistema_pantallas.business.data.entities.auditoria.DetalleAuditoria;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.data.entities.enums.EstadoAuditoria;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoStock;
import com.venta.sistema_pantallas.business.data.repositories.auditoria.AuditoriaInventarioRepository;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.domain.services.auditoria.AuditoriaInventarioService;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import com.venta.sistema_pantallas.business.domain.services.catalogo.InventarioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaInventarioServiceImpl implements AuditoriaInventarioService {

    private static final String MODULO = "INVENTARIO";

    private final AuditoriaInventarioRepository auditoriaRepository;
    private final ProductoPantallaRepository productoRepository;
    private final InventarioService inventarioService;
    private final BitacoraService bitacoraService;

    @Override
    @Transactional
    public AuditoriaResponseDto iniciar(IniciarAuditoriaRequestDto request) {
        if (auditoriaRepository.existsByEstadoIn(
                List.of(EstadoAuditoria.PENDIENTE, EstadoAuditoria.PENDIENTE_APROBACION))) {
            throw new AuditoriaEstadoInvalidoException(
                    "Ya existe una auditoría en conteo o pendiente de aprobación");
        }

        AuditoriaInventario auditoria = AuditoriaInventario.builder()
                .fechaAuditoria(LocalDateTime.now())
                .observacion(request.observacion())
                .estado(EstadoAuditoria.PENDIENTE)
                .idUsuarioResponsable(request.idUsuario())
                .build();

        // Plantilla: stock teórico de cada producto activo en los tres almacenes
        for (ProductoPantalla p : productoRepository.findByEstado(true)) {
            for (TipoStock tipo : TipoStock.values()) {
                auditoria.agregarDetalle(DetalleAuditoria.builder()
                        .producto(p)
                        .tipoStock(tipo)
                        .cantidadSistema(stockDe(p, tipo))
                        .build());
            }
        }

        AuditoriaInventario guardada = auditoriaRepository.save(auditoria);
        log.info("Auditoría {} iniciada con {} renglones",
                guardada.getIdAuditoria(), guardada.getDetalles().size());
        return aResponse(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditoriaResumenResponseDto> listar() {
        return auditoriaRepository.findAllByOrderByFechaAuditoriaDesc().stream()
                .map(a -> new AuditoriaResumenResponseDto(a.getIdAuditoria(), a.getFechaAuditoria(),
                        a.getEstado(), a.getObservacion(),
                        a.getIdUsuarioResponsable(), a.getIdUsuarioAprobador()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AuditoriaResponseDto buscarPorId(Long id) {
        return aResponse(obtenerConDetalles(id));
    }

    @Override
    @Transactional
    public AuditoriaResponseDto registrarConteo(Long id, RegistrarConteoRequestDto request) {
        AuditoriaInventario auditoria = obtenerConDetalles(id);
        exigirEstado(auditoria, EstadoAuditoria.PENDIENTE);

        Map<Long, DetalleAuditoria> porId = auditoria.getDetalles().stream()
                .collect(Collectors.toMap(DetalleAuditoria::getIdDetalleAuditoria, Function.identity()));

        for (ConteoItemRequestDto item : request.conteos()) {
            DetalleAuditoria detalle = porId.get(item.idDetalle());
            if (detalle == null) {
                throw new IllegalArgumentException(
                        "El renglón " + item.idDetalle() + " no pertenece a la auditoría " + id);
            }
            detalle.setCantidadFisica(item.cantidadFisica());
            detalle.setDiferencia(item.cantidadFisica() - detalle.getCantidadSistema());
            detalle.setMotivo(item.motivo());
        }
        return aResponse(auditoria);
    }

    @Override
    @Transactional
    public AuditoriaResponseDto finalizar(Long id, FinalizarAuditoriaRequestDto request) {
        AuditoriaInventario auditoria = obtenerConDetalles(id);
        exigirEstado(auditoria, EstadoAuditoria.PENDIENTE);
        validarConteoCompleto(auditoria);

        boolean hayDiferencias = auditoria.getDetalles().stream()
                .anyMatch(d -> d.getDiferencia() != 0);

        if (!hayDiferencias) {
            auditoria.setEstado(EstadoAuditoria.CONFORME);                 // A2: conteo conforme
        } else if (request.esAdministrador()) {
            aplicarAjustes(auditoria, request.idUsuario());                 // Admin: ajusta directo
            auditoria.setEstado(EstadoAuditoria.APROBADA);
            auditoria.setIdUsuarioAprobador(request.idUsuario());
        } else {
            auditoria.setEstado(EstadoAuditoria.PENDIENTE_APROBACION);     // A1: espera al Admin
        }

        log.info("Auditoría {} finalizada en estado {}", id, auditoria.getEstado());
        return aResponse(auditoria);
    }

    @Override
    @Transactional
    public AuditoriaResponseDto aprobar(Long id, ResolverAuditoriaRequestDto request) {
        AuditoriaInventario auditoria = obtenerConDetalles(id);
        exigirEstado(auditoria, EstadoAuditoria.PENDIENTE_APROBACION);

        aplicarAjustes(auditoria, request.idUsuario());
        auditoria.setEstado(EstadoAuditoria.APROBADA);
        auditoria.setIdUsuarioAprobador(request.idUsuario());

        log.info("Auditoría {} aprobada", id);
        return aResponse(auditoria);
    }

    @Override
    @Transactional
    public AuditoriaResponseDto rechazar(Long id, ResolverAuditoriaRequestDto request) {
        if (request.motivo() == null || request.motivo().isBlank()) {
            throw new IllegalArgumentException("El motivo del rechazo es obligatorio");
        }
        AuditoriaInventario auditoria = obtenerConDetalles(id);
        exigirEstado(auditoria, EstadoAuditoria.PENDIENTE_APROBACION);

        auditoria.setEstado(EstadoAuditoria.RECHAZADA);
        auditoria.setIdUsuarioAprobador(request.idUsuario());
        auditoria.setObservacion("RECHAZADA: " + request.motivo().trim());

        bitacoraService.registrar(request.idUsuario(), MODULO, "RECHAZO_AUDITORIA",
                "Auditoría " + id + ": PENDIENTE_APROBACION",
                "Auditoría " + id + ": RECHAZADA", request.motivo().trim());

        log.info("Auditoría {} rechazada", id);
        return aResponse(auditoria);
    }

    // ---------- métodos privados ----------

    private void aplicarAjustes(AuditoriaInventario auditoria, Long idUsuario) {
        String referencia = "AUD-" + auditoria.getIdAuditoria();

        // Orden fijo por producto para evitar bloqueos cruzados entre transacciones
        auditoria.getDetalles().stream()
                .filter(d -> d.getDiferencia() != 0)
                .sorted(Comparator
                        .comparing((DetalleAuditoria d) -> d.getProducto().getIdProducto())
                        .thenComparing(DetalleAuditoria::getTipoStock))
                .forEach(d -> {
                    inventarioService.ajustarStock(d.getProducto().getIdProducto(), d.getTipoStock(),
                            d.getCantidadFisica(), d.getMotivo(), referencia);

                    bitacoraService.registrar(idUsuario, MODULO, "AJUSTE_AUDITORIA",
                            d.getProducto().getSku() + " " + d.getTipoStock() + ": " + d.getCantidadSistema(),
                            d.getProducto().getSku() + " " + d.getTipoStock() + ": " + d.getCantidadFisica(),
                            d.getMotivo());
                });
    }

    private void validarConteoCompleto(AuditoriaInventario auditoria) {
        long sinContar = auditoria.getDetalles().stream()
                .filter(d -> d.getCantidadFisica() == null).count();
        if (sinContar > 0) {
            throw new IllegalArgumentException("Faltan " + sinContar + " renglones por contar");
        }
        boolean sinMotivo = auditoria.getDetalles().stream()
                .anyMatch(d -> d.getDiferencia() != 0
                        && (d.getMotivo() == null || d.getMotivo().isBlank()));
        if (sinMotivo) {
            throw new IllegalArgumentException(
                    "Todo renglón con diferencia debe tener un motivo justificado");
        }
    }

    private void exigirEstado(AuditoriaInventario auditoria, EstadoAuditoria esperado) {
        if (auditoria.getEstado() != esperado) {
            throw new AuditoriaEstadoInvalidoException("La auditoría " + auditoria.getIdAuditoria()
                    + " está en estado " + auditoria.getEstado() + " y se requiere " + esperado);
        }
    }

    private AuditoriaInventario obtenerConDetalles(Long id) {
        return auditoriaRepository.buscarConDetalles(id)
                .orElseThrow(() -> new AuditoriaNoEncontradaException(id));
    }

    private int stockDe(ProductoPantalla p, TipoStock tipo) {
        return switch (tipo) {
            case DISPONIBLE -> p.getStockDisponible();
            case CONDICION -> p.getStockCondicion();
            case CUARENTENA -> p.getStockCuarentena();
        };
    }

    private AuditoriaResponseDto aResponse(AuditoriaInventario a) {
        List<DetalleAuditoriaResponseDto> detalles = a.getDetalles().stream()
                .sorted(Comparator
                        .comparing((DetalleAuditoria d) -> d.getProducto().getNombreBase())
                        .thenComparing(DetalleAuditoria::getTipoStock))
                .map(d -> new DetalleAuditoriaResponseDto(
                        d.getIdDetalleAuditoria(), d.getProducto().getIdProducto(),
                        d.getProducto().getSku(), d.getProducto().getNombreBase(),
                        d.getTipoStock(), d.getCantidadSistema(), d.getCantidadFisica(),
                        d.getDiferencia(), d.getMotivo()))
                .toList();

        return new AuditoriaResponseDto(a.getIdAuditoria(), a.getFechaAuditoria(), a.getEstado(),
                a.getObservacion(), a.getIdUsuarioResponsable(), a.getIdUsuarioAprobador(), detalles);
    }
}