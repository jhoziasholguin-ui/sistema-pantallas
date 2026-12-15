package com.venta.sistema_pantallas.business.data.repositories.auditoria;

import com.venta.sistema_pantallas.business.data.entities.auditoria.AuditoriaInventario;
import com.venta.sistema_pantallas.business.data.entities.enums.EstadoAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AuditoriaInventarioRepository
        extends JpaRepository<AuditoriaInventario, Long> {

    boolean existsByEstadoIn(Collection<EstadoAuditoria> estados);

    List<AuditoriaInventario> findAllByOrderByFechaAuditoriaDesc();

    @Query("""
           select distinct a from AuditoriaInventario a
           left join fetch a.detalles d
           left join fetch d.producto
           where a.idAuditoria = :id
           """)
    Optional<AuditoriaInventario> buscarConDetalles(@Param("id") Long id);
}