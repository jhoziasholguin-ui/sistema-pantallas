package com.venta.sistema_pantallas.business.api.dtos.comercial;

import com.venta.sistema_pantallas.business.data.entities.enums.EstadoCuentaPorCobrar;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
public class CuentaPorCobrarResponseDto {

    private Long idCuentaCobrar;
    private Long idVenta;
    private String numeroComprobante;
    private Long idCliente;
    private String nombreCliente;
    private BigDecimal montoOriginal;
    private BigDecimal saldoPendiente;
    private LocalDate fechaVencimiento;
    private EstadoCuentaPorCobrar estado;
}
