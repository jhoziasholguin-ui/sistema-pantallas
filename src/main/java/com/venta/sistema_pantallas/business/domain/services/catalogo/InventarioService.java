package com.venta.sistema_pantallas.business.domain.services.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoMovimiento;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoStock;

import java.math.BigDecimal;

public interface InventarioService {
    ProductoPantalla registrarIngreso(Long idProducto, int cantidad,
                                      BigDecimal costoUnitario, String referencia);

    void moverStock(Long idProducto, int cantidad, TipoStock origen, TipoStock destino,
                    TipoMovimiento tipo, String referencia, String motivo);

    void ajustarStock(Long idProducto, TipoStock tipo, int cantidadReal,
                      String motivo, String referencia);
}
