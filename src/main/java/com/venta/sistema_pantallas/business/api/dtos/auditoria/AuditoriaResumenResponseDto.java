package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import com.venta.sistema_pantallas.business.data.entities.enums.EstadoAuditoria;

import java.time.LocalDateTime;

public record AuditoriaResumenResponseDto(
        Long idAuditoria, LocalDateTime fechaAuditoria, EstadoAuditoria estado,
        String observacion, Long idUsuarioResponsable, Long idUsuarioAprobador
) {}
