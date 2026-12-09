package com.venta.sistema_pantallas.business.data.repositories.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.ProductoPantalla;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProductoPantallaRepository extends JpaRepository<ProductoPantalla, Long> {
    boolean existsBySku(String sku);

    Optional<ProductoPantalla> findBySku(String sku);
}
