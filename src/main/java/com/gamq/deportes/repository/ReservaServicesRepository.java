package com.gamq.deportes.repository;

import com.gamq.deportes.model.ReservaServices;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ReservaServicesRepository extends JpaRepository<ReservaServices, Long>, JpaSpecificationExecutor<ReservaServices> {
    Optional<ReservaServices> findByUuid(String uuid);
    Optional<ReservaServices> findByReservaUuid(String reservaUuid);
}
