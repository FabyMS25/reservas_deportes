package com.gamq.deportes.repository;

import com.gamq.deportes.model.ReservaBorderoux;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservaBorderouxRepository extends JpaRepository<ReservaBorderoux, Long> {

    @Query("SELECT r FROM ReservaBorderoux r WHERE r.uuid = ?1")
    Optional<ReservaBorderoux> findByUuid(String uuid);

    @Query("SELECT r FROM ReservaBorderoux r WHERE r.reserva.uuid = ?1 ORDER BY r.fechaActividad ASC, r.idReservaBorderoux ASC")
    List<ReservaBorderoux> findByReservaUuid(String reservaUuid);
}
