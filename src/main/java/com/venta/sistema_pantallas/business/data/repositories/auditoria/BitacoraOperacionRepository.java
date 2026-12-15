package com.venta.sistema_pantallas.business.data.repositories.auditoria;

import com.venta.sistema_pantallas.business.data.entities.auditoria.BitacoraOperacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface BitacoraOperacionRepository extends Repository<BitacoraOperacion, Long> {

    BitacoraOperacion save(BitacoraOperacion bitacora);

    @Query("""
           select b from BitacoraOperacion b
           where b.fechaEvento >= :desde and b.fechaEvento < :hasta
             and (:idUsuario is null or b.idUsuario = :idUsuario)
             and (:modulo is null or b.modulo = :modulo)
           """)
    Page<BitacoraOperacion> filtrar(@Param("desde") LocalDateTime desde,
                                    @Param("hasta") LocalDateTime hasta,
                                    @Param("idUsuario") Long idUsuario,
                                    @Param("modulo") String modulo,
                                    Pageable pageable);
}