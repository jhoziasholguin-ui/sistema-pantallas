package com.venta.sistema_pantallas.business.domain.services.comercial.impl;

import com.venta.sistema_pantallas.business.api.dtos.comercial.ReclamoGarantiaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.ReclamoGarantiaResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.RecursoNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ReglaNegocioException;
import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.data.entities.comercial.ReclamoGarantia;
import com.venta.sistema_pantallas.business.data.entities.comercial.Venta;
import com.venta.sistema_pantallas.business.data.entities.enums.EstadoVenta;
import com.venta.sistema_pantallas.business.data.entities.enums.ResolucionGarantia;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoMovimiento;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoStock;
import com.venta.sistema_pantallas.business.data.entities.seguridad.Usuario;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProductoPantallaRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.ReclamoGarantiaRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.VentaRepository;
import com.venta.sistema_pantallas.business.data.repositories.seguridad.UsuarioRepository;
import com.venta.sistema_pantallas.business.domain.mappers.comercial.ReclamoGarantiaMapper;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import com.venta.sistema_pantallas.business.domain.services.catalogo.InventarioService;
import com.venta.sistema_pantallas.business.domain.services.comercial.ReclamoGarantiaService;
import com.venta.sistema_pantallas.business.domain.utils.PaginacionHelper;
import com.venta.sistema_pantallas.security.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReclamoGarantiaServiceImpl implements ReclamoGarantiaService {

    private static final List<String> CAMPOS_ORDENAMIENTO = List.of(
            "idGarantia", "fechaReclamo", "diasTranscurridos", "resolucion"
    );

    private final ReclamoGarantiaRepository reclamoGarantiaRepository;
    private final VentaRepository ventaRepository;
    private final ProductoPantallaRepository productoPantallaRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final BitacoraService bitacoraService;
    private final ReclamoGarantiaMapper reclamoGarantiaMapper;
    private final UsuarioActualService usuarioActualService;

    @Override
    @Transactional
    public ReclamoGarantiaResponseDto registrar(ReclamoGarantiaRequestDto request) {
        Venta venta = ventaRepository.findById(request.getIdVenta())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la venta con ID: " + request.getIdVenta()));

        if (venta.getEstado() != EstadoVenta.EMITIDA) {
            throw new ReglaNegocioException("No se puede registrar garantía sobre una venta ANULADA.");
        }

        boolean productoPerteneceAVenta = venta.getDetalles().stream()
                .anyMatch(d -> d.getProducto() != null && d.getProducto().getIdProducto().equals(request.getIdProducto()));
        if (!productoPerteneceAVenta) {
            throw new ReglaNegocioException(
                    "El producto con ID " + request.getIdProducto()
                            + " no forma parte del detalle de la venta #" + venta.getIdVenta() + ".");
        }

        Usuario usuario = usuarioRepository.findById(usuarioActualService.obtenerIdUsuario())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario con ID: " + usuarioActualService.obtenerIdUsuario()));
        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new ReglaNegocioException("El usuario responsable se encuentra inactivo.");
        }

        boolean esAdmin = usuarioActualService.esAdministrador();
        boolean selloIntacto = Boolean.TRUE.equals(request.getSelloIntactoVerificado());
        boolean excepcionAdmin = Boolean.TRUE.equals(request.getAutorizacionExcepcionAdmin());

        // RN-04: Inspección física obligatoria del sello
        if (!selloIntacto && request.getResolucion() != ResolucionGarantia.RECHAZADO_SELLO_ROTO) {
            if (!excepcionAdmin) {
                throw new ReglaNegocioException(
                        "RN-04: Con el sello roto la resolución debe ser RECHAZADO_SELLO_ROTO, salvo autorización excepcional de ADMINISTRADOR.");
            }
            if (!esAdmin) {
                throw new ReglaNegocioException(
                        "Solo un usuario con rol ADMINISTRADOR puede autorizar una excepción de garantía con sello roto.");
            }
        }

        if (selloIntacto && request.getResolucion() == ResolucionGarantia.RECHAZADO_SELLO_ROTO) {
            throw new ReglaNegocioException(
                    "No puede rechazar por sello roto si indicó que el sello está intacto.");
        }


        int diasTranscurridos = (int) Math.max(
                0,
                ChronoUnit.DAYS.between(venta.getFechaEmision().toLocalDate(), LocalDate.now())
        );

        // RN-05: Garantía solo dentro de 5 días
        if (diasTranscurridos > 5) {
            if (!excepcionAdmin) {
                throw new ReglaNegocioException(
                        "RN-05: la garantía venció, pasaron " + diasTranscurridos + " días (máximo 5).");
            }
            if (!esAdmin) {
                throw new ReglaNegocioException(
                        "RN-05: solo un usuario con rol ADMINISTRADOR puede autorizar una garantía vencida ("
                                + diasTranscurridos + " días).");
            }
        }

        ProductoPantalla producto = productoPantallaRepository.findById(request.getIdProducto())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el producto con ID: " + request.getIdProducto()));

        ReclamoGarantia garantia = ReclamoGarantia.builder()
                .venta(venta)
                .producto(producto)
                .usuario(usuario)
                .fechaReclamo(LocalDateTime.now())
                .diasTranscurridos(diasTranscurridos)
                .selloIntactoVerificado(selloIntacto)
                .motivoFalla(request.getMotivoFalla().trim())
                .resolucion(request.getResolucion())
                .autorizacionExcepcionAdmin(excepcionAdmin)
                .build();

        ReclamoGarantia guardada = reclamoGarantiaRepository.save(garantia);
        String referencia = "RMA-" + guardada.getIdGarantia();

        if (request.getResolucion() == ResolucionGarantia.CAMBIO_UNIDAD
                || request.getResolucion() == ResolucionGarantia.NOTA_CREDITO) {
            // Unidad defectuosa ingresa a cuarentena vía InventarioService
            inventarioService.moverStock(
                    producto.getIdProducto(),
                    1,
                    null,
                    TipoStock.CUARENTENA,
                    TipoMovimiento.INGRESO_CUARENTENA,
                    referencia,
                    "Garantía #" + guardada.getIdGarantia() + " - " + guardada.getMotivoFalla()
            );

            if (request.getResolucion() == ResolucionGarantia.CAMBIO_UNIDAD) {
                inventarioService.moverStock(
                        producto.getIdProducto(),
                        1,
                        TipoStock.DISPONIBLE,
                        null,
                        TipoMovimiento.SALIDA_GARANTIA,
                        referencia,
                        "Cambio de unidad por garantía #" + guardada.getIdGarantia()
                );
            }
        }

        bitacoraService.registrar(
                usuario.getIdUsuario(),
                "GARANTIAS",
                excepcionAdmin ? "GARANTIA_EXCEPCION_ADMIN" : "REGISTRO_GARANTIA",
                "venta=" + venta.getNumeroComprobante() + ", sku=" + producto.getSku(),
                "resolucion=" + guardada.getResolucion() + ", selloIntacto=" + selloIntacto,
                guardada.getMotivoFalla()
        );

        log.info("Reclamo de garantía #{} registrado para venta #{} - Resolución: {}",
                guardada.getIdGarantia(), venta.getIdVenta(), guardada.getResolucion());

        return reclamoGarantiaMapper.toResponseDto(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public ReclamoGarantiaResponseDto buscarPorId(Long id) {
        ReclamoGarantia garantia = reclamoGarantiaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el reclamo de garantía con ID: " + id));
        return reclamoGarantiaMapper.toResponseDto(garantia);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReclamoGarantiaResponseDto> listarPaginado(
            Long idVenta,
            Long idProducto,
            ResolucionGarantia resolucion,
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
                pagina, tamanio, ordenarPor, direccion, CAMPOS_ORDENAMIENTO, "idGarantia");

        return reclamoGarantiaRepository
                .buscarPaginado(idVenta, idProducto, resolucion, desde, hasta, pageable)
                .map(reclamoGarantiaMapper::toResponseDto);
    }
}
