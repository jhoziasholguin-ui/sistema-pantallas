package com.venta.sistema_pantallas.business.domain.mappers.comercial;

import com.venta.sistema_pantallas.business.api.dtos.comercial.CuentaPorCobrarResponseDto;
import com.venta.sistema_pantallas.business.data.entities.comercial.Cliente;
import com.venta.sistema_pantallas.business.data.entities.comercial.ClienteFinal;
import com.venta.sistema_pantallas.business.data.entities.comercial.ClientePunto;
import com.venta.sistema_pantallas.business.data.entities.comercial.CuentaPorCobrar;
import org.hibernate.Hibernate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CuentaPorCobrarMapper {

    @Mapping(source = "venta.idVenta", target = "idVenta")
    @Mapping(source = "venta.numeroComprobante", target = "numeroComprobante")
    @Mapping(source = "cliente.idCliente", target = "idCliente")
    @Mapping(target = "nombreCliente", expression = "java(obtenerNombreCliente(cuentaPorCobrar.getCliente()))")
    CuentaPorCobrarResponseDto toResponseDto(CuentaPorCobrar cuentaPorCobrar);

    default String obtenerNombreCliente(Cliente cliente) {
        if (cliente == null) {
            return null;
        }
        Object unproxied = Hibernate.unproxy(cliente);
        if (unproxied instanceof ClienteFinal cf) {
            return (cf.getNombres() + " " + cf.getApellidos()).trim();
        }
        if (unproxied instanceof ClientePunto cp) {
            if (cp.getRazonSocial() != null && !cp.getRazonSocial().isBlank()) {
                return cp.getRazonSocial();
            }
            if (cp.getNombreComercialTaller() != null && !cp.getNombreComercialTaller().isBlank()) {
                return cp.getNombreComercialTaller();
            }
            String nombres = cp.getNombres() != null ? cp.getNombres() : "";
            String apellidos = cp.getApellidos() != null ? cp.getApellidos() : "";
            return (nombres + " " + apellidos).trim();
        }
        return "Cliente #" + cliente.getIdCliente();
    }
}
