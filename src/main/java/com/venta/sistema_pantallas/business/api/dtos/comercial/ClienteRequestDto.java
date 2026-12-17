package com.venta.sistema_pantallas.business.api.dtos.comercial;

import com.venta.sistema_pantallas.business.data.entities.enums.TipoCliente;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoPersoneria;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClienteRequestDto {

    @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
    private String telefono;

    @Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
    private String direccion;

    @NotNull(message = "El tipo de cliente es obligatorio")
    private TipoCliente tipoCliente;

    @Size(max = 15, message = "El DNI no puede superar los 15 caracteres")
    private String dni;

    @Size(max = 80, message = "Los nombres no pueden superar los 80 caracteres")
    private String nombres;

    @Size(max = 80, message = "Los apellidos no pueden superar los 80 caracteres")
    private String apellidos;

    private TipoPersoneria tipoPersoneria;

    @Size(max = 15, message = "El RUC no puede superar los 15 caracteres")
    private String ruc;

    @Size(max = 150, message = "La razón social no puede superar los 150 caracteres")
    private String razonSocial;

    @Size(max = 120, message = "El nombre comercial del taller no puede superar los 120 caracteres")
    private String nombreComercialTaller;

    // Opcional para ClientePunto: permite aprobar línea de crédito 1:1 en la misma transacción
    @DecimalMin(value = "0.01", message = "El monto máximo de crédito debe ser mayor a cero")
    @Digits(integer = 8, fraction = 2, message = "Formato de monto máximo de crédito inválido")
    private BigDecimal montoMaximoCredito;

    private LocalDate fechaAprobacionCredito;
}
