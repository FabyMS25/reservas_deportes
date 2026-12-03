package com.gamq.deportes.service;

import com.gamq.deportes.dto.ClasificadorRuatDto;
import com.gamq.deportes.dto.ReservaDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Dedicated application boundary for post-event Borderoux pre-liquidations.
 * Borderoux listings and writes use the shared Reserva contract.
 */
public interface ReservaBorderouxService {
    Page<ReservaDto> obtenerConFiltros(Pageable pageable, Integer tab, String searchTerm,
                                       String estadoReserva, String organizacion);
    ReservaDto findByUuid(String uuid);
    ReservaDto crear(ReservaDto reservaDto);
    Page<ReservaDto> obtenerPuntualesRezagadas(Pageable pageable, Integer tab, String searchTerm,
                                               String estadoReserva, String organizacion);
    ReservaDto findPuntualResagadaByUuid(String uuid);
    ReservaDto crearPuntualResagada(ReservaDto reservaDto);
    ClasificadorRuatDto obtenerClasificador();
}
