package com.gamq.deportes.repository;

import com.gamq.deportes.model.ReservaServicesBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservaServicesBookRepository extends JpaRepository<ReservaServicesBook, Long> {
    List<ReservaServicesBook> findByReservaServicesUuidOrderByIdReservaServicesBookAsc(String uuid);
    @org.springframework.data.jpa.repository.Query("select b from ReservaServicesBook b where b.reservaServices is null and (b.estadoDetalle is null or upper(b.estadoDetalle) = 'REGISTRADO') and b.campoDeportivo.uuid = :campoUuid order by b.fechaCreacion desc")
    List<ReservaServicesBook> findAvailableByCampoUuid(@org.springframework.data.repository.query.Param("campoUuid") String campoUuid);
    @org.springframework.data.jpa.repository.Query("select b from ReservaServicesBook b order by b.fechaCreacion desc")
    List<ReservaServicesBook> findAllActive();
    Optional<ReservaServicesBook> findByUuid(String uuid);

    /**
     * Makes the book entries available again after their services liquidation
     * is successfully annulled.  This is intentionally a bulk update so that
     * orphanRemoval on ReservaServices.bookEntries cannot delete the entries
     * while the association is being cleared.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update reservas_services_book b
               set id_reserva_services = null,
                   estado_detalle = 'REGISTRADO',
                   estado = false
             where b.id_reserva_services in (
                   select rs.id_reserva_services
                     from reservas_services rs
                     join reservas r on r.id_reserva = rs.id_reserva
                    where r.uuid = :reservaUuid
             )
            """, nativeQuery = true)
    int restoreAfterReservationCancellation(@Param("reservaUuid") String reservaUuid);
}
