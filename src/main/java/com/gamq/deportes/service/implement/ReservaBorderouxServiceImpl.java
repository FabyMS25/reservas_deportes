package com.gamq.deportes.service.implement;

import com.gamq.deportes.dto.ClasificadorRuatDto;
import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.service.ReservaBorderouxService;
import com.gamq.deportes.service.ReservaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Transactional
public class ReservaBorderouxServiceImpl implements ReservaBorderouxService {

    private final ReservaService reservaService;

    public ReservaBorderouxServiceImpl(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservaDto> obtenerConFiltros(Pageable pageable, Integer tab, String searchTerm,
                                               String estadoReserva, String organizacion) {
        return reservaService.obtenerReservas(pageable, tab, searchTerm, "borderoux",
                estadoReserva, null, null, organizacion, null, null, false);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservaDto findByUuid(String uuid) {
        ReservaDto reserva = reservaService.findByUuid(uuid);
        if (!"borderoux".equalsIgnoreCase(reserva.getTipoReserva())) {
            throw new IllegalArgumentException("El registro solicitado no es una liquidación Borderoux");
        }
        return reserva;
    }

    @Override
    public ReservaDto crear(ReservaDto reservaDto) {
        if (reservaDto == null) {
            throw new IllegalArgumentException("La liquidación Borderoux es requerida");
        }
        if (!"borderoux".equalsIgnoreCase(reservaDto.getTipoReserva())) {
            throw new IllegalArgumentException("El tipo de reserva debe ser Borderoux");
        }
        if (reservaDto.getFechaReserva() == null
                || !"APROBADA".equalsIgnoreCase(reservaDto.getEstadoValidacion())
                || !"PENDIENTE".equalsIgnoreCase(reservaDto.getEstadoReserva())
                || !Boolean.FALSE.equals(reservaDto.getCancelacionAutomatica())
                || reservaDto.isEsReservaGratuita()) {
            throw new IllegalArgumentException("La liquidación Borderoux debe incluir fecha, estado aprobado, estado pendiente y no ser gratuita ni tener cancelación automática");
        }
        return reservaService.crearReserva(reservaDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservaDto> obtenerPuntualesRezagadas(Pageable pageable, Integer tab, String searchTerm,
                                                       String estadoReserva, String organizacion) {
        return reservaService.obtenerReservas(pageable, tab, searchTerm, "puntual_resagada",
                estadoReserva, null, null, organizacion, null, null, false);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservaDto findPuntualResagadaByUuid(String uuid) {
        ReservaDto reserva = reservaService.findByUuid(uuid);
        if (!"puntual_resagada".equalsIgnoreCase(reserva.getTipoReserva())) {
            throw new IllegalArgumentException("El registro solicitado no es una reserva puntual rezagada");
        }
        return reserva;
    }

    @Override
    public ReservaDto crearPuntualResagada(ReservaDto reservaDto) {
        if (reservaDto == null || !"puntual_resagada".equalsIgnoreCase(reservaDto.getTipoReserva())) {
            throw new IllegalArgumentException("El tipo de reserva debe ser puntual_resagada");
        }
        if (reservaDto.getFechaReserva() == null
                || !"APROBADA".equalsIgnoreCase(reservaDto.getEstadoValidacion())
                || !"PENDIENTE".equalsIgnoreCase(reservaDto.getEstadoReserva())
                || !Boolean.FALSE.equals(reservaDto.getCancelacionAutomatica())
                || reservaDto.isEsReservaGratuita()) {
            throw new IllegalArgumentException(
                    "El registro requiere fecha, estado aprobado, estado pendiente y no puede ser gratuito ni tener cancelación automática");
        }
        return reservaService.crearReserva(reservaDto);
    }

    @Override
    @Transactional(readOnly = true)
    public ClasificadorRuatDto obtenerClasificador() {
        return reservaService.obtenerClasificadorBorderoux();
    }

}
