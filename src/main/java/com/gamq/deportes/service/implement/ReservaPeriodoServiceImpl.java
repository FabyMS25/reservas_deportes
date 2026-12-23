package com.gamq.deportes.service.implement;

import com.gamq.deportes.audit.ReservaAuditoriaSnapshot;
import com.gamq.deportes.dto.ReservaPeriodoDto;
import com.gamq.deportes.dto.ReservaPeriodoFilter;
import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.dto.mapper.ReservaMapper;
import com.gamq.deportes.dto.mapper.ReservaPeriodoMapper;
import com.gamq.deportes.model.*;
import com.gamq.deportes.repository.ReservaAuditoriaRepository;
import com.gamq.deportes.repository.ReservaPeriodoRepository;
import com.gamq.deportes.repository.ReservaRepository;
import com.gamq.deportes.repository.EstudianteEscuelaRepository;
import com.gamq.deportes.security.DeportesPrincipal;
import com.gamq.deportes.service.ReservaPeriodoService;
import com.gamq.deportes.exception.NotFoundException;
import com.gamq.deportes.exception.NullReferenceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.gamq.deportes.enums.EntityType.RESERVA_PERIODO;
import static com.gamq.deportes.enums.EntityType.RESERVA;
import static com.gamq.deportes.enums.EntityType.ESTUDIANTE_ESCUELA;
import com.gamq.deportes.utils.OrdenListados;

@Component
public class ReservaPeriodoServiceImpl implements ReservaPeriodoService {

    @Autowired
    private ReservaRuatRevisionService ruatRevisionService;
    @Autowired
    private com.gamq.deportes.security.ReservationListScope listScope;


    @Autowired
    private ReservaPeriodoRepository reservaPeriodoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private ReservaAuditoriaRepository reservaAuditoriaRepository;

    @Autowired
    private EstudianteEscuelaRepository estudianteEscuelaRepository;

    @Autowired
    private com.gamq.deportes.service.EstudianteEscuelaService estudianteService;

    @Override
    @Transactional
    public List<ReservaPeriodoDto> historialPorEstudiante(String estudianteUuid) {
        estudianteService.findByUuid(estudianteUuid); // Validates access to this enrollment.
        return reservaPeriodoRepository.findHistorialByEstudianteUuid(estudianteUuid).stream()
                .map(periodo -> ReservaPeriodoMapper.toDto(periodo, true))
                .collect(Collectors.toList());
    }

    @Override
    public List<ReservaPeriodoDto> obtenerTodos() {
        // Keep the no-pagination duplicate-check catalog under the same role
        // scope as the paginated monthly list (admin: all, staff: assigned
        // complex, taxpayer: own payer/tutor/represented-school records).
        List<ReservaPeriodo> reservasPeriodo = reservaPeriodoRepository.findAll(
                listScope.periodos(), OrdenListados.masRecientes("idReservaPeriodo"));
        return reservasPeriodo.stream()
                .map(reserva -> ReservaPeriodoMapper.toDto(reserva, true))
                .collect(Collectors.toList());
    }
    @Override
    public List<ReservaPeriodoDto> findByEstudianteUuid(String estudianteUuid) {
        List<ReservaPeriodo> reservasPeriodo = reservaPeriodoRepository.findByEstudianteUuid(estudianteUuid);
        return reservasPeriodo.stream()
                .map(reserva -> ReservaPeriodoMapper.toDto(reserva, true))
                .collect(Collectors.toList());
    }
    @Override
    @Transactional(Transactional.TxType.NOT_SUPPORTED)
    public Page<ReservaPeriodoDto> obtenerReservasConFiltros(ReservaPeriodoFilter filter, Pageable pageable) {
        Specification<ReservaPeriodo> spec = listScope.periodos();
        final Specification<ReservaPeriodo> reviewScope = spec;
        LocalDate now = LocalDate.now(java.time.ZoneId.of("America/La_Paz"));
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();

        // Apply tab filtering FIRST (before other filters)
        if (filter.getTab() != null && filter.getTab() > 0) {
            switch (filter.getTab()) {
                case 1: // SOLICITADA
                    spec = spec.and((root, query, cb) ->
                            cb.equal(root.join("reserva", JoinType.LEFT).get("estadoReserva"), "SOLICITADA"));
                    break;

                case 2: // PENDIENTE
                    spec = spec.and((root, query, cb) ->
                            cb.equal(root.join("reserva", JoinType.LEFT).get("estadoReserva"), "PENDIENTE"));
                    break;

                case 3: // PAGADA
                    spec = spec.and((root, query, cb) ->
                            cb.equal(root.join("reserva", JoinType.LEFT).get("estadoReserva"), "PAGADA"));
                    break;

                case 4: // Mes en Curso (EN_CURSO) - Filter by current month/year
                    spec = spec.and((root, query, cb) ->
                            cb.and(
                                    cb.equal(root.get("año"), currentYear),
                                    cb.equal(root.get("mes"), currentMonth),
                                    cb.equal(root.join("reserva", JoinType.LEFT).get("estadoReserva"), "EN_CURSO")
                            ));
                    break;

                case 5: // COMPLETADA
                    spec = spec.and((root, query, cb) ->
                            cb.equal(root.join("reserva", JoinType.LEFT).get("estadoReserva"), "COMPLETADA"));
                    break;

                case 6: // Canceladas/Expiradas (multiple states)
                    List<String> estados = Arrays.asList("CANCELADA", "EXPIRADA", "NO_SHOW");
                    spec = spec.and((root, query, cb) ->
                            root.join("reserva", JoinType.LEFT).get("estadoReserva").in(estados));
                    break;

                default:
                    // Tab 0 - Todas, no filter needed
                    break;
            }

        }
        if (filter.getEstadoReserva() != null && !filter.getEstadoReserva().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.join("reserva", JoinType.LEFT).get("estadoReserva"), filter.getEstadoReserva()));
        }
        if (filter.getEstadoValidacion() != null && !filter.getEstadoValidacion().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.join("reserva", JoinType.LEFT).get("estadoValidacion"), filter.getEstadoValidacion()));
        }
        if (filter.getCategoria() != null && !filter.getCategoria().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("categoria")), "%" + filter.getCategoria().toLowerCase() + "%"));
        }
        if (filter.getEscuelaFiltro() != null && !filter.getEscuelaFiltro().isEmpty()) {
            spec = spec.and((root, query, cb) -> {
                Join<ReservaPeriodo, Reserva> reservaJoin = root.join("reserva", JoinType.LEFT);
                Join<Reserva, Organizacion> organizacionJoin = reservaJoin.join("organizacion", JoinType.LEFT);
                return cb.equal(organizacionJoin.get("uuid"), filter.getEscuelaFiltro());
            });
        }
        if (filter.getPeriodoFiltro() != null && !filter.getPeriodoFiltro().isEmpty()) {
            String[] parts = filter.getPeriodoFiltro().split("-");
            if (parts.length == 2) {
                int año = Integer.parseInt(parts[0]);
                int mes = Integer.parseInt(parts[1]);
                spec = spec.and((root, query, cb) ->
                        cb.and(
                                cb.equal(root.get("año"), año),
                                cb.equal(root.get("mes"), mes)
                        ));
            }
        }
        if (filter.getSearchTerm() != null && !filter.getSearchTerm().isEmpty()) {
            String searchTerm = "%" + filter.getSearchTerm().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> {
                Join<ReservaPeriodo, Reserva> reservaJoin = root.join("reserva", JoinType.LEFT);
                Join<ReservaPeriodo, EstudianteEscuela> estudianteJoin = root.join("estudianteEscuela", JoinType.LEFT);
                Join<Reserva, Organizacion> organizacionJoin = reservaJoin.join("organizacion", JoinType.LEFT);
                Join<Reserva, CampoDeportivo> campoJoin = reservaJoin.join("campoDeportivo", JoinType.LEFT);
                Join<CampoDeportivo, ComplejoDeportivo> complejoJoin = campoJoin.join("complejo", JoinType.LEFT);
                Join<EstudianteEscuela, Estudiante> personaEstudianteJoin =
                        estudianteJoin.join("estudiante", JoinType.LEFT);
                return cb.or(
                        // Personal data belongs to the independent student, not to the enrollment.
                        cb.like(cb.lower(personaEstudianteJoin.get("nombreCompleto")), searchTerm),
                        cb.like(cb.lower(estudianteJoin.get("matricula")), searchTerm),
                        cb.like(cb.lower(personaEstudianteJoin.get("numeroDocumento")), searchTerm),
                        // Organización fields
                        cb.like(cb.lower(organizacionJoin.get("nombre")), searchTerm),
                        cb.like(cb.lower(organizacionJoin.get("disciplina")), searchTerm),
                        cb.like(cb.lower(organizacionJoin.get("entrenador")), searchTerm),
                        // Reserva fields
                        cb.like(cb.lower(reservaJoin.get("numeroReserva")), searchTerm),
                        cb.like(cb.lower(reservaJoin.get("numeroTasa")), searchTerm),
                        cb.like(cb.lower(reservaJoin.get("montoTotal").as(String.class)), searchTerm),
                        // Campo and Complejo fields
                        cb.like(cb.lower(campoJoin.get("nombre")), searchTerm),
                        cb.like(cb.lower(complejoJoin.get("nombre")), searchTerm)
                );
            });
        }
        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    OrdenListados.masRecientes("idReservaPeriodo"));
        }
        final Specification<ReservaPeriodo> listSpec = spec;
        final Pageable listPage = pageable;
        if (Boolean.FALSE.equals(filter.getRevisarEstados())) {
            return ruatRevisionService.leerPagina(() -> reservaPeriodoRepository.findAll(listSpec, listPage),
                    r -> ReservaPeriodoMapper.toDto(r, true));
        }
        return ruatRevisionService.revisarLista(
                () -> reservaPeriodoRepository.findAll(listSpec, listPage),
                r -> r.getReserva(), r -> ReservaPeriodoMapper.toDto(r, true),
                after -> reservaPeriodoRepository.findAll(
                        ReservaRuatRevisionService.candidatas(reviewScope, "reserva", after),
                        PageRequest.of(0, 100, Sort.by("reserva.idReserva"))));
    }

    @Override
    @Transactional(Transactional.TxType.NOT_SUPPORTED)
    public Page<ReservaDto> obtenerReservasAgrupadasConFiltros(ReservaPeriodoFilter filter, Pageable pageable) {
        Specification<Reserva> spec = listScope.periodReservations();
        Specification<Reserva> reviewScope = spec;

        String estadoReserva = filter.getEstadoReserva();
        if (filter.getTab() != null) {
            switch (filter.getTab()) {
                case 1 -> estadoReserva = "PENDIENTE";
                case 2 -> estadoReserva = "PAGADA";
                case 3 -> estadoReserva = "EN_CURSO";
                case 4 -> estadoReserva = "COMPLETADA";
                case 5, 6 -> estadoReserva = "CANCELADA";
                default -> { }
            }
        }
        if (estadoReserva != null && !estadoReserva.isBlank()) {
            String resolvedEstadoReserva = estadoReserva;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("estadoReserva"), resolvedEstadoReserva));
        }
        if (filter.getEstadoValidacion() != null && !filter.getEstadoValidacion().isBlank()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("estadoValidacion"), filter.getEstadoValidacion()));
        }
        if (filter.getEscuelaFiltro() != null && !filter.getEscuelaFiltro().isBlank()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.join("organizacion", JoinType.LEFT).get("uuid"), filter.getEscuelaFiltro()));
        }
        if (filter.getMesFiltro() != null || filter.getAnioFiltro() != null) {
            spec = spec.and((root, query, cb) -> {
                jakarta.persistence.criteria.Subquery<Long> matchingPeriod = query.subquery(Long.class);
                jakarta.persistence.criteria.Root<ReservaPeriodo> period =
                        matchingPeriod.from(ReservaPeriodo.class);
                jakarta.persistence.criteria.Predicate matches = cb.equal(period.get("reserva"), root);
                if (filter.getMesFiltro() != null) {
                    matches = cb.and(matches, cb.equal(period.get("mes"), filter.getMesFiltro()));
                }
                if (filter.getAnioFiltro() != null) {
                    matches = cb.and(matches, cb.equal(period.get("año"), filter.getAnioFiltro()));
                }
                matchingPeriod.select(period.get("idReservaPeriodo")).where(matches);
                return cb.exists(matchingPeriod);
            });
        }
        if (filter.getSearchTerm() != null && !filter.getSearchTerm().isBlank()) {
            String term = "%" + filter.getSearchTerm().trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> {
                Join<Reserva, Contribuyente> contributor = root.join("contribuyente", JoinType.LEFT);
                Join<Reserva, Organizacion> organization = root.join("organizacion", JoinType.LEFT);
                Join<Reserva, CampoDeportivo> field = root.join("campoDeportivo", JoinType.LEFT);
                Join<CampoDeportivo, ComplejoDeportivo> complex = field.join("complejo", JoinType.LEFT);
                jakarta.persistence.criteria.Subquery<Long> matchingPeriod = query.subquery(Long.class);
                jakarta.persistence.criteria.Root<ReservaPeriodo> period =
                        matchingPeriod.from(ReservaPeriodo.class);
                Join<ReservaPeriodo, EstudianteEscuela> enrollment =
                        period.join("estudianteEscuela", JoinType.LEFT);
                Join<EstudianteEscuela, Estudiante> student = enrollment.join("estudiante", JoinType.LEFT);
                jakarta.persistence.criteria.Predicate periodMatches = cb.or(
                        cb.like(cb.lower(student.get("nombreCompleto")), term),
                        cb.like(cb.lower(student.get("numeroDocumento")), term),
                        cb.like(cb.lower(enrollment.get("matricula")), term),
                        cb.like(cb.lower(period.get("matricula")), term),
                        cb.like(cb.lower(period.get("mes").as(String.class)), term),
                        cb.like(cb.lower(period.get("año").as(String.class)), term)
                );
                matchingPeriod.select(period.get("idReservaPeriodo"))
                        .where(cb.equal(period.get("reserva"), root), periodMatches);
                return cb.or(
                        cb.like(cb.lower(cb.concat(cb.concat(cb.coalesce(contributor.get("nombre"), ""), " "),
                                cb.concat(cb.coalesce(contributor.get("primerApellido"), ""),
                                        cb.concat(" ", cb.coalesce(contributor.get("segundoApellido"), ""))))), term),
                        cb.like(cb.lower(organization.get("nombre")), term),
                        cb.like(cb.lower(organization.get("disciplina")), term),
                        cb.like(cb.lower(organization.get("entrenador")), term),
                        cb.like(cb.lower(root.get("numeroReserva")), term),
                        cb.like(cb.lower(root.get("numeroTasa")), term),
                        cb.like(cb.lower(field.get("nombre")), term),
                        cb.like(cb.lower(complex.get("nombre")), term),
                        cb.exists(matchingPeriod)
                );
            });
        }

        final Specification<Reserva> listSpec = spec;
        if (Boolean.FALSE.equals(filter.getRevisarEstados())) {
            return ruatRevisionService.leerPagina(() -> reservaRepository.findAll(listSpec, pageable), ReservaMapper::toDto);
        }
        return ruatRevisionService.revisarLista(
                () -> reservaRepository.findAll(listSpec, pageable),
                reserva -> reserva,
                ReservaMapper::toDto,
                after -> reservaRepository.findAll(
                        ReservaRuatRevisionService.candidatas(reviewScope, "", after),
                        PageRequest.of(0, 100, Sort.by("idReserva"))));
    }

     @Override
    public ReservaPeriodoDto findByUuid(String uuid) {
        Optional<ReservaPeriodo> reservaPeriodoOptional = reservaPeriodoRepository.findByUuid(uuid);
        if (reservaPeriodoOptional.isPresent()) {
            return ReservaPeriodoMapper.toDto(reservaPeriodoOptional.get(),true);
        } else {
            throw new NotFoundException(RESERVA_PERIODO, uuid);
        }
    }

    @Override
    public List<ReservaPeriodoDto> findByReservaUuid(String reservaUuid) {
        List<ReservaPeriodo> detalles = reservaPeriodoRepository.findByReservaUuid(reservaUuid);
        if (detalles.isEmpty()) {
            throw new NotFoundException(RESERVA_PERIODO, reservaUuid);
        }
        return detalles.stream()
                .map(detalle -> ReservaPeriodoMapper.toDto(detalle, false))
                .collect(Collectors.toList());
    }

    @Override
    public List<ReservaPeriodoDto> findByPeriodo(String periodo) {
        String[] partes = periodo == null ? new String[0] : periodo.split("-");
        if (partes.length != 2) {
            throw new IllegalArgumentException("El periodo debe tener formato YYYY-MM");
        }
        final int anio;
        final int mes;
        try {
            anio = Integer.parseInt(partes[0]);
            mes = Integer.parseInt(partes[1]);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("El periodo debe tener formato YYYY-MM", ex);
        }
        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException("El mes del periodo debe estar entre 1 y 12");
        }
        List<ReservaPeriodo> reservasPeriodo = reservaPeriodoRepository.findByPeriodo(anio, mes);
        return reservasPeriodo.stream()
                .map(reserva -> ReservaPeriodoMapper.toDto(reserva, true))
                .collect(Collectors.toList());
    }


    @Override
    public List<ReservaPeriodoDto> findByContribuyenteUuid(String contribuyenteUuid) {
        List<ReservaPeriodo> reservasPeriodo = reservaPeriodoRepository.findByContribuyenteUuid(contribuyenteUuid);
        return reservasPeriodo.stream()
                .map(reserva -> ReservaPeriodoMapper.toDto(reserva, true))
                .collect(Collectors.toList());
    }

    @Override
    public List<ReservaPeriodoDto> findByOrganizacionUuid(String organizacionUuid) {
        List<ReservaPeriodo> reservasPeriodo = reservaPeriodoRepository.findByOrganizacionUuid(organizacionUuid);
        return reservasPeriodo.stream()
                .map(reserva -> ReservaPeriodoMapper.toDto(reserva, true))
                .collect(Collectors.toList());
    }


    @Override
    @Transactional
    public ReservaPeriodoDto crearReservaPeriodo(ReservaPeriodoDto reservaPeriodoDto) {
        if (reservaPeriodoDto != null) {
            // Verify reserva exists if provided
            if (reservaPeriodoDto.getReservaDto() != null && reservaPeriodoDto.getReservaDto().getUuid() != null) {
                Reserva reserva = reservaRepository.findByUuid(reservaPeriodoDto.getReservaDto().getUuid())
                        .orElseThrow(() -> new NotFoundException(RESERVA, reservaPeriodoDto.getReservaDto().getUuid()));

                ReservaPeriodo nuevaReservaPeriodo = ReservaPeriodoMapper.toEntity(reservaPeriodoDto);
                nuevaReservaPeriodo.setReserva(reserva);
                if (!"periodo".equalsIgnoreCase(reserva.getTipoReserva())) {
                    throw new IllegalArgumentException("Los detalles de periodo solo pueden pertenecer a reservas tipo periodo");
                }
                EstudianteEscuela inscripcion = resolveEstudiante(reservaPeriodoDto);
                validarInscripcionParaReserva(inscripcion, reserva);
                validarAccesoMensualidadParaContribuyente(inscripcion, reserva);
                if (reservaPeriodoRepository.existsByEstudianteEscuelaUuidAndMesAndAño(
                        inscripcion.getUuid(), nuevaReservaPeriodo.getMes(), nuevaReservaPeriodo.getAño())) {
                    throw new IllegalArgumentException("Ya existe una mensualidad para este estudiante, escuela y mes");
                }
                nuevaReservaPeriodo.setEstudianteEscuela(inscripcion);
                nuevaReservaPeriodo.setMatricula(inscripcion.getMatricula());

                ReservaPeriodo reservaPeriodoGuardada = reservaPeriodoRepository.save(nuevaReservaPeriodo);
                registrarAuditoria(
                        reserva,
                        "CREATE_PERIODO",
                        reserva.getEstadoReserva(),
                        reserva.getEstadoReserva(),
                        null,
                        "Detalle de reserva periodo creado",
                        buildReservaPeriodoSnapshot(reservaPeriodoGuardada)
                );
                return ReservaPeriodoMapper.toDto(reservaPeriodoGuardada,false);
            } else {
                throw new NullReferenceException(RESERVA); // Fixed: Use EntityType instead of String
            }
        } else {
            throw new NullReferenceException(RESERVA_PERIODO);
        }
    }

    @Override
    @Transactional
    public ReservaPeriodoDto actualizarReservaPeriodo(ReservaPeriodoDto reservaPeriodoDto) {
        if (reservaPeriodoDto != null) {
            Optional<ReservaPeriodo> reservaPeriodoOptional = reservaPeriodoRepository.findByUuid(reservaPeriodoDto.getUuid());

            if (reservaPeriodoOptional.isPresent()) {
                ReservaPeriodo reservaPeriodoExistente = reservaPeriodoOptional.get();
                String snapshotAnterior = buildReservaPeriodoSnapshot(reservaPeriodoExistente);
                if (reservaPeriodoExistente.getReserva().getNumeroTasa() != null
                        && !reservaPeriodoExistente.getReserva().getNumeroTasa().isBlank()) {
                    throw new IllegalStateException("No se pueden editar los detalles de una mensualidad con tasa registrada");
                }
                // The observation belongs to the matriz reserva, never to the
                // period detail. Allow the period form to update that matrix
                // value without creating a duplicate child field.
                if (reservaPeriodoDto.getReservaDto() != null
                        && reservaPeriodoDto.getReservaDto().getObservaciones() != null) {
                    ValidacionObservacion.validar(reservaPeriodoDto.getReservaDto().getObservaciones());
                    // Keep the exact text submitted by the form. Validation is
                    // performed without rewriting the user's observation.
                    reservaPeriodoExistente.getReserva().setObservaciones(
                            reservaPeriodoDto.getReservaDto().getObservaciones());
                }
                ReservaPeriodoMapper.updateEntityFromDto(reservaPeriodoDto, reservaPeriodoExistente);
                if (reservaPeriodoDto.getEstudianteEscuelaDto() != null) {
                    EstudianteEscuela inscripcion = resolveEstudiante(reservaPeriodoDto);
                    validarInscripcionParaReserva(inscripcion, reservaPeriodoExistente.getReserva());
                    reservaPeriodoExistente.setEstudianteEscuela(inscripcion);
                    reservaPeriodoExistente.setMatricula(inscripcion.getMatricula());
                }
                validarAccesoMensualidadParaContribuyente(
                        reservaPeriodoExistente.getEstudianteEscuela(),
                        reservaPeriodoExistente.getReserva());
                if (reservaPeriodoRepository.existsByEstudianteEscuelaUuidAndMesAndAñoAndUuidNot(
                        reservaPeriodoExistente.getEstudianteEscuela().getUuid(),
                        reservaPeriodoExistente.getMes(),
                        reservaPeriodoExistente.getAño(),
                        reservaPeriodoExistente.getUuid())) {
                    throw new IllegalArgumentException("Ya existe una mensualidad para este estudiante, escuela y mes");
                }

                ReservaPeriodo reservaPeriodoActualizada = reservaPeriodoRepository.save(reservaPeriodoExistente);
                registrarAuditoria(
                        reservaPeriodoActualizada.getReserva(),
                        "UPDATE_PERIODO",
                        reservaPeriodoActualizada.getReserva().getEstadoReserva(),
                        reservaPeriodoActualizada.getReserva().getEstadoReserva(),
                        null,
                        "Detalle de reserva periodo actualizado",
                        ReservaAuditoriaSnapshot.change(
                                snapshotAnterior,
                                buildReservaPeriodoSnapshot(reservaPeriodoActualizada))
                );
                return ReservaPeriodoMapper.toDto(reservaPeriodoActualizada,false);
            } else {
                throw new NotFoundException(RESERVA_PERIODO, reservaPeriodoDto.getUuid());
            }
        } else {
            throw new NullReferenceException(RESERVA_PERIODO);
        }
    }

    @Override
    @Transactional
    public String eliminarReservaPeriodo(String uuid) {
        ReservaPeriodo reservaPeriodo = reservaPeriodoRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA_PERIODO, uuid));
        validarAccesoMensualidadParaContribuyente(
                reservaPeriodo.getEstudianteEscuela(),
                reservaPeriodo.getReserva());
        registrarAuditoria(
                reservaPeriodo.getReserva(),
                "DELETE_PERIODO",
                reservaPeriodo.getReserva().getEstadoReserva(),
                reservaPeriodo.getReserva().getEstadoReserva(),
                null,
                "Detalle de reserva periodo desactivado",
                buildReservaPeriodoSnapshot(reservaPeriodo)
        );
        reservaPeriodoRepository.delete(reservaPeriodo);
        return "Eliminación exitosa de la reserva de periodo con UUID: " + uuid;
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

    private String buildReservaPeriodoSnapshot(ReservaPeriodo reservaPeriodo) {
        EstudianteEscuela estudiante = reservaPeriodo.getEstudianteEscuela();
        return ReservaAuditoriaSnapshot.of(
                "uuid", reservaPeriodo.getUuid(),
                "mes", reservaPeriodo.getMes(),
                "anio", reservaPeriodo.getAño(),
                "matricula", reservaPeriodo.getMatricula(),
                "disciplina", reservaPeriodo.getDisciplina(),
                "estudianteEscuelaUuid", estudiante == null ? null : estudiante.getUuid(),
                "observacionesReserva", reservaPeriodo.getReserva() == null
                        ? null : reservaPeriodo.getReserva().getObservaciones());
    }

    private EstudianteEscuela resolveEstudiante(ReservaPeriodoDto dto) {
        if (dto.getEstudianteEscuelaDto() == null
                || dto.getEstudianteEscuelaDto().getUuid() == null
                || dto.getEstudianteEscuelaDto().getUuid().trim().isEmpty()) {
            throw new IllegalArgumentException("El estudiante es requerido en cada detalle de periodo");
        }
        return estudianteEscuelaRepository.findByUuid(dto.getEstudianteEscuelaDto().getUuid())
                .orElseThrow(() -> new NotFoundException(
                        ESTUDIANTE_ESCUELA, dto.getEstudianteEscuelaDto().getUuid()));
    }

    private void validarInscripcionParaReserva(EstudianteEscuela inscripcion, Reserva reserva) {
        if (!inscripcion.estaActivo()) {
            throw new IllegalArgumentException("La inscripción del estudiante no está activa");
        }
        if (reserva.getOrganizacion() == null
                || !inscripcion.getOrganizacionDto().getUuid()
                .equals(reserva.getOrganizacion().getUuid())) {
            throw new IllegalArgumentException(
                    "La inscripción del estudiante no pertenece a la escuela de la mensualidad");
        }
    }

    private void validarAccesoMensualidadParaContribuyente(EstudianteEscuela inscripcion, Reserva reserva) {
        String contribuyenteUuid = contribuyenteActualUuid();
        if (contribuyenteUuid == null) {
            return;
        }
        boolean esPagador = reserva.getContribuyente() != null
                && contribuyenteUuid.equals(reserva.getContribuyente().getUuid());
        boolean esTutor = inscripcion.getContribuyenteDto() != null
                && contribuyenteUuid.equals(inscripcion.getContribuyenteDto().getUuid());
        boolean representaEscuela = reserva.getOrganizacion() != null
                && reserva.getOrganizacion().tieneRepresentante(contribuyenteUuid);
        if (!esPagador && !esTutor && !representaEscuela) {
            throw new IllegalArgumentException(
                    "No tiene autorización para administrar esta mensualidad");
        }
    }

    private String contribuyenteActualUuid() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof DeportesPrincipal)) {
            return null;
        }
        DeportesPrincipal principal = (DeportesPrincipal) authentication.getPrincipal();
        return "TAXPAYER".equalsIgnoreCase(principal.getUserType()) ? principal.getSubject() : null;
    }
}
