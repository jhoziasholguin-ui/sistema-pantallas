package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import com.venta.sistema_pantallas.business.data.entities.enums.EstadoAuditoria;

import java.time.LocalDateTime;
import java.util.List;

public record AuditoriaResponseDto(
        Long idAuditoria, LocalDateTime fechaAuditoria, EstadoAuditoria estado,
        String observacion, Long idUsuarioResponsable, Long idUsuarioAprobador,
        List<DetalleAuditoriaResponseDto> detalles
) {}
