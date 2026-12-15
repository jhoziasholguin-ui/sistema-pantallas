package com.venta.sistema_pantallas.business.api.dtos.auditoria;

import com.venta.sistema_pantallas.business.data.entities.enums.TipoStock;

public record DetalleAuditoriaResponseDto(
        Long idDetalle, Long idProducto, String sku, String nombreBase, TipoStock tipoStock,
        Integer cantidadSistema, Integer cantidadFisica, Integer diferencia, String motivo
) {}
