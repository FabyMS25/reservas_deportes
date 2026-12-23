package com.gamq.deportes.service.implement;

import com.gamq.deportes.audit.ReservaAuditoriaSnapshot;
import com.gamq.deportes.dto.NotificacionDto;
import com.gamq.deportes.dto.ReservaPuntualDto;
import com.gamq.deportes.dto.ReservaPuntualFilter;
import com.gamq.deportes.dto.mapper.ReservaPuntualMapper;
import com.gamq.deportes.model.*;
import com.gamq.deportes.repository.ReservaPuntualRepository;
import com.gamq.deportes.repository.ReservaAuditoriaRepository;
import com.gamq.deportes.repository.ReservaRecurrenteRepository;
import com.gamq.deportes.repository.ReservaRepository;
import com.gamq.deportes.service.ReservaPuntualService;
import com.gamq.deportes.exception.NotFoundException;
import com.gamq.deportes.exception.NullReferenceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import static com.gamq.deportes.enums.EntityType.*;
import com.gamq.deportes.utils.OrdenListados;

@Service
@Transactional
public class ReservaPuntualServiceImpl implements ReservaPuntualService {
    private static final org.slf4j.Logger applicationLog = org.slf4j.LoggerFactory.getLogger(ReservaPuntualServiceImpl.class);
    @Autowired
    private com.gamq.deportes.security.ReservationListScope listScope;


    private static final String NOTIFICAR_RESERVA_ANULADA = "NOTIFICAR_RESERVA_ANULADA";

    @Autowired
    private ReservaPuntualRepository reservaPuntualRepository;

    @Autowired
    private ReservaRecurrenteRepository reservaRecurrenteRepository;
    @Autowired
    private ReservaRepository reservaRepository;
    @Autowired
    private ReservaAuditoriaRepository reservaAuditoriaRepository;
    @Autowired
    private ReservaNotificacionService reservaNotificacionService;

    @Autowired
    private NotificacionDestinatariosReservaService destinatariosService;
    @Autowired
    private ReservaRuatRevisionService ruatRevisionService;

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    public Page<ReservaPuntualDto> obtenerReservasConFiltros(ReservaPuntualFilter filter, Pageable pageable) {
        Specification<ReservaPuntual> spec = listScope.children();
        final Specification<ReservaPuntual> reviewScope = spec;
        if (filter.getTab() != null && filter.getTab() > 0) {
            String tabEstado = filter.getEstadoReservaFromTab();
            if (tabEstado != null) {
                if (tabEstado.contains(",")) {
                    // Multiple states (for tab 6)
                    List<String> estados = Arrays.asList(tabEstado.split(","));
                    spec = spec.and((root, query, cb) ->
                            root.get("reserva").get("estadoReserva").in(estados));
                } else {
                    // Single state
                    spec = spec.and((root, query, cb) ->
                            cb.equal(root.get("reserva").get("estadoReserva"), tabEstado));
                }
            }
        }
        if (filter.getEstadoReserva() != null && !filter.getEstadoReserva().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("reserva").get("estadoReserva"), filter.getEstadoReserva()));
        }
        if (filter.getEstadoValidacion() != null && !filter.getEstadoValidacion().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("reserva").get("estadoValidacion"), filter.getEstadoValidacion()));
        }
        if (filter.getCategoria() != null && !filter.getCategoria().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("categoria")), "%" + filter.getCategoria().toLowerCase() + "%"));
        }
        if (filter.getConOrganizacion() != null) {
            spec = spec.and((root, query, cb) -> filter.getConOrganizacion()
                    ? cb.isNotNull(root.join("reserva", JoinType.LEFT).get("organizacion"))
                    : cb.isNull(root.join("reserva", JoinType.LEFT).get("organizacion")));
        }
        if (filter.getTipoContribuyente() != null && !filter.getTipoContribuyente().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.join("reserva", JoinType.LEFT).join("contribuyente", JoinType.LEFT)
                            .get("tipoContribuyente"), filter.getTipoContribuyente()));
        }
        if (filter.getTipoOrganizacion() != null && !filter.getTipoOrganizacion().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.join("reserva", JoinType.LEFT).join("organizacion", JoinType.LEFT)
                            .get("tipoOrganizacion"), filter.getTipoOrganizacion()));
        }
        if (filter.getFromDate() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("fechaUso"), filter.getFromDate()));
        }
        if (filter.getToDate() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.get("fechaUso"), filter.getToDate()));
        }
        if (filter.getSearchTerm() != null && !filter.getSearchTerm().isEmpty()) {
            String searchTerm = "%" + filter.getSearchTerm().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> {
                Join<ReservaPuntual, Reserva> reservaJoin = root.join("reserva", JoinType.LEFT);
                Join<Reserva, Contribuyente> contribuyenteJoin = reservaJoin.join("contribuyente", JoinType.LEFT);
                Join<Reserva, CampoDeportivo> campoJoin = reservaJoin.join("campoDeportivo", JoinType.LEFT);
                Join<CampoDeportivo, ComplejoDeportivo> complejoJoin = campoJoin.join("complejo", JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(root.get("categoria")), searchTerm),
                        cb.like(cb.lower(root.get("superficie")), searchTerm),
                        cb.like(cb.lower(root.get("observaciones")), searchTerm),
                        cb.like(cb.lower(reservaJoin.get("numeroReserva")), searchTerm),
                        cb.like(cb.lower(reservaJoin.get("numeroTasa")), searchTerm),
                        cb.like(cb.lower(contribuyenteJoin.get("nombre")), searchTerm),
                        cb.like(cb.lower(contribuyenteJoin.get("primerApellido")), searchTerm),
                        cb.like(cb.lower(contribuyenteJoin.get("segundoApellido")), searchTerm),
                        cb.like(cb.lower(contribuyenteJoin.get("numeroDocumento")), searchTerm),
                        cb.like(cb.lower(campoJoin.get("nombre")), searchTerm),
                        cb.like(cb.lower(complejoJoin.get("nombre")), searchTerm)
                );
            });
        }
        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by(Sort.Order.desc("fechaUso"), Sort.Order.desc("idReservaPuntual")));
        }
        final Specification<ReservaPuntual> listSpec = spec;
        final Pageable listPage = pageable;
        if (Boolean.FALSE.equals(filter.getRevisarEstados())) {
            return ruatRevisionService.leerPagina(() -> reservaPuntualRepository.findAll(listSpec, listPage),
                    r -> ReservaPuntualMapper.toDto(r, true));
        }
        return ruatRevisionService.revisarLista(
                () -> reservaPuntualRepository.findAll(listSpec, listPage),
                r -> r.getReserva(), r -> ReservaPuntualMapper.toDto(r, true),
                after -> reservaPuntualRepository.findAll(
                        ReservaRuatRevisionService.candidatas(reviewScope, "reserva", after),
                        PageRequest.of(0, 100, Sort.by("reserva.idReserva"))));
    }

    @Override
    public List<ReservaPuntualDto> obtenerReservas() {
        List<ReservaPuntual> reservas = reservaPuntualRepository.findAll(OrdenListados.masRecientes("idReservaPuntual"));
        if (reservas.isEmpty()) {
            return List.of();
        }
        return reservas.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, true))
                .collect(Collectors.toList());
    }

    public Page<ReservaPuntualDto> obtenerReservas(Pageable pageable) {
        return reservaPuntualRepository.findAll(OrdenListados.conOrdenPorDefecto(pageable, OrdenListados.masRecientes("idReservaPuntual")))
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, true));
    }


    @Override
    @Transactional(readOnly = true)
    public ReservaPuntualDto findByUuid(String uuid) {
        Optional<ReservaPuntual> reservaPuntualOptional = reservaPuntualRepository.findByUuid(uuid);
        if (reservaPuntualOptional.isPresent()) {
            return ReservaPuntualMapper.toDto(reservaPuntualOptional.get(), true);
        } else {
            throw new NotFoundException(RESERVA_PUNTUAL, uuid);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ReservaPuntualDto findByReservaUuid(String reservaUuid) {
        Optional<ReservaPuntual> reserva =  reservaPuntualRepository.findByReservaUuid(reservaUuid);
        if (reserva.isPresent()) {
            return ReservaPuntualMapper.toDto(reserva.get(), false);
        } else {
            throw new NotFoundException(RESERVA_PUNTUAL, reservaUuid);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findByFechaUso(LocalDate fechaUso) {
        List<ReservaPuntual> reservasPuntuales = reservaPuntualRepository.findByFechaUso(fechaUso);

        return reservasPuntuales.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findByFechaUsoBetween(LocalDate fechaInicio, LocalDate fechaFin) {
        List<ReservaPuntual> reservasPuntuales = reservaPuntualRepository.findByFechaUsoBetween(fechaInicio, fechaFin);

        return reservasPuntuales.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findByCampoDeportivoAndFechaUso(String campoUuid, LocalDate fechaUso) {
        List<ReservaPuntual> reservasPuntuales = reservaPuntualRepository.findByCampoDeportivoAndFechaUso(campoUuid, fechaUso);

        return reservasPuntuales.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findReservasActivasPorCampoYFecha(String campoUuid, LocalDate fechaUso) {
        List<ReservaPuntual> reservasPuntuales = reservaPuntualRepository.findReservasActivasPorCampoYFecha(campoUuid, fechaUso);

        return reservasPuntuales.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }

//    @Transactional(readOnly = true)
//    public List<ReservaPuntualDto> findReservasConflictivas(String campoUuid, LocalDate fechaUso, LocalTime horaInicio, LocalTime horaFin, String excludeReservaUuid) {
//        List<ReservaPuntual> reservasConflictivas = reservaPuntualRepository.findReservasConflictivas(
//                campoUuid, fechaUso, horaInicio, horaFin, excludeReservaUuid);
//
//        return reservasConflictivas.stream()
//                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
//                .collect(Collectors.toList());
//    }
    @Override
    @Transactional(readOnly = true)
    public boolean existeReservaConflictiva(String campoUuid,
                                            LocalDate fechaUso,
                                            LocalTime horaInicio,
                                            LocalTime horaFin,
                                            String excludeReservaUuid) {
        boolean conflictoPuntual = !reservaPuntualRepository.findReservasConflictivas(
                campoUuid, fechaUso, horaInicio, horaFin, excludeReservaUuid
        ).isEmpty();

        if (conflictoPuntual) {
            return true;
        }

        List<ReservaRecurrente> recurrentes = reservaRecurrenteRepository.findActivasEnFechaPorCampoEntity(campoUuid, fechaUso);

        for (ReservaRecurrente recurrente : recurrentes) {
            if (recurrente.getReserva() == null) {
                continue;
            }

            if (excludeReservaUuid != null && excludeReservaUuid.equals(recurrente.getReserva().getUuid())) {
                continue;
            }

            if (hasConflictoConTablero(recurrente, fechaUso, horaInicio, horaFin)) {
                return true;
            }
        }

        return false;
    }


    private boolean hasOverlap(LocalTime existingStart,
                               LocalTime existingEnd,
                               LocalTime newStart,
                               LocalTime newEnd) {
        return existingStart.isBefore(newEnd) && existingEnd.isAfter(newStart);
    }

    private String mapDiaSemana(String dayOfWeek) {
        switch (dayOfWeek) {
            case "MONDAY": return "LUNES";
            case "TUESDAY": return "MARTES";
            case "WEDNESDAY": return "MIERCOLES";
            case "THURSDAY": return "JUEVES";
            case "FRIDAY": return "VIERNES";
            case "SATURDAY": return "SABADO";
            case "SUNDAY": return "DOMINGO";
            default: return dayOfWeek;
        }
    }
    private boolean hasConflictoConTablero(ReservaRecurrente recurrente,
                                           LocalDate fechaUso,
                                           LocalTime nuevaHoraInicio,
                                           LocalTime nuevaHoraFin) {
        if (recurrente.getTablero() == null || recurrente.getTablero().getHorario() == null) {
            return false;
        }

        if (recurrente.getFechaInicio() == null || recurrente.getFechaFin() == null) {
            return false;
        }

        if (fechaUso.isBefore(recurrente.getFechaInicio()) || fechaUso.isAfter(recurrente.getFechaFin())) {
            return false;
        }

        String[][][] horario = recurrente.getTablero().getHorario();

        int monthIndex =
                (fechaUso.getYear() - recurrente.getFechaInicio().getYear()) * 12
                        + (fechaUso.getMonthValue() - recurrente.getFechaInicio().getMonthValue());

        if (monthIndex < 0 || monthIndex >= horario.length) {
            return false;
        }

        String[][] monthMatrix = horario[monthIndex];
        if (monthMatrix == null) {
            return false;
        }

        int dayIndex = fechaUso.getDayOfMonth() - 1;
        if (dayIndex < 0 || dayIndex >= monthMatrix.length) {
            return false;
        }

        String[] slots = monthMatrix[dayIndex];
        if (slots == null) {
            return false;
        }

        for (String slot : slots) {
            if (slot == null || slot.isBlank() || !slot.contains("-")) {
                continue;
            }

            String[] parts = slot.split("-");
            if (parts.length != 2) {
                continue;
            }

            LocalTime existenteInicio = LocalTime.parse(parts[0].trim());
            LocalTime existenteFin = LocalTime.parse(parts[1].trim());

            if (existeSolapamiento(existenteInicio, existenteFin, nuevaHoraInicio, nuevaHoraFin)) {
                return true;
            }
        }

        return false;
    }
    private boolean existeSolapamiento(LocalTime existenteInicio,
                                       LocalTime existenteFin,
                                       LocalTime nuevaInicio,
                                       LocalTime nuevaFin) {
        return existenteInicio.isBefore(nuevaFin) && existenteFin.isAfter(nuevaInicio);
    }

//    @Transactional(readOnly = true)
//    public boolean existeReservaConflictiva(String campoUuid, LocalDate fechaUso, LocalTime horaInicio, LocalTime horaFin, String excludeReservaUuid) {
//        List<ReservaPuntual> reservasConflictivas = reservaPuntualRepository.findReservasConflictivas(
//                campoUuid, fechaUso, horaInicio, horaFin, excludeReservaUuid);
//        return !reservasConflictivas.isEmpty();
//    }
    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findReservasConflictivas(String campoUuid,
                                                            LocalDate fechaUso,
                                                            LocalTime horaInicio,
                                                            LocalTime horaFin,
                                                            String excludeReservaUuid) {
        List<ReservaPuntual> reservasConflictivas = reservaPuntualRepository.findReservasConflictivas(
                campoUuid, fechaUso, horaInicio, horaFin, excludeReservaUuid
        );

        return reservasConflictivas.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    public Page<ReservaPuntualDto> findByCampoDeportivoUuid(String campoUuid, Pageable pageable) {
        return reservaPuntualRepository.findByCampoDeportivoUuid(campoUuid, OrdenListados.conOrdenPorDefecto(pageable, OrdenListados.masRecientes("idReservaPuntual")))
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false));
    }

    @Transactional(readOnly = true)
    public Long countByCampoDeportivoAndFechaUso(String campoUuid, LocalDate fechaUso) {
        return reservaPuntualRepository.countByCampoDeportivoAndFechaUso(campoUuid, fechaUso);
    }

    @Override
    @Transactional
    public ReservaPuntualDto crearReservaPuntual(ReservaPuntualDto reservaPuntualDto) {
        if (reservaPuntualDto == null) {
            throw new NullReferenceException(RESERVA_PUNTUAL);
        }
        Reserva reserva = getReserva(reservaPuntualDto.getReservaDto().getUuid());

        ReservaPuntual nuevaReservaPuntual = ReservaPuntualMapper.toEntity(reservaPuntualDto, true);
        nuevaReservaPuntual.setReserva(reserva);
        if (nuevaReservaPuntual.getDuracionHoras() == null
                || nuevaReservaPuntual.getHoraInicio() == null
                || nuevaReservaPuntual.getHoraFin() == null) {
            throw new IllegalArgumentException("La duración y el horario deben ser enviados por el formulario");
        }
        long duracionMinutos = java.time.Duration.between(
                nuevaReservaPuntual.getHoraInicio(), nuevaReservaPuntual.getHoraFin()).toMinutes();
        if (duracionMinutos <= 0 || duracionMinutos % 60 != 0
                || nuevaReservaPuntual.getDuracionHoras() != duracionMinutos / 60) {
            throw new IllegalArgumentException("La duración enviada no coincide con el horario seleccionado");
        }

        ReservaPuntual reservaPuntualGuardada = reservaPuntualRepository.save(nuevaReservaPuntual);
        registrarAuditoria(
                reservaPuntualGuardada.getReserva(),
                "CREATE_PUNTUAL",
                reserva.getEstadoReserva(),
                reserva.getEstadoReserva(),
                null,
                "Detalle de reserva puntual creado",
                buildReservaPuntualSnapshot(reservaPuntualGuardada)
        );
        return ReservaPuntualMapper.toDto(reservaPuntualGuardada, true);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    public Page<ReservaPuntualDto> checkAndUpdateExpiredReservations() {
        return obtenerReservasConFiltros(new ReservaPuntualFilter(), PageRequest.of(0, 100));
    }

    @Override
    @Transactional
    public ReservaPuntualDto actualizarReservaPuntual(ReservaPuntualDto reservaPuntualDto) {
        if (reservaPuntualDto == null) {
            throw new NullReferenceException(RESERVA_PUNTUAL);
        }

        Optional<ReservaPuntual> reservaPuntualOptional = reservaPuntualRepository.findByUuid(reservaPuntualDto.getUuid());

        if (reservaPuntualOptional.isPresent()) {
            ReservaPuntual reservaPuntualExistente = reservaPuntualOptional.get();
            String snapshotAnterior = buildReservaPuntualSnapshot(reservaPuntualExistente);
            LocalDate fechaUsoAnterior = reservaPuntualExistente.getFechaUso();
            LocalTime horaInicioAnterior = reservaPuntualExistente.getHoraInicio();
            LocalTime horaFinAnterior = reservaPuntualExistente.getHoraFin();

            Reserva principal = reservaRepository.findByUuidForRevision(reservaPuntualExistente.getReserva().getUuid())
                    .orElseThrow(() -> new NotFoundException(RESERVA, reservaPuntualExistente.getReserva().getUuid()));
            if (!"PENDIENTE".equals(principal.getEstadoReserva())) {
                throw new IllegalStateException("Solo se puede cambiar el horario de una reserva pendiente");
            }
            LocalDate fecha = reservaPuntualDto.getFechaUso();
            LocalTime inicio = reservaPuntualDto.getHoraInicio(), fin = reservaPuntualDto.getHoraFin();
            if (fecha == null || inicio == null || fin == null || !fin.isAfter(inicio)
                    || !fecha.atTime(inicio).isAfter(LocalDateTime.now(java.time.ZoneId.of("America/La_Paz")))
                    || horaInicioAnterior == null || horaFinAnterior == null
                    || !java.time.Duration.between(inicio, fin).equals(java.time.Duration.between(horaInicioAnterior, horaFinAnterior))) {
                throw new IllegalArgumentException("El horario debe ser futuro y conservar exactamente la duración original");
            }
            if (existeReservaConflictiva(principal.getCampoDeportivo().getUuid(), fecha, inicio, fin, principal.getUuid())) {
                throw new IllegalStateException("Existe conflicto con otra reserva en ese horario");
            }
            // Only schedule fields are writable here; prices, payer, rate and parent status are untouched.
            reservaPuntualExistente.setFechaUso(fecha);
            reservaPuntualExistente.setHoraInicio(inicio);
            reservaPuntualExistente.setHoraFin(fin);

            ReservaPuntual reservaPuntualActualizada = reservaPuntualRepository.save(reservaPuntualExistente);
            boolean horarioCambiado = !Objects.equals(fechaUsoAnterior, reservaPuntualActualizada.getFechaUso())
                    || !Objects.equals(horaInicioAnterior, reservaPuntualActualizada.getHoraInicio())
                    || !Objects.equals(horaFinAnterior, reservaPuntualActualizada.getHoraFin());
            registrarAuditoria(
                    reservaPuntualActualizada.getReserva(),
                    "UPDATE_PUNTUAL",
                    reservaPuntualActualizada.getReserva().getEstadoReserva(),
                    reservaPuntualActualizada.getReserva().getEstadoReserva(),
                    null,
                    "Detalle de reserva puntual actualizado",
                    ReservaAuditoriaSnapshot.change(
                            snapshotAnterior,
                            buildReservaPuntualSnapshot(reservaPuntualActualizada))
            );
            if (horarioCambiado) {
                notificarCambioHorario(reservaPuntualActualizada, fechaUsoAnterior, horaInicioAnterior, horaFinAnterior);
            }
            return ReservaPuntualMapper.toDto(reservaPuntualActualizada, true);
        } else {
            throw new NotFoundException(RESERVA_PUNTUAL, reservaPuntualDto.getUuid());
        }
    }

    @Override
    @Transactional
    public ReservaPuntualDto registrarUsoReal(String uuid, LocalDateTime fechaUsoReal) {
        ReservaPuntual reservaPuntual = reservaPuntualRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA_PUNTUAL, uuid));
        String snapshotAnterior = buildReservaPuntualSnapshot(reservaPuntual);

        reservaPuntual.setFechaUsoReal(fechaUsoReal);

        ReservaPuntual reservaPuntualActualizada = reservaPuntualRepository.save(reservaPuntual);
        registrarAuditoria(
                reservaPuntualActualizada.getReserva(),
                "REGISTER_REAL_USE",
                reservaPuntualActualizada.getReserva().getEstadoReserva(),
                reservaPuntualActualizada.getReserva().getEstadoReserva(),
                null,
                "Uso real registrado para reserva puntual",
                ReservaAuditoriaSnapshot.change(
                        snapshotAnterior,
                        buildReservaPuntualSnapshot(reservaPuntualActualizada))
        );
        return ReservaPuntualMapper.toDto(reservaPuntualActualizada, true);
    }

    @Override
    @Transactional
    public String eliminarReserva(String uuid) {
        try {
            ReservaPuntual reserva = reservaPuntualRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA_PUNTUAL, uuid));

            registrarAuditoria(
                    reserva.getReserva(),
                    "DELETE_PUNTUAL",
                    reserva.getReserva().getEstadoReserva(),
                    reserva.getReserva().getEstadoReserva(),
                    null,
                    "Detalle de reserva puntual desactivado",
                    buildReservaPuntualSnapshot(reserva)
            );
            reservaPuntualRepository.delete(reserva);

            return "Desactivación exitosa del RESERVA";
        } catch (DataAccessException e) {
            throw new RuntimeException("Error al intentar desactivar el RESERVA. Por favor, inténtelo de nuevo más tarde.", e);
        }
    }
    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findByCategoria(String categoria) {
        List<ReservaPuntual> reservasPuntuales = reservaPuntualRepository.findByCategoria(categoria);

        return reservasPuntuales.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaPuntualDto> findByCantidadPersonasBetween(Integer cantidadMin, Integer cantidadMax) {
        List<ReservaPuntual> reservasPuntuales = reservaPuntualRepository.findByCantidadPersonasBetween(cantidadMin, cantidadMax);

        return reservasPuntuales.stream()
                .map(reservaPuntual -> ReservaPuntualMapper.toDto(reservaPuntual, false))
                .collect(Collectors.toList());
    }

    private Reserva getReserva(String uuid) {
        return reservaRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
    }

    private void registrarAuditoria(Reserva reserva, String accion, String estadoAnterior, String estadoNuevo,
                                    String usuarioUuid, String observaciones, String datosCambio) {
        if (reserva == null) {
            return;
        }
        ReservaAuditoria auditoria = new ReservaAuditoria();
        auditoria.setReserva(reserva);
        auditoria.setAccion(accion);
        auditoria.setEstadoAnterior(estadoAnterior);
        auditoria.setEstadoNuevo(estadoNuevo);
        auditoria.setUsuarioUuid(usuarioUuid);
        auditoria.setObservaciones(observaciones);
        auditoria.setDatosCambio(datosCambio);
        auditoria.setFechaAccion(LocalDateTime.now());
        reservaAuditoriaRepository.save(auditoria);
    }

    private String buildReservaPuntualSnapshot(ReservaPuntual reservaPuntual) {
        return ReservaAuditoriaSnapshot.of(
                "uuid", reservaPuntual.getUuid(),
                "fechaUso", reservaPuntual.getFechaUso(),
                "horaInicio", reservaPuntual.getHoraInicio(),
                "horaFin", reservaPuntual.getHoraFin(),
                "fechaUsoReal", reservaPuntual.getFechaUsoReal(),
                "duracionHoras", reservaPuntual.getDuracionHoras(),
                "cantidadPersonas", reservaPuntual.getCantidadPersonas(),
                "precioBaseAplicado", reservaPuntual.getPrecioBaseAplicado());
    }

    private String safeValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private void notificarCambioHorario(ReservaPuntual reservaPuntual,
                                        LocalDate fechaUsoAnterior,
                                        LocalTime horaInicioAnterior,
                                        LocalTime horaFinAnterior) {
        Reserva reserva = reservaPuntual.getReserva();
        if (reserva == null || reserva.getContribuyente() == null || reserva.getContribuyente().getUuid() == null) {
            return;
        }

        String horarioAnterior = formatHorario(fechaUsoAnterior, horaInicioAnterior, horaFinAnterior);
        String horarioNuevo = formatHorario(reservaPuntual.getFechaUso(), reservaPuntual.getHoraInicio(), reservaPuntual.getHoraFin());
        NotificacionDto comun = new NotificacionDto()
                .setTipo("NOTIFICAR_CAMBIO_HORARIO")
                .setTitulo(ReservaNotificacionFormatter.titulo("Cambio de horario", reserva))
                .setMensaje(ReservaNotificacionFormatter.mensaje(reserva,
                        "El horario cambió de " + horarioAnterior + " a " + horarioNuevo))
                .setPrioridad("INFO")
                .setCanal("APP")
                .setReferenciaTipo("RESERVA")
                .setReferenciaUuid(reservaPuntual.getUuid())
                .setAccionUrl(ReservaNotificacionFormatter.ruta(reserva))
                .setMetadataJson("{\"horarioAnterior\":\"" + horarioAnterior
                        + "\",\"horarioNuevo\":\"" + horarioNuevo + "\"}");
        destinatariosService.publicar(
                "NOTIFICAR_CAMBIO_HORARIO", reserva, comun, comun, null);
    }

    private String formatHorario(LocalDate fechaUso, LocalTime horaInicio, LocalTime horaFin) {
        return safeValue(fechaUso) + " " + safeValue(horaInicio) + "-" + safeValue(horaFin);
    }

    private String obtenerRutaReserva(Reserva reserva) {
        return "recurrente".equalsIgnoreCase(reserva.getTipoReserva())
                ? "/reservations/recurrent"
                : "/reservations/one-time";
    }

}
