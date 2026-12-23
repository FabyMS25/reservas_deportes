package com.gamq.deportes.service.implement;

import com.gamq.deportes.audit.ReservaAuditoriaSnapshot;
import com.gamq.deportes.dto.ClasificadorRuatDto;
import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.dto.ReservaBorderouxDto;
import com.gamq.deportes.dto.ReservaBorderouxTalonarioDto;
import com.gamq.deportes.dto.NotificacionDto;
import com.gamq.deportes.dto.mapper.ReservaMapper;
import com.gamq.deportes.dto.mapper.ClasificadorRuatMapper;
import com.gamq.deportes.dto.mapper.ReservaBorderouxMapper;
import com.gamq.deportes.dto.mapper.ReservaBorderouxTalonarioMapper;
import com.gamq.deportes.dto.mapper.ReservaPeriodoMapper;
import com.gamq.deportes.dto.mapper.ReservaPuntualMapper;
import com.gamq.deportes.dto.mapper.ReservaRecurrenteMapper;
import com.gamq.deportes.dto.mapper.ReservaTarifaDetalleMapper;
import com.gamq.deportes.model.*;
import com.gamq.deportes.repository.*;
import com.gamq.deportes.service.ReservaService;
import com.gamq.deportes.service.ReservaServicesService;
import com.gamq.deportes.exception.NotFoundException;
import com.gamq.deportes.exception.NullReferenceException;
import com.gamq.deportes.utils.OrdenListados;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.gamq.deportes.security.DeportesPrincipal;
import java.time.Duration;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.persistence.criteria.JoinType;
import static com.gamq.deportes.enums.EntityType.*;

@Service
@Transactional
public class ReservaServiceImpl implements ReservaService {

    private static final Logger logger = LoggerFactory.getLogger(ReservaServiceImpl.class);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private static final String NOTIFICAR_REGISTRO_RESERVA = "NOTIFICAR_REGISTRO_RESERVA";
    private static final String NOTIFICAR_RESULTADO_SOLICITUD = "NOTIFICAR_RESULTADO_SOLICITUD";
    private static final String NOTIFICAR_RESERVA_ANULADA = "NOTIFICAR_RESERVA_ANULADA";
    private static final String HORAS_VALIDACION_PAGO = "HORAS_VALIDACION_PAGO";
    private static final String HORAS_VALIDACION_PAGO_EVENTOS = "HORAS_VALIDACION_PAGO_EVENTOS";
    private static final String HORAS_VALIDACION_PAGO_RECURRENTES = "HORAS_VALIDACION_PAGO_RECURRENTES";
    private static final int HORAS_VALIDACION_PAGO_DEFAULT = 4;
    private static final String HORAS_ANTICIPACION_RESERVAS_PUNTUALES = "HORAS_ANTICIPACION_RESERVAS_PUNTUALES";
    private static final String HORAS_ANTICIPACION_RECURRENTES = "HORAS_ANTICIPACION_RECURRENTES";
    private static final String DIAS_ANTICIPACION_EVENTOS = "DIAS_ANTICIPACION_EVENTOS";
    private static final String DURACION_MINIMA_RESERVA = "DURACION_MINIMA_RESERVA";
    private static final String DURACION_MAXIMA_PUNTUALES = "DURACION_MAXIMA_PUNTUALES";
    private static final String DURACION_MAXIMA_EVENTOS = "DURACION_MAXIMA_EVENTOS";
    private static final String DURACION_MAXIMA_RECURRENTES = "DURACION_MAXIMA_RECURRENTES";

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private ReservaServicesService reservaServicesService;

    @Autowired
    private ReservaRuatRevisionService ruatRevisionService;

    @Autowired
    private com.gamq.deportes.service.ApiService apiService;

    @Autowired
    private CampoDeportivoRepository campoDeportivoRepository;

    @Autowired
    private ComplejoDeportivoRepository complejoDeportivoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ContribuyenteRepository contribuyenteRepository;

    @Autowired
    private OrganizacionRepository organizacionRepository;

    @Autowired
    private TarifaRepository tarifaRepository;

    @Autowired
    private TarifaConceptoRepository tarifaConceptoRepository;

    @Autowired
    private EstudianteEscuelaRepository estudianteEscuelaRepository;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private ReservaAuditoriaRepository reservaAuditoriaRepository;

    @Autowired
    private ReservaPuntualRepository reservaPuntualRepository;

    @Autowired
    private ReservaRecurrenteRepository reservaRecurrenteRepository;

    @Autowired
    private ReservaPeriodoRepository reservaPeriodoRepository;

    @Autowired
    private TableroRepository tableroRepository;

    @Autowired
    private ReservationNumberService reservationNumberService;

    @Autowired
    private com.gamq.deportes.security.ConfiguracionResolver configuracionResolver;

    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @Autowired
    private ReservaPeriodoMapper reservaPeriodoMapper;

    @Autowired
    private ReservaNotificacionService reservaNotificacionService;

    @Autowired
    private com.gamq.deportes.security.ReservationListScope listScope;

    @Autowired
    private NotificacionDestinatariosReservaService destinatariosService;

    @Autowired
    private ClasificadorRuatRepository clasificadorRuatRepository;

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    public Page<ReservaDto> obtenerReservas(
            Pageable pageable,
            Integer tab,
            String searchTerm,
            String typeReserva,
            String estadoReserva,
            String estadoValidacion,
            Boolean esReservaGratuita,
            String organization,
            Integer mesFiltro,
            Integer anioFiltro,
            boolean revisarEstados
    ) {

        Specification<Reserva> spec = listScope.reservations();
        if (!revisarEstados && "recurrente".equalsIgnoreCase(typeReserva)
                && organization != null && !organization.isBlank()) {
            spec = spec.or(listScope.basesForTutor(organization));
        }
        final Specification<Reserva> reviewScope = typeReserva == null || typeReserva.isBlank() ? spec
                : spec.and((root, query, cb) -> cb.equal(root.get("tipoReserva"), typeReserva));

        if (tab != null) {
            switch (tab) {
                case 1: // Pendientes de Pago
                    estadoReserva = "PENDIENTE";
                    break;

                case 2: // Pagadas
                    estadoReserva = "PAGADA";
                    break;

                case 3: // Vigentes
                    estadoReserva = "EN_CURSO";
                    break;

                case 4: // Completadas
                    estadoReserva = "COMPLETADA";
                    break;

                case 5: // Canceladas
                case 6: // Canceladas (legacy frontend tab id)
                    estadoReserva = "CANCELADA";
                    break;

                case 0: // Todo
                default:
                    break;
            }
        }

        final String resolvedTypeReserva = typeReserva;
        final String resolvedEstadoReserva = estadoReserva;
        final String resolvedEstadoValidacion = estadoValidacion;
        final Boolean resolvedEsReservaGratuita = esReservaGratuita;
        final String resolvedOrganization = organization;
        final Integer resolvedMesFiltro = mesFiltro;
        final Integer resolvedAnioFiltro = anioFiltro;

        if (resolvedTypeReserva != null && !resolvedTypeReserva.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("tipoReserva"), resolvedTypeReserva));
        }
        if (resolvedEstadoReserva != null && !resolvedEstadoReserva.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("estadoReserva"), resolvedEstadoReserva));
        }
        if (resolvedEstadoValidacion != null && !resolvedEstadoValidacion.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("estadoValidacion"), resolvedEstadoValidacion));
        }
        if (resolvedEsReservaGratuita != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("esReservaGratuita"), resolvedEsReservaGratuita));
        }
        if (resolvedOrganization != null && !resolvedOrganization.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join("organizacion", JoinType.LEFT).get("uuid"), resolvedOrganization));
        }
        if (resolvedMesFiltro != null || resolvedAnioFiltro != null) {
            spec = spec.and((root, query, cb) -> {
                jakarta.persistence.criteria.Subquery<Long> matchingPeriod = query.subquery(Long.class);
                jakarta.persistence.criteria.Root<ReservaPeriodo> period = matchingPeriod.from(ReservaPeriodo.class);
                jakarta.persistence.criteria.Predicate result = cb.and(cb.equal(period.get("reserva"), root),
                        cb.isFalse(period.get("estado")));
                if (resolvedMesFiltro != null) result = cb.and(result, cb.equal(period.get("mes"), resolvedMesFiltro));
                if (resolvedAnioFiltro != null) result = cb.and(result, cb.equal(period.get("año"), resolvedAnioFiltro));
                matchingPeriod.select(period.get("idReservaPeriodo")).where(result);
                return cb.exists(matchingPeriod);
            });
        }
        if (searchTerm != null && !searchTerm.isBlank()) {
            String term = "%" + searchTerm.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> {
                jakarta.persistence.criteria.Join<Reserva, Contribuyente> contributor =
                        root.join("contribuyente", JoinType.LEFT);
                jakarta.persistence.criteria.Join<Reserva, Organizacion> organizationJoin =
                        root.join("organizacion", JoinType.LEFT);
                jakarta.persistence.criteria.Join<Reserva, CampoDeportivo> field =
                        root.join("campoDeportivo", JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(cb.concat(cb.concat(cb.coalesce(contributor.get("nombre"), ""), " "),
                                cb.concat(cb.coalesce(contributor.get("primerApellido"), ""),
                                        cb.concat(" ", cb.coalesce(contributor.get("segundoApellido"), ""))))), term),
                        cb.like(cb.lower(organizationJoin.get("nombre")), term),
                        cb.like(cb.lower(field.get("nombre")), term),
                        cb.like(cb.lower(root.get("numeroReserva")), term),
                        cb.like(cb.lower(root.get("numeroTasa")), term),
                        cb.like(cb.lower(root.get("motivoRechazo")), term),
                        cb.like(cb.lower(root.get("motivoGratuidad")), term)
                );
            });
        }

        final Specification<Reserva> listSpec = spec;
        if (!revisarEstados) return ruatRevisionService.leerPagina(
                () -> reservaRepository.findAll(listSpec, pageable), ReservaMapper::toDto);
        return ruatRevisionService.revisarLista(() -> reservaRepository.findAll(listSpec, pageable),
                r -> r, ReservaMapper::toDto,
                after -> reservaRepository.findAll(
                        ReservaRuatRevisionService.candidatas(reviewScope, "", after),
                        org.springframework.data.domain.PageRequest.of(0, 100,
                                org.springframework.data.domain.Sort.by("idReserva"))));
    }
//    @Override
//    public List<ReservaDto> obtenerReservas() {
//        List<Reserva> reservas = reservaRepository.findAll();
//
//        if (reservas.isEmpty()) {
//            return List.of();
//        }
//
//        return reservas.stream()
//                .map(ReservaMapper::toDto)
//                .collect(Collectors.toList());
//    }

    public Page<ReservaDto> obtenerReservas(Pageable pageable) {
        return reservaRepository.findAll(OrdenListados.conOrdenPorDefecto(pageable, OrdenListados.masRecientes("idReserva")))
                .map(ReservaMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservaDto findByUuid(String uuid) {
        Optional<Reserva> reservaOptional = reservaRepository.findByUuid(uuid);
        if (reservaOptional.isPresent()) {
            return ReservaMapper.toDto(reservaOptional.get());
        } else {
            throw new NotFoundException(RESERVA, uuid);
        }
    }

    @Override
    @Transactional
    public String renovarPublicIdTicket(String uuid) {
        Reserva reserva = reservaRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
        if ("CANCELADA".equalsIgnoreCase(reserva.getEstadoReserva())
                || "EXPIRADA".equalsIgnoreCase(reserva.getEstadoReserva())) {
            throw new IllegalStateException("No se puede renovar el enlace de una reserva cancelada o expirada");
        }
        reserva.setPublicId(UUID.randomUUID());
        return reservaRepository.save(reserva).getPublicId().toString();
    }

    @Override
    @Transactional(readOnly = true)
    public ReservaDto findByNumeroReserva(String numeroReserva) {
        Optional<Reserva> reservaOptional =  reservaRepository.findByNumeroReserva(numeroReserva);
        if (reservaOptional.isPresent()) {
            return ReservaMapper.toDto(reservaOptional.get());
        } else {
            throw new NotFoundException(RESERVA, numeroReserva);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaDto> buscarPorFechaReserva(LocalDateTime fechaIni, LocalDateTime fechaFin) {
        List<Reserva> reservas = reservaRepository.findByFechaReservaBetween(fechaIni, fechaFin);

        if (reservas.isEmpty()) {
            return List.of();
        }
        return reservas.stream()
                .map(ReservaMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ReservaDto> buscarPorFechaReserva(LocalDateTime fechaIni, LocalDateTime fechaFin, Pageable pageable) {
        return reservaRepository.findByFechaReservaBetween(fechaIni, fechaFin, OrdenListados.conOrdenPorDefecto(pageable, OrdenListados.masRecientes("idReserva")))
                .map(ReservaMapper::toDto);
    }
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDto> findReservasByCampoDeportivo(String uuidCampo) {
        try {
            Optional<CampoDeportivo> optional =  campoDeportivoRepository.findByUuid(uuidCampo);
            if (!optional.isPresent()) {
                return List.of();
            }
            List<Reserva> reservas = reservaRepository.findByCampoDeportivoUuid(uuidCampo);
            return reservas.stream()
                    .map(ReservaMapper::toDto)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaDto> findReservasByContribuyente(String uuidContribuyente) {
        try {
            Optional<Contribuyente> optional = contribuyenteRepository.findByUuid(uuidContribuyente);
            if (!optional.isPresent()) {
                return List.of();
            }
            List<Reserva> reservas = reservaRepository.findByContribuyenteUuid(uuidContribuyente);
            return reservas.stream()
                    .map(ReservaMapper::toDto)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return List.of();
        }
    }
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDto> findByEstadoReserva(String estadoReserva) {
        List<Reserva> reservas = reservaRepository.findByEstadoReserva(estadoReserva);
        if (reservas.isEmpty()) {
            return List.of();
        }
        return reservas.stream()
                .map(ReservaMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaDto> findByTipoReserva(String tipoReserva) {
        List<Reserva> reservas = reservaRepository.findByTipoReserva(tipoReserva);

        if (reservas.isEmpty()) {
            return List.of();
        }

        return reservas.stream()
                .map(ReservaMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservaDto> findReservasActivasPorCampoYFecha(String uuidCampo, LocalDateTime fechaIni, LocalDateTime fechaFin) {
        List<Reserva> reservas = reservaRepository.findReservasActivasPorCampoYFecha(uuidCampo, fechaIni, fechaFin);

        if (reservas.isEmpty()) {
            return List.of();
        }

        return reservas.stream()
                .map(ReservaMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ReservaDto> findReservasConflictivas(String uuidCampo, LocalDateTime fechaIni, LocalDateTime fechaFin, String excludeReservaUuid) {
        List<Reserva> reservas = reservaRepository.findReservasConflictivas(uuidCampo, fechaIni, fechaFin, excludeReservaUuid);

        return reservas.stream()
                .map(ReservaMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ReservaDto crearReserva(ReservaDto reservaDto) {
        if (reservaDto == null) {
            throw new NullReferenceException(RESERVA);
        }

        String tipoReserva = reservaDto.getTipoReserva() == null
                ? "" : reservaDto.getTipoReserva().trim();
        if (tipoReserva.isEmpty()) {
            throw new IllegalArgumentException("El tipo de reserva es requerido");
        }
        reservaDto.setTipoReserva(tipoReserva);
        // The default text is selected by the form. The backend only validates
        // the value received and never invents or replaces the user's text.
        ValidacionObservacion.validar(reservaDto.getObservaciones());

        // Validate required fields
        boolean esBorderoux = "borderoux".equalsIgnoreCase(reservaDto.getTipoReserva());
        boolean esPuntualResagada = "puntual_resagada".equalsIgnoreCase(reservaDto.getTipoReserva());
        boolean esServices = "services".equalsIgnoreCase(reservaDto.getTipoReserva());
        boolean esRegistroPorActividades = esBorderoux || esPuntualResagada;
        if (!esRegistroPorActividades
                && (reservaDto.getCampoDeportivoDto() == null
                || reservaDto.getCampoDeportivoDto().getUuid() == null)) {
            throw new IllegalArgumentException("El campo deportivo es requerido");
        }

        if (reservaDto.getContribuyenteDto() == null || reservaDto.getContribuyenteDto().getUuid() == null) {
            throw new IllegalArgumentException("El contribuyente es requerido");
        }

        boolean esPeriodo = "periodo".equalsIgnoreCase(reservaDto.getTipoReserva());
        if (esPeriodo) {
            validarCabeceraPeriodo(reservaDto);
        }
        if (esRegistroPorActividades) {
            validarCabeceraBorderoux(reservaDto);
        }
        if (esPeriodo || esRegistroPorActividades || esServices) {
            if (reservaDto.getNumeroTasa() == null || reservaDto.getNumeroTasa().isBlank()) {
                throw new IllegalArgumentException("Debe registrar primero la tasa en RUAT");
            }
            if (reservaDto.getClasificadorRuatId() == null || reservaDto.getClasificadorRuatId().isBlank()) {
                throw new IllegalArgumentException("La tasa RUAT debe incluir su clasificador");
            }
        }

        // A retry after RUAT has already issued the charge must return the
        // same local aggregate, never create a second reservation for a tasa.
        if ((esPeriodo || esRegistroPorActividades) && reservaDto.getNumeroTasa() != null
                && !reservaDto.getNumeroTasa().isBlank()) {
            Optional<Reserva> existentePorTasa = reservaRepository.findByNumeroTasa(reservaDto.getNumeroTasa().trim());
            if (existentePorTasa.isPresent()) {
                Reserva existente = existentePorTasa.get();
                boolean mismoTipo = reservaDto.getTipoReserva().equalsIgnoreCase(existente.getTipoReserva());
                boolean mismoContribuyente = existente.getContribuyente() != null
                        && existente.getContribuyente().getUuid().equals(reservaDto.getContribuyenteDto().getUuid());
                boolean mismaOrganizacion = (existente.getOrganizacion() == null && reservaDto.getOrganizacionDto() == null)
                        || (existente.getOrganizacion() != null && reservaDto.getOrganizacionDto() != null
                        && existente.getOrganizacion().getUuid().equals(reservaDto.getOrganizacionDto().getUuid()));
                boolean mismoMonto = existente.getMontoTotal() != null && reservaDto.getMontoTotal() != null
                        && existente.getMontoTotal().compareTo(reservaDto.getMontoTotal()) == 0;
                boolean mismoClasificador = Objects.equals(existente.getClasificadorRuatId(), reservaDto.getClasificadorRuatId());
                boolean mismosDetalles = esPeriodo
                        ? mismosDetallesPeriodo(existente, reservaDto)
                        : mismosDetallesBorderoux(existente, reservaDto);
                boolean mismasObservaciones = !esPeriodo || Objects.equals(
                        existente.getObservaciones(), reservaDto.getObservaciones());
                if (mismoTipo && mismoContribuyente && mismaOrganizacion && mismoMonto
                        && mismoClasificador && mismosDetalles && mismasObservaciones) {
                    return ReservaMapper.toDto(existente);
                }
                throw new IllegalArgumentException("La tasa RUAT ya est\u00e1 asociada a otra operaci\u00f3n; no se puede reutilizar");
            }
        }

        CampoDeportivo campoDeportivo = null;
        if (reservaDto.getCampoDeportivoDto() != null
                && reservaDto.getCampoDeportivoDto().getUuid() != null) {
            campoDeportivo = campoDeportivoRepository.findByUuidForReservationCreation(
                            reservaDto.getCampoDeportivoDto().getUuid())
                    .orElseThrow(() -> new NotFoundException(CANCHAS,
                            reservaDto.getCampoDeportivoDto().getUuid()));
        }
        validarReglasOperativasDeReserva(reservaDto, campoDeportivo);
        validarConflictosFinales(reservaDto, campoDeportivo);
        PoliticaEstadoReservaCreacion.validar(reservaDto, campoDeportivo,
                isContributorRequest());
        Contribuyente contribuyente = getContribuyente(reservaDto.getContribuyenteDto().getUuid());
        validarContribuyentePropio(contribuyente);
        validateTaxpayerEligibleForReservation(contribuyente);

        // Handle tarifa - can be null for periodo reservations
        Tarifa tarifa = null;
        if (reservaDto.getTarifaDto() != null && reservaDto.getTarifaDto().getUuid() != null) {
            tarifa = getTarifa(reservaDto.getTarifaDto().getUuid());
        }
        if (tarifa != null && ("puntual".equalsIgnoreCase(reservaDto.getTipoReserva())
                || "recurrente".equalsIgnoreCase(reservaDto.getTipoReserva()) || esPuntualResagada)) {
            ClasificadorRuat clasificador = tarifa.getClasificadorRuat();
            String nombre = clasificador == null ? null : clasificador.getNombre();
            if (!PoliticaClasificadorReserva.permite(reservaDto.getTipoReserva(), nombre)) {
                throw new IllegalArgumentException("El clasificador de la tarifa no corresponde al tipo de reserva");
            }
            if (reservaDto.getClasificadorRuatId() != null && !reservaDto.getClasificadorRuatId().isBlank()
                    && !Objects.equals(reservaDto.getClasificadorRuatId(), clasificador.getUuid())) {
                throw new IllegalArgumentException("El clasificador enviado no coincide con el de la tarifa");
            }
        }
        if (esPuntualResagada) {
            if (tarifa == null) {
                throw new IllegalArgumentException("Debe seleccionar una tarifa puntual para el registro puntual rezagado");
            }
            String tariffComplexUuid = tarifa.getCampoDeportivo() == null
                    || tarifa.getCampoDeportivo().getComplejo() == null
                    ? null
                    : tarifa.getCampoDeportivo().getComplejo().getUuid();
            if (tariffComplexUuid == null || reservaDto.getReservasBorderouxDtoList().stream()
                    .anyMatch(activity -> activity == null
                            || activity.getComplejoDto() == null
                            || !Objects.equals(tariffComplexUuid, activity.getComplejoDto().getUuid()))) {
                throw new IllegalArgumentException(
                        "La tarifa seleccionada debe pertenecer al mismo complejo de todas las actividades");
            }
        }
        Organizacion organizacion = null;
        if (reservaDto.getOrganizacionDto() != null && reservaDto.getOrganizacionDto().getUuid() != null) {
            organizacion = getOrganizacion(reservaDto.getOrganizacionDto().getUuid());
        }
        if (esBorderoux) {
            validarPorcentajesBorderouxContribuyente(reservaDto, organizacion);
            ClasificadorRuatDto clasificadorBorderoux = obtenerClasificadorBorderoux();
            if (!Objects.equals(clasificadorBorderoux.getUuid(), reservaDto.getClasificadorRuatId())) {
                throw new IllegalArgumentException("El clasificador RUAT no corresponde a liquidaciones Borderoux");
            }
        }
        if (tarifa != null && "por_club".equalsIgnoreCase(tarifa.getTipoCobro()) && organizacion == null) {
            throw new IllegalArgumentException("La tarifa por club requiere seleccionar una organizacion");
        }
        validarGratuidadFinal(reservaDto, contribuyente, organizacion);
        validarConsistenciaTotalTarifa(reservaDto);

        // Handle reservation number - FIXED
        String numeroReserva = reservaDto.getNumeroReserva();
        boolean isUserProvided = false;

        if (numeroReserva != null && !numeroReserva.trim().isEmpty()) {
            // Validate user-provided number
            if (!reservationNumberService.isReservationNumberValid(numeroReserva, reservaDto.getTipoReserva())) {
                throw new IllegalArgumentException("Formato de número de reserva inválido: " + numeroReserva);
            }

            if (!reservationNumberService.isReservationNumberAvailable(numeroReserva)) {
                throw new IllegalArgumentException("El número de reserva ya está en uso: " + numeroReserva);
            }
            isUserProvided = true;
        } else {
            // Generate number based on the reservation type
            numeroReserva = reservationNumberService.findNextAvailableReservationNumber(reservaDto.getTipoReserva());
            isUserProvided = false;
        }

        if (isUserProvided) {
            // El formulario envía el número previsualizado; sincronizamos el
            // contador con la secuencia realmente usada.
            reservationNumberService.registrarNumeroUtilizado(reservaDto.getTipoReserva(), numeroReserva);
        }

        Reserva nuevaReserva = ReservaMapper.toEntity(reservaDto);
        // These fields belong exclusively to the server. Values sent by the
        // browser cannot be used to impersonate an existing record or an
        // approval/cancellation event.
        nuevaReserva.setUuid(null);
        nuevaReserva.setPublicId(null);
        nuevaReserva.setEstado(false);
        nuevaReserva.setAutorizadoPor(null);
        nuevaReserva.setAprobadoPor(null);
        nuevaReserva.setAnuladoPor(null);
        nuevaReserva.setFechaAprobacion(null);
        nuevaReserva.setFechaRechazo(null);
        nuevaReserva.setMotivoRechazo(null);
        nuevaReserva.setCampoDeportivo(campoDeportivo);
        nuevaReserva.setContribuyente(contribuyente);
        nuevaReserva.setTarifa(tarifa); // This can be null
        nuevaReserva.setNumeroReserva(numeroReserva);
        nuevaReserva.setTipoReserva(reservaDto.getTipoReserva()); // Ensure tipo is set
        // Audit identity is server-owned; never trust a creadoPor value sent by the browser.
        nuevaReserva.setCreadoPor(usuarioActualUuid());

        if (organizacion != null) {
            nuevaReserva.setOrganizacion(organizacion);
        }

        LocalDateTime fechaCreacion = LocalDateTime.now(java.time.ZoneId.of("America/La_Paz"));
        nuevaReserva.setFechaCreacion(fechaCreacion);
        nuevaReserva.setFechaActualizacion(fechaCreacion);

        boolean requiereAprobacion = "SOLICITADA".equalsIgnoreCase(nuevaReserva.getEstadoReserva())
                || "PENDIENTE".equalsIgnoreCase(nuevaReserva.getEstadoValidacion());
        nuevaReserva.setFechaLimitePago(null);
        if (!requiereAprobacion) {
            aplicarPoliticaPago(nuevaReserva, fechaCreacion);
        }

        if ("puntual".equalsIgnoreCase(reservaDto.getTipoReserva()) && reservaDto.getReservaPuntualDto() != null) {
            ReservaPuntual puntual = ReservaPuntualMapper.toEntity(reservaDto.getReservaPuntualDto(), false);
            puntual.setUuid(null);
            puntual.setReserva(nuevaReserva);
            nuevaReserva.setReservaPuntual(puntual);
        }

        if ("recurrente".equalsIgnoreCase(reservaDto.getTipoReserva()) && reservaDto.getReservaRecurrenteDto() != null) {
            ReservaRecurrente recurrente = ReservaRecurrenteMapper.toEntity(reservaDto.getReservaRecurrenteDto(), false);
            recurrente.setUuid(null);

            if (recurrente.getTablero() != null && recurrente.getTablero().getIdTablero() == null) {
                Tablero tableroGuardado = tableroRepository.save(recurrente.getTablero());
                recurrente.setTablero(tableroGuardado);
            }

            recurrente.setReserva(nuevaReserva);
            nuevaReserva.setReservaRecurrente(recurrente);
        }

        if (esPeriodo) {
            validarContribuyentePuedeGenerarMensualidad(nuevaReserva);
            agregarDetallesPeriodo(nuevaReserva, reservaDto.getReservasPeriodoDtoList());
            validarTotalMensualidad(nuevaReserva, reservaDto.getMontoTotal());
            if (nuevaReserva.getNumeroTasa() == null || nuevaReserva.getNumeroTasa().isBlank()) {
                throw new IllegalArgumentException("La mensualidad requiere el número de tasa generado en RUAT");
            }
        }

        if (esRegistroPorActividades) {
            validarContribuyentePuedeGenerarBorderoux(nuevaReserva);
            agregarReservasBorderoux(nuevaReserva, reservaDto.getReservasBorderouxDtoList());
            // La tasa se registra en RUAT antes de crear la liquidación; el
            // backend sólo persiste el número de tasa junto al clasificador.
            if (nuevaReserva.getNumeroTasa() == null
                    || nuevaReserva.getNumeroTasa().isBlank()) {
                throw new IllegalArgumentException(
                        "El registro requiere el número de tasa generado en RUAT");
            }
        }

        // El clasificador RUAT es obligatorio para toda reserva. El NOT NULL de
        // la tabla sólo impide NULL, no la cadena vacía que envía el frontend
        // cuando la tarifa no tiene clasificador; por eso se valida aquí.
        if (nuevaReserva.getClasificadorRuatId() == null
                || nuevaReserva.getClasificadorRuatId().isBlank()) {
            throw new IllegalArgumentException(
                    "La reserva requiere el clasificador RUAT obtenido al registrar la tasa");
        }

        if (reservaDto.getTarifaDetallesDtoList() != null && !reservaDto.getTarifaDetallesDtoList().isEmpty()) {
            reservaDto.getTarifaDetallesDtoList().forEach(detalleDto -> {
                ReservaTarifaDetalle detalle = ReservaTarifaDetalleMapper.toEntity(detalleDto);
                detalle.setUuid(null);
                detalle.setReserva(nuevaReserva);

                if (detalleDto.getTarifaDto() != null && detalleDto.getTarifaDto().getUuid() != null) {
                    detalle.setTarifa(getTarifa(detalleDto.getTarifaDto().getUuid()));
                }

                if (detalleDto.getTarifaConceptoDto() != null && detalleDto.getTarifaConceptoDto().getUuid() != null) {
                    detalle.setTarifaConcepto(getTarifaConcepto(detalleDto.getTarifaConceptoDto().getUuid()));
                }

                nuevaReserva.getTarifaDetallesList().add(detalle);
            });
        }

        Reserva reservaGuardada = reservaRepository.save(nuevaReserva);
        registrarAuditoria(
                reservaGuardada,
                "CREATE",
                null,
                reservaGuardada.getEstadoReserva(),
                reservaGuardada.getCreadoPor(),
                "Reserva creada",
                buildReservaSnapshot(reservaGuardada)
        );
        boolean esSolicitud = "SOLICITADA".equalsIgnoreCase(reservaGuardada.getEstadoReserva())
                || "PENDIENTE".equalsIgnoreCase(reservaGuardada.getEstadoValidacion());
        notificarReserva(reservaGuardada, NOTIFICAR_REGISTRO_RESERVA,
                esSolicitud ? "Solicitud registrada" : "Reserva creada",
                esSolicitud
                        ? "La solicitud fue registrada y está pendiente de revisión"
                        : "La reserva fue creada correctamente",
                "SUCCESS");
        return ReservaMapper.toDto(reservaGuardada);
    }

    private boolean mismosDetallesPeriodo(Reserva existente, ReservaDto entrante) {
        if (existente.getReservasPeriodoList() == null || entrante.getReservasPeriodoDtoList() == null) return false;
        List<String> guardados = existente.getReservasPeriodoList().stream()
                .map(d -> d.getReservaRecurrenteBase().getUuid() + "|" + d.getEstudianteEscuela().getUuid()
                        + "|" + d.getAño() + "|" + d.getMes())
                .sorted().toList();
        List<String> recibidos = entrante.getReservasPeriodoDtoList().stream()
                .map(d -> d.getReservaRecurrenteBaseDto() == null || d.getEstudianteEscuelaDto() == null
                        ? "INVALID" : d.getReservaRecurrenteBaseDto().getUuid() + "|"
                        + d.getEstudianteEscuelaDto().getUuid() + "|" + d.getAnio() + "|" + d.getMes())
                .sorted().toList();
        return !guardados.isEmpty() && guardados.equals(recibidos);
    }

    private boolean mismosDetallesBorderoux(Reserva existente, ReservaDto entrante) {
        if (existente.getReservasBorderouxList() == null || entrante.getReservasBorderouxDtoList() == null) return false;
        boolean esPuntualResagada = "puntual_resagada".equalsIgnoreCase(entrante.getTipoReserva());
        List<String> guardados = existente.getReservasBorderouxList().stream()
                .map(this::firmaBorderoux)
                .sorted().toList();
        List<String> recibidos = entrante.getReservasBorderouxDtoList().stream()
                .map(actividad -> firmaBorderoux(actividad, esPuntualResagada))
                .sorted().toList();
        return !guardados.isEmpty() && guardados.equals(recibidos);
    }

    private String firmaBorderoux(ReservaBorderoux actividad) {
        String complejo = actividad.getComplejoDeportivo() == null ? "" : actividad.getComplejoDeportivo().getUuid();
        String categoria = actividad.getCategoriaDeportiva() == null ? "" : actividad.getCategoriaDeportiva().getUuid();
        String talonarios = actividad.getTalonariosList().stream()
                .map(t -> t.getSerieTalonario() + "|" + t.getNumeroInicial() + "|" + t.getNumeroFinal()
                        + "|" + t.getCantidadAnuladas() + "|" + decimalFirma(t.getPrecioBoleta())
                        + "|" + decimalFirma(t.getTotalBoletas()) + "|" + decimalFirma(t.getMontoBorderoux()))
                .sorted().collect(Collectors.joining(";"));
        return actividad.getFechaActividad() + "|" + complejo + "|" + categoria + "|"
                + decimalFirma(actividad.getPorcentajeAplicado()) + "|" + decimalFirma(actividad.getSubtotal())
                + "|" + talonarios;
    }

    private String firmaBorderoux(ReservaBorderouxDto actividad, boolean esPuntualResagada) {
        if (actividad == null) return "INVALID";
        String complejo = actividad.getComplejoDto() == null ? "" : Objects.toString(actividad.getComplejoDto().getUuid(), "");
        String categoria = actividad.getCategoriaDeportivaDto() == null ? ""
                : Objects.toString(actividad.getCategoriaDeportivaDto().getUuid(), "");
        BigDecimal porcentaje = esPuntualResagada
                ? BigDecimal.valueOf(100)
                : actividad.getPorcentajeAplicado();
        String talonarios = actividad.getTalonariosDtoList().stream()
                .map(t -> t.getSerieTalonario() + "|" + t.getNumeroInicial() + "|" + t.getNumeroFinal()
                        + "|" + t.getCantidadAnuladas() + "|" + decimalFirma(t.getPrecioBoleta())
                        + "|" + decimalFirma(t.getTotalBoletas()) + "|" + decimalFirma(t.getMontoBorderoux()))
                .sorted().collect(Collectors.joining(";"));
        return actividad.getFechaActividad() + "|" + complejo + "|" + categoria + "|"
                + decimalFirma(porcentaje) + "|" + decimalFirma(actividad.getSubtotal())
                + "|" + talonarios;
    }

    private String decimalFirma(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    @Override
    @Transactional(readOnly = true)
    public ClasificadorRuatDto obtenerClasificadorBorderoux() {
        List<ClasificadorRuat> coincidencias = clasificadorRuatRepository
                .findByNombreContainingIgnoreCase(PoliticaClasificadorReserva.EVENTO).stream()
                .filter(c -> c.getNombre() != null && PoliticaClasificadorReserva.EVENTO.equalsIgnoreCase(c.getNombre().trim()))
                .toList();
        if (coincidencias.size() != 1) {
            throw new IllegalStateException("Se requiere exactamente un clasificador RUAT para eventos en liquidaciones Borderoux");
        }
        ClasificadorRuat clasificador = coincidencias.get(0);
        return ClasificadorRuatMapper.toDto(clasificador);
    }

    private void validateTaxpayerEligibleForReservation(Contribuyente contribuyente) {
        if (Boolean.TRUE.equals(contribuyente.getEstaSancionado())
                || "SANCIONADO".equalsIgnoreCase(contribuyente.getEstadoUsuario())) {
            throw new IllegalStateException(
                    "El contribuyente no puede realizar nuevas reservas mientras su cuenta esté sancionada");
        }
        if (!contribuyente.estaActivo()) {
            throw new IllegalStateException(
                    "El contribuyente debe tener una cuenta activa para realizar nuevas reservas");
        }
    }
    @Override
    public ReservaDto actualizarReserva(ReservaDto reservaDto) {
        if (reservaDto == null) {
            throw new NullReferenceException(RESERVA);
        }
        if (reservaDto.getObservaciones() != null) {
            ValidacionObservacion.validar(reservaDto.getObservaciones());
        }

        Optional<Reserva> reservaOptional = reservaRepository.findByUuid(reservaDto.getUuid());

        if (reservaOptional.isPresent()) {
            Reserva reservaExistente = reservaOptional.get();
            String snapshotAnterior = buildReservaSnapshot(reservaExistente);
            String estadoAnterior = reservaExistente.getEstadoReserva();
            String estadoValidacionAnterior = reservaExistente.getEstadoValidacion();

            // Expiration must only be committed by the RUAT-first review, not by a stale client PUT.
            if ("EXPIRADA".equalsIgnoreCase(reservaDto.getEstadoReserva())
                    && !"EXPIRADA".equalsIgnoreCase(estadoAnterior)) {
                throw new IllegalArgumentException(
                        "La expiración requiere consultar el pago y confirmar la anulación en la revisión RUAT");
            }

            if (reservaExistente.getNumeroTasa() != null && !reservaExistente.getNumeroTasa().isBlank()) {
                throw new IllegalStateException("Una reserva con tasa no admite edición general. Utilice la acción específica autorizada.");
            }
            if (esActualizacionEstadoSimple(reservaDto)) {
                reservaExistente.setEstadoReserva(reservaDto.getEstadoReserva());
                reservaExistente.setFechaActualizacion(
                        reservaDto.getFechaActualizacion() != null
                                ? reservaDto.getFechaActualizacion()
                                : LocalDateTime.now());
                Reserva reservaActualizada = reservaRepository.save(reservaExistente);
                String usuarioActual = usuarioActualUuid();
                registrarAuditoria(
                        reservaActualizada,
                        "UPDATE",
                        estadoAnterior,
                        reservaActualizada.getEstadoReserva(),
                        usuarioActual != null ? usuarioActual : reservaDto.getAprobadoPor(),
                        "Estado de reserva actualizado",
                        ReservaAuditoriaSnapshot.change(
                                snapshotAnterior,
                                buildReservaSnapshot(reservaActualizada))
                );
                return ReservaMapper.toDto(reservaActualizada);
            }

            String creadoPorAnterior = reservaExistente.getCreadoPor();
            ReservaMapper.updateEntityFromDto(reservaDto, reservaExistente);
            // `creado_por` identifies the creator, not the last editor.
            reservaExistente.setCreadoPor(creadoPorAnterior);

            if (!Objects.equals(estadoValidacionAnterior, reservaExistente.getEstadoValidacion())
                    && "RECHAZADA".equalsIgnoreCase(reservaExistente.getEstadoValidacion())) {
                validarMotivo(reservaExistente.getMotivoRechazo(), "El motivo de rechazo es requerido");
            }
            if (!Objects.equals(estadoAnterior, reservaExistente.getEstadoReserva())
                    && "CANCELADA".equalsIgnoreCase(reservaExistente.getEstadoReserva())) {
                validarMotivo(reservaExistente.getMotivoRechazo(), "El motivo de cancelación es requerido");
            }

            if (reservaDto.getCampoDeportivoDto() != null) {
                CampoDeportivo campoDeportivo = getCampoDeportivo(reservaDto.getCampoDeportivoDto().getUuid());
                reservaExistente.setCampoDeportivo(campoDeportivo);
            }

            if (reservaDto.getContribuyenteDto() != null) {
                Contribuyente contribuyente = getContribuyente(reservaDto.getContribuyenteDto().getUuid());
                validarContribuyentePropio(contribuyente);
                reservaExistente.setContribuyente(contribuyente);
            }

            if (reservaDto.getTarifaDto() != null) {
                Tarifa tarifa = getTarifa(reservaDto.getTarifaDto().getUuid());
                reservaExistente.setTarifa(tarifa);
            }

            if (reservaDto.getOrganizacionDto() != null) {
                Organizacion organizacion = getOrganizacion(reservaDto.getOrganizacionDto().getUuid());
                reservaExistente.setOrganizacion(organizacion);
            }

            if ("periodo".equalsIgnoreCase(reservaExistente.getTipoReserva())
                    && reservaDto.getReservasPeriodoDtoList() != null
                    && !reservaDto.getReservasPeriodoDtoList().isEmpty()) {
                actualizarDetallesPeriodo(reservaExistente, reservaDto.getReservasPeriodoDtoList());
            }

            reservaExistente.setFechaActualizacion(LocalDateTime.now());
            aplicarPoliticaPago(reservaExistente);

            Reserva reservaActualizada = reservaRepository.save(reservaExistente);
            String usuarioActual = usuarioActualUuid();
            registrarAuditoria(
                    reservaActualizada,
                    "UPDATE",
                    estadoAnterior,
                    reservaActualizada.getEstadoReserva(),
                    usuarioActual != null ? usuarioActual : reservaDto.getAprobadoPor(),
                    "Reserva actualizada",
                    ReservaAuditoriaSnapshot.change(
                            snapshotAnterior,
                            buildReservaSnapshot(reservaActualizada))
            );
            return ReservaMapper.toDto(reservaActualizada);
        } else {
            throw new NotFoundException(RESERVA, reservaDto.getUuid());
        }
    }

    private boolean esActualizacionEstadoSimple(ReservaDto reservaDto) {
        return reservaDto.getEstadoReserva() != null
                && reservaDto.getFechaReserva() == null
                && reservaDto.getFechaLimitePago() == null
                && reservaDto.getAutorizadoPor() == null
                && reservaDto.getFechaAprobacion() == null
                && reservaDto.getFechaRechazo() == null
                && reservaDto.getMotivoRechazo() == null
                && reservaDto.getAprobadoPor() == null
                && reservaDto.getCreadoPor() == null
                && reservaDto.getAnuladoPor() == null
                && reservaDto.getEstadoValidacion() == null
                && reservaDto.getTipoReserva() == null
                && reservaDto.getNumeroReserva() == null
                && reservaDto.getNumeroTasa() == null
                && reservaDto.getMontoTotal() == null
                && reservaDto.getClasificadorRuatId() == null
                && reservaDto.getCampoDeportivoDto() == null
                && reservaDto.getContribuyenteDto() == null
                && reservaDto.getOrganizacionDto() == null
                && reservaDto.getTarifaDto() == null
                && reservaDto.getReservasPeriodoDtoList() == null
                && reservaDto.getReservaPuntualDto() == null
                && reservaDto.getReservaRecurrenteDto() == null
                && reservaDto.getPagosDtoList() == null
                && reservaDto.getTarifaDetallesDtoList() == null;
    }

    @Override
    @Transactional
    public ReservaDto aprobarReserva(String uuid, String aprobadoPor, String observacion) {
        Reserva reserva = reservaRepository.findByUuidForRevision(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
        String snapshotAnterior = buildReservaSnapshot(reserva);
        String estadoAnterior = reserva.getEstadoReserva();
        String estadoValidacionAnterior = reserva.getEstadoValidacion();

        boolean requiereAprobacion = "puntual".equalsIgnoreCase(reserva.getTipoReserva())
                || "recurrente".equalsIgnoreCase(reserva.getTipoReserva());
        if (requiereAprobacion) {
            // A repeated approval must not restart the payment window or regress the state.
            if ("APROBADA".equalsIgnoreCase(estadoValidacionAnterior)
                    && !"SOLICITADA".equalsIgnoreCase(estadoAnterior)) {
                return ReservaMapper.toDto(reserva);
            }
            if (!"SOLICITADA".equalsIgnoreCase(estadoAnterior)) {
                throw new IllegalArgumentException("Solo se puede aprobar una reserva solicitada");
            }
            // The existing approval flow registers and saves the RUAT rate first.
            if (!Boolean.TRUE.equals(reserva.getEsReservaGratuita())
                    && (reserva.getNumeroTasa() == null || reserva.getNumeroTasa().isBlank())) {
                throw new IllegalArgumentException("Debe registrar la tasa en RUAT antes de aprobar la reserva");
            }
        }

        LocalDateTime fechaAprobacion = LocalDateTime.now(java.time.ZoneId.of("America/La_Paz"));
        if (requiereAprobacion) {
            reserva.setFechaLimitePago(null);
            if (Boolean.TRUE.equals(reserva.getEsReservaGratuita())) {
                reserva.setCancelacionAutomatica(false);
            } else {
                aplicarPoliticaPago(reserva, fechaAprobacion);
            }
        }
        reserva.setEstadoReserva("PENDIENTE");
        reserva.setEstadoValidacion("APROBADA");
        String usuarioActual = usuarioActualUuid();
        String actor = usuarioActual != null ? usuarioActual : aprobadoPor;
        reserva.setAprobadoPor(actor);
        reserva.setFechaAprobacion(fechaAprobacion);
        reserva.setFechaActualizacion(fechaAprobacion);

        Reserva reservaAprobada = reservaRepository.save(reserva);
        registrarAuditoria(
                reservaAprobada,
                "APPROVE",
                estadoAnterior,
                reservaAprobada.getEstadoReserva(),
                actor,
                observacion == null || observacion.isBlank() ? "Reserva aprobada" : observacion.trim(),
                ReservaAuditoriaSnapshot.change(
                        snapshotAnterior,
                        buildReservaSnapshot(reservaAprobada))
        );
        notificarReserva(reservaAprobada, NOTIFICAR_RESULTADO_SOLICITUD, "Solicitud aprobada",
                "La solicitud fue aprobada",
                "SUCCESS");
        return ReservaMapper.toDto(reservaAprobada);
    }

    @Override
    @Transactional
    public ReservaDto completarReservaEscuela(String uuid) {
        Reserva reserva = reservaRepository.findByUuidForRevision(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
        if (!reserva.esRecurrenteGratuitaDeEscuela()) {
            throw new IllegalArgumentException("El cierre corresponde a una reserva recurrente gratuita de escuela municipal");
        }
        String snapshotAnterior = buildReservaSnapshot(reserva);
        String anterior = reserva.getEstadoReserva();
        if ("COMPLETADA".equalsIgnoreCase(anterior)) return ReservaMapper.toDto(reserva);
        if (!"APROBADA".equalsIgnoreCase(reserva.getEstadoValidacion())
                || !("PENDIENTE".equalsIgnoreCase(anterior) || "EN_CURSO".equalsIgnoreCase(anterior)
                || "PAGADA".equalsIgnoreCase(anterior))) {
            throw new IllegalStateException("Solo se puede completar una reserva de escuela aprobada y no finalizada");
        }
        reserva.setEstadoReserva("COMPLETADA");
        reserva.setFechaActualizacion(LocalDateTime.now(java.time.ZoneId.of("America/La_Paz")));
        Reserva guardada = reservaRepository.save(reserva);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String usuario = authentication != null && authentication.getPrincipal() instanceof DeportesPrincipal
                ? ((DeportesPrincipal) authentication.getPrincipal()).getSubject() : null;
        registrarAuditoria(guardada, "COMPLETE_SCHOOL", anterior, "COMPLETADA", usuario,
                "Cierre manual de reserva base: el usuario confirmó el registro de las mensualidades pendientes",
                ReservaAuditoriaSnapshot.change(snapshotAnterior, buildReservaSnapshot(guardada)));
        return ReservaMapper.toDto(guardada);
    }

    /** Public list columns only. Never accept arbitrary entity paths from the client. */
    public static org.springframework.data.domain.Sort ordenListado(String columna, String direccion, String tipo) {
        boolean child = "puntual".equals(tipo) || "recurrente".equals(tipo);
        String prefix = child ? "reserva." : "";
        String key = columna == null ? "" : columna;
        if (key.startsWith("reservaDto.")) key = key.substring("reservaDto.".length());
        Map<String, String> common = Map.ofEntries(
                Map.entry("numeroReserva", "numeroReserva"), Map.entry("contribuyenteDto.nombreCompleto", "contribuyente.nombreCompletoOrden"),
                Map.entry("contribuyente", "contribuyente.nombreCompletoOrden"),
                Map.entry("campoDeportivoDto.complejoDto.nombre", "campoDeportivo.complejo.nombre"), Map.entry("complejo", "campoDeportivo.complejo.nombre"),
                Map.entry("campoDeportivoDto.nombre", "campoDeportivo.nombre"), Map.entry("campoDeportivo", "campoDeportivo.nombre"),
                Map.entry("tarifaDto.clasificadorRuatDto.nombre", "tarifa.clasificadorRuat.nombre"),
                Map.entry("tarifaDto.tipoCobro", "tarifa.tipoCobro"), Map.entry("tipoCobro", "tarifa.tipoCobro"),
                Map.entry("organizacionDto.nombre", "organizacion.nombre"), Map.entry("organizacion", "organizacion.nombre"),
                Map.entry("organizacionDto.tipoOrganizacion", "organizacion.tipoOrganizacion"),
                Map.entry("organizacionDto.disciplina", "organizacion.disciplina"), Map.entry("organizacionDto.entrenador", "organizacion.entrenador"),
                Map.entry("montoTotal", "montoTotal"), Map.entry("numeroTasa", "numeroTasa"), Map.entry("fechaLimitePago", "fechaLimitePago"),
                Map.entry("cancelacionAutomatica", "cancelacionAutomatica"), Map.entry("esReservaGratuita", "esReservaGratuita"),
                Map.entry("motivoGratuidad", "motivoGratuidad"), Map.entry("estadoValidacion", "estadoValidacion"),
                Map.entry("estadoReserva", "estadoReserva"), Map.entry("pagosDtoList[0].estadoPago", "estadoPagoOrden"),
                Map.entry("fechaCreacion", "fechaCreacion"),
                Map.entry("fechaActualizacion", "fechaActualizacion"));
        Set<String> puntual = Set.of("superficie", "categoria", "fechaUso", "horaInicio", "horaFin", "duracionHoras",
                "cantidadPersonas", "precioBaseAplicado", "observaciones", "fechaUsoReal", "periodo");
        Set<String> recurrente = Set.of("superficie", "categoria", "fechaInicio", "fechaFin", "diasSemana", "cantidadSesiones",
                "duracionSesionHoras", "cantidadPersonas", "precioBaseAplicado", "observaciones", "activo");
        String property = common.containsKey(key) ? prefix + common.get(key)
                : "puntual".equals(tipo) && puntual.contains(key) || "recurrente".equals(tipo) && recurrente.contains(key) ? key : null;
        if (property == null) property = "puntual".equals(tipo) ? "fechaUso" : "recurrente".equals(tipo) ? "reserva.fechaActualizacion" : "fechaCreacion";
        org.springframework.data.domain.Sort.Direction direction = "desc".equalsIgnoreCase(direccion) || child && !"asc".equalsIgnoreCase(direccion)
                ? org.springframework.data.domain.Sort.Direction.DESC : org.springframework.data.domain.Sort.Direction.ASC;
        // Stable secondary order avoids repeated or skipped rows on equal values across pages.
        return org.springframework.data.domain.Sort.by(direction, property).and(org.springframework.data.domain.Sort.by(
                "puntual".equals(tipo) ? "idReservaPuntual" : "recurrente".equals(tipo) ? "idReservaRecurrente" : "idReserva"));
    }

    @Override
    @Transactional
    public ReservaDto actualizarEstadoUso(String uuid, String estado, String observacion) {
        if (!"NO_SHOW".equals(estado) && !"COMPLETADA".equals(estado)) {
            throw new IllegalArgumentException("Acción de uso no válida");
        }
        Reserva reserva = reservaRepository.findByUuidForRevision(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
        if (!("puntual".equalsIgnoreCase(reserva.getTipoReserva()) || "recurrente".equalsIgnoreCase(reserva.getTipoReserva()))
                || reserva.esRecurrenteGratuitaDeEscuela()) {
            throw new IllegalArgumentException("Esta reserva no admite esta acción de uso. Las bases gratuitas de escuela tienen su propio cierre.");
        }
        String snapshotAnterior = buildReservaSnapshot(reserva);
        String anterior = reserva.getEstadoReserva();
        if (estado.equals(anterior)) return ReservaMapper.toDto(reserva);
        if (!"APROBADA".equalsIgnoreCase(reserva.getEstadoValidacion())
                || !("PAGADA".equals(anterior) || "EN_CURSO".equals(anterior))) {
            throw new IllegalStateException("La reserva debe estar aprobada y PAGADA o EN_CURSO");
        }
        reserva.setEstadoReserva(estado);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String usuario = authentication != null && authentication.getPrincipal() instanceof DeportesPrincipal
                ? ((DeportesPrincipal) authentication.getPrincipal()).getSubject() : null;
        Reserva guardada = reservaRepository.save(reserva);
        registrarAuditoria(guardada, "NO_SHOW".equals(estado) ? "NO_SHOW" : "COMPLETE_USE", anterior, estado,
                usuario, observacion,
                ReservaAuditoriaSnapshot.change(snapshotAnterior, buildReservaSnapshot(guardada)));
        return ReservaMapper.toDto(guardada);
    }

    @Override
    @Transactional
    public ReservaDto rechazarReserva(String uuid, String motivoRechazo, String aprobadoPor) {
        validarMotivo(motivoRechazo, "El motivo de rechazo es requerido");
        Reserva reserva = reservaRepository.findByUuidForRevision(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
        if (!"SOLICITADA".equals(reserva.getEstadoReserva())
                || !"PENDIENTE".equals(reserva.getEstadoValidacion())
                || "periodo".equalsIgnoreCase(reserva.getTipoReserva())
                || (reserva.getNumeroTasa() != null && !reserva.getNumeroTasa().isBlank())) {
            throw new IllegalStateException("Solo se puede rechazar una solicitud pendiente de validación y sin tasa.");
        }
        String snapshotAnterior = buildReservaSnapshot(reserva);
        String estadoAnterior = reserva.getEstadoReserva();
        reserva.setEstadoValidacion("RECHAZADA");
        reserva.setMotivoRechazo(motivoRechazo);
        String usuarioActual = usuarioActualUuid();
        String actor = usuarioActual != null ? usuarioActual : aprobadoPor;
        reserva.setAprobadoPor(actor);
        reserva.setFechaRechazo(LocalDateTime.now());
        reserva.setFechaActualizacion(LocalDateTime.now());

        Reserva reservaRechazada = reservaRepository.save(reserva);
        registrarAuditoria(
                reservaRechazada,
                "REJECT",
                estadoAnterior,
                reservaRechazada.getEstadoReserva(),
                actor,
                "Reserva rechazada: " + motivoRechazo,
                ReservaAuditoriaSnapshot.change(
                        snapshotAnterior,
                        buildReservaSnapshot(reservaRechazada))
        );
        notificarReserva(reservaRechazada, NOTIFICAR_RESULTADO_SOLICITUD, "Solicitud rechazada",
                "La solicitud fue rechazada. Motivo: " + safeValue(motivoRechazo),
                "WARNING");
        return ReservaMapper.toDto(reservaRechazada);
    }

    @Override
    @Transactional
    public ReservaDto cancelarReserva(String uuid, String motivo, String anuladoPor) {
        var resultado = cancelarReserva(uuid, motivo, null, anuladoPor);
        if (!"CANCELADA".equals(resultado.getReservaDto().getEstadoReserva())) {
            throw new IllegalStateException(resultado.getMotivo());
        }
        return resultado.getReservaDto();
    }

    @Override
    @Transactional
    public com.gamq.deportes.dto.ReservaRevisionPage.Resultado cancelarReserva(
            String uuid, String motivo, String observacion, String anuladoPor) {
        validarMotivo(motivo, "El motivo de cancelación es requerido");
        Reserva reserva = reservaRepository.findByUuidForRevision(uuid)
                .orElseThrow(() -> new NotFoundException(RESERVA, uuid));
        String estadoAnterior = reserva.getEstadoReserva();

        var resultado = new com.gamq.deportes.dto.ReservaRevisionPage.Resultado()
                .setReservaDto(ReservaMapper.toDto(reserva)).setEstadoAnterior(estadoAnterior);
        if ("CANCELADA".equalsIgnoreCase(estadoAnterior)) {
            // Idempotent repair for a services liquidation that was cancelled
            // before its book-entry release was applied.
            if ("services".equalsIgnoreCase(reserva.getTipoReserva())) {
                reservaServicesService.restoreBookEntriesAfterCancellation(reserva.getUuid());
            }
            return resultado;
        }
        if (Set.of("SOLICITADA", "COMPLETADA", "EXPIRADA", "NO_SHOW").contains(estadoAnterior)) {
            throw new IllegalStateException("Este estado no admite anulación manual. Las solicitudes requieren rechazo administrativo.");
        }
        boolean tieneTasa = reserva.getNumeroTasa() != null && !reserva.getNumeroTasa().isBlank();
        if (!tieneTasa && !Boolean.TRUE.equals(reserva.getEsReservaGratuita())) {
            throw new IllegalStateException("La reserva no tiene tasa para anular en RUAT. No se modificó su estado.");
        }
        if (tieneTasa && !"PENDIENTE".equalsIgnoreCase(estadoAnterior)) {
            return resultado.setResultado("SIN_CAMBIOS")
                    .setDetalleLocal("Solo se puede registrar la cancelación de una tasa pendiente de pago.");
        }
        if (tieneTasa && !ruatRevisionService.anularParaCancelacionManual(reserva, resultado, motivo, observacion)) {
            return resultado;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        anuladoPor = authentication != null && authentication.getPrincipal() instanceof DeportesPrincipal
                ? ((DeportesPrincipal) authentication.getPrincipal()).getSubject() : null;

        reserva.setEstadoReserva("CANCELADA");
        reserva.setMotivoRechazo(motivo);
        reserva.setAnuladoPor(anuladoPor);
        reserva.setFechaActualizacion(LocalDateTime.now());

        Reserva reservaCancelada = reservaRepository.save(reserva);
        if ("services".equalsIgnoreCase(reservaCancelada.getTipoReserva())) {
            reservaServicesService.restoreBookEntriesAfterCancellation(reservaCancelada.getUuid());
        }
        registrarAuditoria(
                reservaCancelada,
                "CANCEL",
                estadoAnterior,
                reservaCancelada.getEstadoReserva(),
                anuladoPor,
                "Reserva cancelada: " + motivo,
                ruatRevisionService.datosAuditoria(reservaCancelada, resultado, "ANULACION_MANUAL")
        );
        reservaNotificacionService.notificarCancelada(reservaCancelada);
        return resultado.setReservaDto(ReservaMapper.toDto(reservaCancelada)).setResultado("ACTUALIZADA");
    }

    @Override
    @Transactional
    public String eliminarReserva(String uuid) {
        try {
            Reserva reserva = reservaRepository.findByUuid(uuid)
                    .orElseThrow(() -> new NotFoundException(RESERVA, uuid));

            registrarAuditoria(
                    reserva,
                    "DELETE",
                    reserva.getEstadoReserva(),
                    reserva.getEstadoReserva(),
                    null,
                    "Reserva desactivada",
                    buildReservaSnapshot(reserva)
            );
            reservaRepository.delete(reserva);

            return "Desactivación exitosa del RESERVA";
        } catch (DataAccessException e) {
            throw new RuntimeException("Error al intentar desactivar el RESERVA. Por favor, inténtelo de nuevo más tarde.", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existeReservaConflictiva(String uuidCampo, LocalDateTime fechaIni, LocalDateTime fechaFin, String excludeReservaUuid) {
        List<Reserva> reservasConflictivas = reservaRepository.findReservasConflictivas(uuidCampo, fechaIni, fechaFin, excludeReservaUuid);
        return !reservasConflictivas.isEmpty();
    }

    @Transactional(readOnly = true)
    public Long contarPorEstadoReserva(String estadoReserva) {
        return reservaRepository.countByEstadoReserva(estadoReserva);
    }

    @Transactional(readOnly = true)
    public Long contarPorCampoDeportivoYEstado(String uuidCampo, String estadoReserva) {
        return reservaRepository.countByCampoDeportivoAndEstadoReserva(uuidCampo, estadoReserva);
    }

    private CampoDeportivo getCampoDeportivo(String uuid) {
        return campoDeportivoRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(CANCHAS, uuid));
    }

    private ComplejoDeportivo getComplejoDeportivo(String uuid) {
        return complejoDeportivoRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(COMPLEJO, uuid));
    }

    private Contribuyente getContribuyente(String uuid) {
        return contribuyenteRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(CONTRIBUYENTE, uuid));
    }

    private Organizacion getOrganizacion(String uuid) {
        return organizacionRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(ORGANIZACION, uuid));
    }

    private Tarifa getTarifa(String uuid) {
        return tarifaRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(TARIFA, uuid));
    }

    private TarifaConcepto getTarifaConcepto(String uuid) {
        return tarifaConceptoRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(TARIFA_CONCEPTO, uuid));
    }

    private EstudianteEscuela getEstudianteEscuela(String uuid) {
        return estudianteEscuelaRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFoundException(ESTUDIANTE_ESCUELA, uuid));
    }

    private void validarCabeceraPeriodo(ReservaDto dto) {
        if (dto.getOrganizacionDto() == null || dto.getOrganizacionDto().getUuid() == null) {
            throw new IllegalArgumentException("La escuela es requerida para una reserva tipo periodo");
        }
        if (dto.getMontoTotal() == null || dto.getMontoTotal().signum() <= 0) {
            throw new IllegalArgumentException("El monto total de la mensualidad debe ser mayor a cero");
        }
        if (dto.getReservasPeriodoDtoList() == null || dto.getReservasPeriodoDtoList().isEmpty()) {
            throw new IllegalArgumentException("La reserva tipo periodo requiere al menos un detalle");
        }
    }

    private void validarCabeceraBorderoux(ReservaDto dto) {
        if (dto.getOrganizacionDto() == null || dto.getOrganizacionDto().getUuid() == null) {
            throw new IllegalArgumentException("La organización es requerida para este registro");
        }
        if (dto.getReservasBorderouxDtoList() == null || dto.getReservasBorderouxDtoList().isEmpty()) {
            throw new IllegalArgumentException("El registro requiere al menos una actividad");
        }
        if (dto.getMontoTotal() == null || dto.getMontoTotal().signum() <= 0) {
            throw new IllegalArgumentException("El monto total debe ser mayor a cero");
        }
    }

    /** A taxpayer may only use a configured rate applicable to its organization type. */
    private void validarPorcentajesBorderouxContribuyente(ReservaDto dto, Organizacion organizacion) {
        if (!configuracionResolver.esContribuyente()) {
            return;
        }
        if (organizacion == null) {
            throw new IllegalArgumentException("La organización es requerida para validar el porcentaje Borderoux");
        }
        String tipoOrganizacion = organizacion.getTipoOrganizacion();
        for (ReservaBorderouxDto borderoux : dto.getReservasBorderouxDtoList()) {
            BigDecimal porcentaje = borderoux == null ? null : borderoux.getPorcentajeAplicado();
            if (porcentaje == null || !porcentajeBorderouxConfigurado(porcentaje, tipoOrganizacion)) {
                throw new IllegalArgumentException(
                        "El contribuyente debe seleccionar un porcentaje Borderoux habilitado para su organización");
            }
        }
    }

    private boolean porcentajeBorderouxConfigurado(BigDecimal porcentaje, String tipoOrganizacion) {
        return configuracionResolver.candidatos("BORDEROUX_PORCENTAJES").stream()
                .map(ConfiguracionSistema::getValorJson)
                .filter(Objects::nonNull)
                .anyMatch(json -> coincidePorcentajeBorderoux(json, porcentaje, tipoOrganizacion));
    }

    private boolean coincidePorcentajeBorderoux(String json, BigDecimal porcentaje, String tipoOrganizacion) {
        try {
            com.fasterxml.jackson.databind.JsonNode valores = objectMapper.readTree(json);
            if (!valores.isArray()) {
                return false;
            }
            for (com.fasterxml.jackson.databind.JsonNode valor : valores) {
                String tipo = valor.path("tipoOrganizacion").asText("").trim();
                if (!tipo.isEmpty() && !tipo.equalsIgnoreCase(tipoOrganizacion)) {
                    continue;
                }
                if (valor.hasNonNull("porcentaje")
                        && porcentaje.setScale(2, RoundingMode.HALF_UP)
                        .compareTo(valor.path("porcentaje").decimalValue().setScale(2, RoundingMode.HALF_UP)) == 0) {
                    return true;
                }
            }
        } catch (Exception ignored) {
            logger.warn("Configuración BORDEROUX_PORCENTAJES inválida; se rechazará el porcentaje del contribuyente");
        }
        return false;
    }

    private void agregarReservasBorderoux(Reserva reserva, List<ReservaBorderouxDto> registrosDto) {
        boolean esPuntualResagada = "puntual_resagada".equalsIgnoreCase(reserva.getTipoReserva());
        BigDecimal totalLiquidacion = BigDecimal.ZERO;
        int indiceRegistro = 0;

        for (ReservaBorderouxDto borderouxDto : registrosDto) {
            indiceRegistro++;
            if (borderouxDto == null) {
                throw new IllegalArgumentException("El registro Borderoux " + indiceRegistro + " es inválido");
            }
            if (borderouxDto.getFechaActividad() == null) {
                throw new IllegalArgumentException(
                        "El registro Borderoux " + indiceRegistro + " requiere fecha");
            }
            boolean tieneComplejo = borderouxDto.getComplejoDto() != null
                    && borderouxDto.getComplejoDto().getUuid() != null;
            boolean tieneCampoLegacy = borderouxDto.getCampoDeportivoDto() != null
                    && borderouxDto.getCampoDeportivoDto().getUuid() != null;
            if (!tieneComplejo && !tieneCampoLegacy) {
                throw new IllegalArgumentException(
                        "El registro Borderoux " + indiceRegistro + " requiere un complejo deportivo");
            }
            if (borderouxDto.getPorcentajeAplicado() == null
                    || borderouxDto.getPorcentajeAplicado().signum() <= 0
                    || borderouxDto.getPorcentajeAplicado().compareTo(BigDecimal.valueOf(100)) > 0
                    || (esPuntualResagada
                    && borderouxDto.getPorcentajeAplicado().compareTo(BigDecimal.valueOf(100)) != 0)) {
                throw new IllegalArgumentException(
                        "El registro Borderoux " + indiceRegistro
                                + " requiere un porcentaje mayor a 0 y menor o igual a 100");
            }
            if (borderouxDto.getTalonariosDtoList() == null || borderouxDto.getTalonariosDtoList().isEmpty()) {
                throw new IllegalArgumentException(
                        "El registro Borderoux " + indiceRegistro + " requiere al menos un talonario");
            }

            BigDecimal porcentaje = borderouxDto.getPorcentajeAplicado().setScale(2, RoundingMode.HALF_UP);

            ReservaBorderoux borderoux = ReservaBorderouxMapper.toEntity(borderouxDto);
            borderoux.setUuid(null);
            borderoux.setReserva(reserva);
            if (tieneComplejo) {
                borderoux.setComplejoDeportivo(getComplejoDeportivo(borderouxDto.getComplejoDto().getUuid()));
            }
            if (tieneCampoLegacy) {
                CampoDeportivo campo = getCampoDeportivo(borderouxDto.getCampoDeportivoDto().getUuid());
                if (tieneComplejo && (campo.getComplejo() == null
                        || !Objects.equals(campo.getComplejo().getUuid(), borderouxDto.getComplejoDto().getUuid()))) {
                    throw new IllegalArgumentException(
                            "El campo deportivo del registro Borderoux no pertenece al complejo seleccionado");
                }
                borderoux.setCampoDeportivo(campo);
                if (!tieneComplejo) {
                    borderoux.setComplejoDeportivo(campo.getComplejo());
                }
            }
            borderoux.setPorcentajeAplicado(porcentaje);
            borderoux.setCategoriaDeportiva(resolverCategoriaDeportiva(borderouxDto));

            BigDecimal subtotalRegistro = BigDecimal.ZERO;
            int indiceTalonario = 0;
            for (ReservaBorderouxTalonarioDto talonarioDto : borderouxDto.getTalonariosDtoList()) {
                indiceTalonario++;
                if (talonarioDto == null) {
                    throw new IllegalArgumentException(
                            "El talonario " + indiceTalonario + " del registro Borderoux " + indiceRegistro + " es inválido");
                }
                if (talonarioDto.getPrecioBoleta() == null
                        || (esPuntualResagada
                        ? talonarioDto.getPrecioBoleta().signum() <= 0
                        : talonarioDto.getPrecioBoleta().signum() < 0)) {
                    throw new IllegalArgumentException(
                            esPuntualResagada
                                    ? "El precio unitario del detalle " + indiceTalonario
                                    + " del registro puntual rezagado " + indiceRegistro + " debe ser mayor a cero"
                                    : "El precio de boleta del talonario " + indiceTalonario
                                    + " del registro Borderoux " + indiceRegistro + " es requerido y no puede ser negativo");
                }
                Integer numeroInicial = talonarioDto.getNumeroInicial();
                Integer numeroFinal = talonarioDto.getNumeroFinal();
                boolean tieneNumeroInicial = numeroInicial != null;
                boolean tieneNumeroFinal = numeroFinal != null;
                if (tieneNumeroInicial != tieneNumeroFinal) {
                    throw new IllegalArgumentException(
                            "El rango del talonario " + indiceTalonario
                                    + " del registro Borderoux " + indiceRegistro
                                    + " debe incluir ambos números o dejar ambos vacíos");
                }
                if ((tieneNumeroInicial && numeroInicial < 0) || (tieneNumeroFinal && numeroFinal < 0)) {
                    throw new IllegalArgumentException(
                            "Los números del rango del talonario " + indiceTalonario
                                    + " deben ser iguales o mayores a cero");
                }
                if (tieneNumeroInicial && numeroFinal < numeroInicial) {
                    throw new IllegalArgumentException(
                            "El número final del talonario " + indiceTalonario
                                    + " no puede ser menor al número inicial");
                }

                if (talonarioDto.getCantidad() == null || talonarioDto.getCantidad() < 0
                        || talonarioDto.getCantidadVendida() == null || talonarioDto.getCantidadVendida() < 0
                        || talonarioDto.getCantidadAnuladas() == null || talonarioDto.getCantidadAnuladas() < 0
                        || (esPuntualResagada && (talonarioDto.getCantidadVendida() < 1
                                || talonarioDto.getCantidadAnuladas() != 0))
                        || (tieneNumeroInicial && (long) talonarioDto.getCantidad()
                                != (long) numeroFinal - numeroInicial + 1)
                        || (long) talonarioDto.getCantidadVendida() + talonarioDto.getCantidadAnuladas()
                                != talonarioDto.getCantidad()) {
                    throw new IllegalArgumentException(
                            "Las cantidades del talonario no coinciden con el rango indicado o con las boletas vendidas");
                }
                int cantidad = talonarioDto.getCantidad();
                int cantidadAnuladas = talonarioDto.getCantidadAnuladas();
                int cantidadVendida = talonarioDto.getCantidadVendida();
                BigDecimal precio = talonarioDto.getPrecioBoleta().setScale(2, RoundingMode.HALF_UP);
                BigDecimal totalBoletas = precio.multiply(BigDecimal.valueOf(cantidadVendida))
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal montoBorderoux = talonarioDto.getMontoBorderoux() == null
                        ? null : talonarioDto.getMontoBorderoux().setScale(2, RoundingMode.HALF_UP);
                BigDecimal montoEsperado = esPuntualResagada
                        ? totalBoletas
                        : totalBoletas.multiply(porcentaje)
                                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                if (talonarioDto.getTotalBoletas() == null || montoBorderoux == null
                        || totalBoletas.compareTo(talonarioDto.getTotalBoletas().setScale(2, RoundingMode.HALF_UP)) != 0
                        || montoEsperado.compareTo(montoBorderoux) != 0) {
                    throw new IllegalArgumentException(esPuntualResagada
                            ? "El importe de la actividad debe coincidir con la cantidad y el precio unitario"
                            : "Los importes del talonario no coinciden con las cantidades y porcentaje configurados");
                }

                ReservaBorderouxTalonario talonario = ReservaBorderouxTalonarioMapper.toEntity(talonarioDto);
                talonario.setUuid(null);
                talonario.setNumeroInicial(numeroInicial);
                talonario.setNumeroFinal(numeroFinal);
                talonario.setSerieTalonario(talonarioDto.getSerieTalonario() == null
                        ? null : talonarioDto.getSerieTalonario().trim());
                talonario.setCantidad(cantidad);
                talonario.setCantidadAnuladas(cantidadAnuladas);
                talonario.setCantidadVendida(cantidadVendida);
                talonario.setReservaBorderoux(borderoux);
                borderoux.getTalonariosList().add(talonario);

                subtotalRegistro = subtotalRegistro.add(montoBorderoux);
            }

            BigDecimal subtotalEnviado = borderouxDto.getSubtotal();
            if (subtotalEnviado == null || subtotalRegistro.setScale(2, RoundingMode.HALF_UP)
                    .compareTo(subtotalEnviado.setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new IllegalArgumentException("El subtotal Borderoux no coincide con los importes de los talonarios");
            }
            reserva.getReservasBorderouxList().add(borderoux);
            totalLiquidacion = totalLiquidacion.add(borderoux.getSubtotal());
        }

        if (reserva.getMontoTotal() == null || totalLiquidacion.setScale(2, RoundingMode.HALF_UP)
                .compareTo(reserva.getMontoTotal().setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new IllegalArgumentException("El total Borderoux no coincide con la suma de sus subtotales");
        }
    }

    private CategoriaDeportiva resolverCategoriaDeportiva(ReservaBorderouxDto borderouxDto) {
        if (borderouxDto.getCategoriaDeportivaDto() == null
                || borderouxDto.getCategoriaDeportivaDto().getUuid() == null) {
            return null;
        }
        return categoriaRepository.findByUuid(borderouxDto.getCategoriaDeportivaDto().getUuid())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría deportiva seleccionada no existe"));
    }

    private void agregarDetallesPeriodo(Reserva reserva, List<com.gamq.deportes.dto.ReservaPeriodoDto> detallesDto) {
        Set<String> detallesRecibidos = new java.util.HashSet<>();
        String baseSeleccionadaUuid = null;
        for (com.gamq.deportes.dto.ReservaPeriodoDto detalleDto : detallesDto) {
            if (detalleDto.getMes() == null || detalleDto.getMes() < 1 || detalleDto.getMes() > 12
                    || detalleDto.getAnio() == null) {
                throw new IllegalArgumentException("Cada detalle debe tener un mes (1-12) y año válidos");
            }
            if (detalleDto.getEstudianteEscuelaDto() == null
                    || detalleDto.getEstudianteEscuelaDto().getUuid() == null) {
                throw new IllegalArgumentException("Cada detalle de periodo debe identificar un estudiante");
            }
            ReservaPeriodo periodo = ReservaPeriodoMapper.toEntity(detalleDto);
            periodo.setUuid(null);
            periodo.setReserva(reserva);
            if (detalleDto.getReservaRecurrenteBaseDto() == null
                    || detalleDto.getReservaRecurrenteBaseDto().getUuid() == null) {
                throw new IllegalArgumentException("Cada mensualidad debe identificar su reserva recurrente base");
            }
            Reserva base = reservaRepository.findByUuid(detalleDto.getReservaRecurrenteBaseDto().getUuid())
                    .orElseThrow(() -> new IllegalArgumentException("La reserva recurrente base no existe"));
            if (baseSeleccionadaUuid == null) {
                baseSeleccionadaUuid = base.getUuid();
            } else if (!baseSeleccionadaUuid.equals(base.getUuid())) {
                throw new IllegalArgumentException("Todos los estudiantes de una mensualidad deben pertenecer a la misma reserva recurrente base");
            }
            if (!"recurrente".equalsIgnoreCase(base.getTipoReserva()) || base.getReservaRecurrente() == null) {
                throw new IllegalArgumentException("La reserva base indicada no es una reserva recurrente activa");
            }
            if (!"APROBADA".equalsIgnoreCase(base.getEstadoValidacion())
                    || !("PENDIENTE".equalsIgnoreCase(base.getEstadoReserva())
                    || "PAGADA".equalsIgnoreCase(base.getEstadoReserva())
                    || "EN_CURSO".equalsIgnoreCase(base.getEstadoReserva()))
                    || !Boolean.TRUE.equals(base.getReservaRecurrente().getActivo())
                    || base.getReservaRecurrente().getFechaInicio() == null
                    || base.getReservaRecurrente().getFechaFin() == null) {
                throw new IllegalArgumentException("La reserva recurrente base ya no está disponible para registrar mensualidades");
            }
            if (base.getOrganizacion() == null || reserva.getOrganizacion() == null
                    || !base.getOrganizacion().getUuid().equals(reserva.getOrganizacion().getUuid())) {
                throw new IllegalArgumentException("La reserva recurrente base no pertenece a la escuela seleccionada");
            }
            ClasificadorRuat clasificadorMensualidad = clasificadorRuatRepository.findByUuid(reserva.getClasificadorRuatId())
                    .orElseThrow(() -> new IllegalArgumentException("No existe el clasificador RUAT de la mensualidad"));
            if (Boolean.FALSE.equals(clasificadorMensualidad.getActivo())
                    || !PoliticaClasificadorReserva.permite("recurrente", clasificadorMensualidad.getNombre())) {
                throw new IllegalArgumentException("El clasificador RUAT no corresponde a mensualidades");
            }
            periodo.setReservaRecurrenteBase(base);
            EstudianteEscuela inscripcion =
                    getEstudianteEscuela(detalleDto.getEstudianteEscuelaDto().getUuid());
            if (!inscripcion.estaActivo()) {
                throw new IllegalArgumentException("La inscripción del estudiante no está activa");
            }
            if (reserva.getOrganizacion() == null
                    || !inscripcion.getOrganizacionDto().getUuid()
                    .equals(reserva.getOrganizacion().getUuid())) {
                throw new IllegalArgumentException(
                        "La inscripción del estudiante no pertenece a la escuela de la mensualidad");
            }
            validarAccesoMensualidadParaContribuyente(inscripcion, reserva);
            // A student can have one monthly charge per school and month. The
            // enrollment identifies that student-school relationship; the
            // recurrent base is not part of duplicate identity.
            String llaveDetalle = inscripcion.getUuid() + "|"
                    + detalleDto.getAnio() + "|" + detalleDto.getMes();
            if (!detallesRecibidos.add(llaveDetalle)
                    || reservaPeriodoRepository.existsByEstudianteEscuelaUuidAndMesAndAño(
                            inscripcion.getUuid(), detalleDto.getMes(), detalleDto.getAnio())) {
                throw new IllegalArgumentException("Ya existe una mensualidad para este estudiante, escuela y mes");
            }
            periodo.setEstudianteEscuela(inscripcion);
            periodo.setMatricula(inscripcion.getMatricula());
            reserva.getReservasPeriodoList().add(periodo);
        }
    }

    /** Monthly charges always use the persisted school rate.  The submitted
     * amount is checked only to ensure that the browser displayed this exact
     * same calculation; the recurrent reservation's own tariff is never used. */
    private void validarTotalMensualidad(Reserva reserva, BigDecimal montoEnviado) {
        Organizacion escuela = reserva.getOrganizacion();
        if (escuela == null || !escuela.requierePagoMensual()) {
            throw new IllegalArgumentException("La escuela no tiene una tarifa mensual de pago configurada");
        }
        BigDecimal esperado = BigDecimal.valueOf(escuela.getTarifaMensual())
                .multiply(BigDecimal.valueOf(reserva.getReservasPeriodoList().size()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal enviado = montoEnviado == null ? BigDecimal.ZERO : montoEnviado.setScale(2, RoundingMode.HALF_UP);
        if (esperado.compareTo(enviado) != 0) {
            throw new IllegalArgumentException("El total enviado no coincide con la tarifa mensual de la escuela y los detalles seleccionados");
        }
    }

    private void actualizarDetallesPeriodo(
            Reserva reserva, List<com.gamq.deportes.dto.ReservaPeriodoDto> detallesDto) {
        Map<String, ReservaPeriodo> detallesExistentes = reserva.getReservasPeriodoList().stream()
                .filter(detalle -> detalle.getUuid() != null)
                .collect(Collectors.toMap(ReservaPeriodo::getUuid, detalle -> detalle, (first, second) -> first));
        List<com.gamq.deportes.dto.ReservaPeriodoDto> detallesNuevos = new ArrayList<>();

        for (com.gamq.deportes.dto.ReservaPeriodoDto detalleDto : detallesDto) {
            ReservaPeriodo detalleExistente = detalleDto.getUuid() == null
                    ? null
                    : detallesExistentes.get(detalleDto.getUuid());
            if (detalleExistente != null) {
                ReservaPeriodoMapper.updateEntityFromDto(detalleDto, detalleExistente);
            } else {
                detallesNuevos.add(detalleDto);
            }
        }

        if (!detallesNuevos.isEmpty()) {
            agregarDetallesPeriodo(reserva, detallesNuevos);
        }
    }

    /**
     * Operational rules (anticipation and duration) taken from the
     * configuration snapshot. Permission flags are not re-checked here: the
     * signed menu already decided which creation action this taxpayer may use.
     */
    private void validarReglasOperativasDeReserva(ReservaDto dto, CampoDeportivo campoDeportivo) {
        if (!isContributorRequest()) {
            return;
        }

        boolean recurrente = "recurrente".equalsIgnoreCase(dto.getTipoReserva());
        boolean evento = dto.getTarifaDto() != null
                && "por_evento".equalsIgnoreCase(dto.getTarifaDto().getTipoCobro());

        if (recurrente && dto.getReservaRecurrenteDto() != null) {
            validarReservaRecurrente(dto, campoDeportivo);
        } else if (dto.getReservaPuntualDto() != null) {
            validarReservaPuntual(dto, evento);
        }
    }

    private void validarReservaPuntual(ReservaDto dto, boolean evento) {
        LocalDate fecha = dto.getReservaPuntualDto().getFechaUso();
        LocalTime inicio = dto.getReservaPuntualDto().getHoraInicio();
        LocalTime fin = dto.getReservaPuntualDto().getHoraFin();
        if (fecha == null || inicio == null || fin == null) {
            return;
        }

        LocalDateTime comienzo = LocalDateTime.of(fecha, inicio);
        double anticipacion = numericPolicy(
                evento ? DIAS_ANTICIPACION_EVENTOS : HORAS_ANTICIPACION_RESERVAS_PUNTUALES,
                0D);
        LocalDateTime minimo = evento
                ? LocalDateTime.now().plusMinutes(Math.round(anticipacion * 24D * 60D))
                : LocalDateTime.now().plusMinutes(Math.round(anticipacion * 60D));
        if (comienzo.isBefore(minimo)) {
            throw new IllegalArgumentException("La reserva no cumple la anticipación mínima configurada");
        }

        double duracion = Duration.between(inicio, fin).toMinutes() / 60D;
        double minima = numericPolicy(DURACION_MINIMA_RESERVA, 1D);
        double maxima = numericPolicy(
                evento ? DURACION_MAXIMA_EVENTOS : DURACION_MAXIMA_PUNTUALES,
                evento ? 8D : 8D);
        if (duracion < minima || duracion > maxima) {
            throw new IllegalArgumentException(
                    "La duración de la reserva debe estar entre " + minima + " y " + maxima + " horas");
        }
    }

    private void validarReservaRecurrente(ReservaDto dto, CampoDeportivo campoDeportivo) {
        LocalDate inicio = dto.getReservaRecurrenteDto().getFechaInicio();
        LocalDate fin = dto.getReservaRecurrenteDto().getFechaFin();
        if (inicio == null || fin == null) {
            return;
        }
        // La anticipación recurrente se valida en el selector de horarios, que sí
        // conoce la fecha y hora de la primera sesión. Este DTO solo trae fechas;
        // compararlo contra medianoche rechazaría reservas válidas.
        double maximoDias = numericPolicy(DURACION_MAXIMA_RECURRENTES, 90D);
        long dias = ChronoUnit.DAYS.between(inicio, fin) + 1;
        if (dias < 1 || dias > maximoDias) {
            throw new IllegalArgumentException(
                    "La reserva recurrente no puede abarcar más de " + maximoDias + " días");
        }
        Integer duracionSesion = dto.getReservaRecurrenteDto().getDuracionSesionHoras();
        double minima = numericPolicy(DURACION_MINIMA_RESERVA, 1D);
        if (duracionSesion != null && duracionSesion < minima) {
            throw new IllegalArgumentException(
                    "Cada sesión debe durar al menos " + minima + " horas");
        }
        validarSesionesRecurrentes(dto, campoDeportivo, inicio, fin, minima);
    }

    private void validarSesionesRecurrentes(ReservaDto dto, CampoDeportivo campoDeportivo,
            LocalDate inicio, LocalDate fin, double minima) {
        List<ReservaSlot> sesiones = sesionesRecurrentes(dto, inicio, fin);
        if (sesiones.isEmpty()) {
            throw new IllegalArgumentException("La reserva recurrente debe incluir al menos una sesion");
        }
        LocalDateTime primeraSesion = sesiones.stream().map(ReservaSlot::inicio)
                .min(Comparator.naturalOrder()).orElseThrow();
        double anticipacion = numericPolicy(HORAS_ANTICIPACION_RECURRENTES, 0D);
        if (primeraSesion.isBefore(LocalDateTime.now().plusMinutes(Math.round(anticipacion * 60D)))) {
            throw new IllegalArgumentException("La reserva recurrente no cumple la anticipacion minima configurada");
        }
        for (ReservaSlot sesion : sesiones) {
            if (Duration.between(sesion.inicio(), sesion.fin()).toMinutes() / 60D < minima) {
                throw new IllegalArgumentException("Cada sesion debe durar al menos " + minima + " horas");
            }
            if (!estaDentroDelHorarioDelCampo(campoDeportivo, sesion)) {
                throw new IllegalArgumentException("Una sesion recurrente esta fuera del horario de atencion del campo");
            }
        }
    }

    private List<ReservaSlot> sesionesRecurrentes(ReservaDto dto, LocalDate inicio, LocalDate fin) {
        return extraerSesiones(dto.getReservaRecurrenteDto().getTableroDto() == null
                ? null : dto.getReservaRecurrenteDto().getTableroDto().getHorario(), inicio, fin);
    }

    private void validarConflictosFinales(ReservaDto dto, CampoDeportivo campo) {
        if (campo == null || (!"puntual".equalsIgnoreCase(dto.getTipoReserva())
                && !"recurrente".equalsIgnoreCase(dto.getTipoReserva()))) return;
        List<ReservaSlot> candidatas = extraerSesiones(dto);
        if (candidatas.isEmpty()) return;
        for (ReservaPuntual existente : reservaPuntualRepository.findByCampoDeportivoUuid(campo.getUuid())) {
            if (!reservaBloqueaHorario(existente.getReserva()) || existente.getFechaUso() == null
                    || existente.getHoraInicio() == null || existente.getHoraFin() == null) continue;
            ReservaSlot ocupada = new ReservaSlot(LocalDateTime.of(existente.getFechaUso(), existente.getHoraInicio()),
                    LocalDateTime.of(existente.getFechaUso(), existente.getHoraFin()));
            if (hayCruce(candidatas, List.of(ocupada))) {
                throw new IllegalArgumentException("El horario seleccionado ya esta reservado");
            }
        }
        for (ReservaRecurrente existente : reservaRecurrenteRepository.findByCampoDeportivoUuid(campo.getUuid())) {
            if (!Boolean.TRUE.equals(existente.getActivo()) || !reservaBloqueaHorario(existente.getReserva())) continue;
            List<ReservaSlot> ocupadas = extraerSesiones(existente.getTablero() == null ? null
                    : existente.getTablero().getHorario(), existente.getFechaInicio(), existente.getFechaFin());
            if (hayCruce(candidatas, ocupadas)) {
                throw new IllegalArgumentException("El horario seleccionado entra en conflicto con una reserva recurrente");
            }
        }
    }

    private List<ReservaSlot> extraerSesiones(ReservaDto dto) {
        if ("puntual".equalsIgnoreCase(dto.getTipoReserva()) && dto.getReservaPuntualDto() != null) {
            LocalDate fecha = dto.getReservaPuntualDto().getFechaUso();
            LocalTime inicio = dto.getReservaPuntualDto().getHoraInicio();
            LocalTime fin = dto.getReservaPuntualDto().getHoraFin();
            return fecha == null || inicio == null || fin == null ? List.of()
                    : List.of(new ReservaSlot(LocalDateTime.of(fecha, inicio), LocalDateTime.of(fecha, fin)));
        }
        if (dto.getReservaRecurrenteDto() == null) return List.of();
        return sesionesRecurrentes(dto, dto.getReservaRecurrenteDto().getFechaInicio(), dto.getReservaRecurrenteDto().getFechaFin());
    }

    private List<ReservaSlot> extraerSesiones(String[][][] tablero, LocalDate inicio, LocalDate fin) {
        if (tablero == null || inicio == null || fin == null) return List.of();
        List<ReservaSlot> sesiones = new ArrayList<>();
        LocalDate mesBase = inicio.withDayOfMonth(1);
        for (int mes = 0; mes < tablero.length; mes++) {
            if (tablero[mes] == null) continue;
            LocalDate primerDia = mesBase.plusMonths(mes);
            for (int dia = 0; dia < tablero[mes].length && dia < primerDia.lengthOfMonth(); dia++) {
                if (tablero[mes][dia] == null) continue;
                LocalDate fecha = primerDia.withDayOfMonth(dia + 1);
                for (String valor : tablero[mes][dia]) {
                    if (valor == null || valor.isBlank()) continue;
                    if (fecha.isBefore(inicio) || fecha.isAfter(fin)) {
                        throw new IllegalArgumentException("El tablero incluye una sesion fuera del rango de fechas");
                    }
                    String[] horas = valor.split("-", -1);
                    if (horas.length != 2) throw new IllegalArgumentException("Formato de horario recurrente invalido");
                    try {
                        LocalTime horaInicio = LocalTime.parse(horas[0].trim());
                        LocalTime horaFin = LocalTime.parse(horas[1].trim());
                        if (!horaFin.isAfter(horaInicio)) throw new IllegalArgumentException("El fin debe ser posterior al inicio");
                        sesiones.add(new ReservaSlot(LocalDateTime.of(fecha, horaInicio), LocalDateTime.of(fecha, horaFin)));
                    } catch (java.time.format.DateTimeParseException ex) {
                        throw new IllegalArgumentException("Formato de horario recurrente invalido", ex);
                    }
                }
            }
        }
        return sesiones;
    }

    private boolean reservaBloqueaHorario(Reserva reserva) {
        return reserva != null && reserva.getEstadoReserva() != null && Set.of(
                "SOLICITADA", "PENDIENTE", "PAGADA", "EN_CURSO", "COMPLETADA")
                .contains(reserva.getEstadoReserva().toUpperCase(Locale.ROOT));
    }

    private boolean hayCruce(List<ReservaSlot> primeras, List<ReservaSlot> segundas) {
        return primeras.stream().anyMatch(a -> segundas.stream().anyMatch(b ->
                a.inicio().isBefore(b.fin()) && a.fin().isAfter(b.inicio())));
    }

    private boolean estaDentroDelHorarioDelCampo(CampoDeportivo campo, ReservaSlot sesion) {
        if (campo == null) return false;
        LocalDate fecha = sesion.inicio().toLocalDate();
        List<HorarioExcepcion> excepciones = campo.getHorariosExcepcionesList().stream()
                .filter(e -> fecha.equals(e.getFecha())).toList();
        if (!excepciones.isEmpty()) {
            return excepciones.stream()
                    .filter(e -> "horario_especial".equalsIgnoreCase(e.getTipoExcepcion()))
                    .anyMatch(e -> dentroDeRango(sesion, e.getHoraApertura(), e.getHoraCierre()));
        }
        return campo.getHorariosFijosList().stream()
                .filter(HorarioFijo::isAbierto)
                .filter(h -> aplicaHorario(h.getDia(), fecha))
                .anyMatch(h -> dentroDeRango(sesion, h.getHoraApertura(), h.getHoraCierre()));
    }

    private boolean aplicaHorario(String dia, LocalDate fecha) {
        if (dia == null) return false;
        String actual = switch (fecha.getDayOfWeek()) {
            case MONDAY -> "lunes"; case TUESDAY -> "martes"; case WEDNESDAY -> "miercoles";
            case THURSDAY -> "jueves"; case FRIDAY -> "viernes"; case SATURDAY -> "sabado"; case SUNDAY -> "domingo";
        };
        return actual.equalsIgnoreCase(dia)
                || ("lunes_viernes".equalsIgnoreCase(dia) && fecha.getDayOfWeek().getValue() <= 5);
    }

    private boolean dentroDeRango(ReservaSlot sesion, LocalTime apertura, LocalTime cierre) {
        return apertura != null && cierre != null
                && !sesion.inicio().toLocalTime().isBefore(apertura)
                && !sesion.fin().toLocalTime().isAfter(cierre);
    }

    private record ReservaSlot(LocalDateTime inicio, LocalDateTime fin) { }

    private double numericPolicy(String key, double fallback) {
        Double value = configuracionResolver.valorNumerico(key, fallback);
        return value == null ? fallback : value;
    }

    private boolean isContributorRequest() {
        return contribuyenteActualUuid() != null;
    }

    private String usuarioActualUuid() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof DeportesPrincipal)) {
            return null;
        }
        return ((DeportesPrincipal) authentication.getPrincipal()).getSubject();
    }

    private String contribuyenteActualUuid() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof DeportesPrincipal)) {
            return null;
        }
        DeportesPrincipal principal = (DeportesPrincipal) authentication.getPrincipal();
        return "TAXPAYER".equalsIgnoreCase(principal.getUserType()) ? usuarioActualUuid() : null;
    }

    private void validarContribuyentePropio(Contribuyente contribuyente) {
        String actualUuid = contribuyenteActualUuid();
        if (actualUuid != null && (contribuyente == null || !actualUuid.equals(contribuyente.getUuid()))) {
            throw new IllegalArgumentException(
                    "Un contribuyente no puede registrar una reserva a nombre de otra persona");
        }
    }

    /** Mirrors the form rule: a free organization reservation is limited to a
     * municipal school explicitly enabled for free reservations; the elite
     * athlete benefit applies only when the reservation is not for an organization. */
    private void validarGratuidadFinal(ReservaDto dto, Contribuyente contribuyente, Organizacion organizacion) {
        if (!dto.isEsReservaGratuita()) {
            return;
        }
        boolean escuelaMunicipalHabilitada = organizacion != null
                && "ESCUELA_MUNICIPAL".equalsIgnoreCase(organizacion.getTipoOrganizacion())
                && Boolean.TRUE.equals(organizacion.getPermiteReservasGratuitas());
        boolean deportistaEliteSinOrganizacion = organizacion == null
                && contribuyente != null && Boolean.TRUE.equals(contribuyente.getEsDeportistaElite());
        if (!escuelaMunicipalHabilitada && !deportistaEliteSinOrganizacion) {
            throw new IllegalArgumentException("La reserva gratuita no cumple las condiciones del beneficio");
        }
        if (dto.getMontoTotal() == null || dto.getMontoTotal().signum() != 0) {
            throw new IllegalArgumentException("El monto total de una reserva gratuita debe ser cero");
        }
        if (dto.getTarifaDetallesDtoList() != null) {
            dto.getTarifaDetallesDtoList().forEach(detalle -> {
                if (detalle == null || detalle.getSubtotal() == null || detalle.getSubtotal().signum() != 0
                        || detalle.getPrecioUnitario() == null || detalle.getPrecioUnitario().signum() != 0) {
                    throw new IllegalArgumentException("Los importes de una reserva gratuita deben ser cero");
                }
            });
        }
    }

    /** The browser's step-3 quote is the calculation authority. The server only
     * verifies that the submitted header and its emitted itemized lines agree. */
    private void validarConsistenciaTotalTarifa(ReservaDto dto) {
        if (dto.getTarifaDetallesDtoList() == null || dto.getTarifaDetallesDtoList().isEmpty()) {
            return;
        }
        BigDecimal totalLineas = dto.getTarifaDetallesDtoList().stream()
                .map(detalle -> detalle.getSubtotal() == null ? BigDecimal.ZERO : detalle.getSubtotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalReserva = dto.getMontoTotal() == null ? BigDecimal.ZERO : dto.getMontoTotal()
                .setScale(2, RoundingMode.HALF_UP);
        if (totalLineas.compareTo(totalReserva) != 0) {
            throw new IllegalArgumentException("El total de la reserva no coincide con el detalle de la tarifa seleccionado");
        }
    }

    private void validarContribuyentePuedeGenerarMensualidad(Reserva reserva) {
        String contribuyenteUuid = contribuyenteActualUuid();
        if (contribuyenteUuid == null) {
            return;
        }
        boolean esPagador = reserva.getContribuyente() != null
                && contribuyenteUuid.equals(reserva.getContribuyente().getUuid());
        boolean representaEscuela = reserva.getOrganizacion() != null
                && reserva.getOrganizacion().tieneRepresentante(contribuyenteUuid);
        if (!esPagador && !representaEscuela) {
            throw new IllegalArgumentException(
                    "Un contribuyente solo puede generar la mensualidad a su propio nombre o de una escuela que representa");
        }
    }

    private void validarContribuyentePuedeGenerarBorderoux(Reserva reserva) {
        String contribuyenteUuid = contribuyenteActualUuid();
        if (contribuyenteUuid == null) {
            return;
        }
        boolean representaOrganizacion = reserva.getOrganizacion() != null
                && reserva.getOrganizacion().tieneRepresentante(contribuyenteUuid);
        if (!representaOrganizacion) {
            throw new IllegalArgumentException(
                    "Un contribuyente solo puede registrar liquidaciones Borderoux de una organización que representa");
        }
    }

    private void validarAccesoMensualidadParaContribuyente(EstudianteEscuela inscripcion, Reserva reserva) {
        String contribuyenteUuid = contribuyenteActualUuid();
        if (contribuyenteUuid == null) {
            return;
        }
        boolean esTutor = inscripcion.getContribuyenteDto() != null
                && contribuyenteUuid.equals(inscripcion.getContribuyenteDto().getUuid());
        boolean representaEscuela = reserva.getOrganizacion() != null
                && reserva.getOrganizacion().tieneRepresentante(contribuyenteUuid);
        if (!esTutor && !representaEscuela) {
            throw new IllegalArgumentException(
                    "No tiene autorización para registrar mensualidades de esta inscripción");
        }
    }

    private void aplicarPoliticaPago(Reserva reserva) {
        aplicarPoliticaPago(reserva, LocalDateTime.now(java.time.ZoneId.of("America/La_Paz")));
    }

    private void aplicarPoliticaPago(Reserva reserva, LocalDateTime inicioPlazo) {
        String tipo = reserva.getTipoReserva();
        if ("periodo".equalsIgnoreCase(tipo) || "borderoux".equalsIgnoreCase(tipo)
                || "puntual_resagada".equalsIgnoreCase(tipo)) {
            reserva.setCancelacionAutomatica(false);
            reserva.setFechaLimitePago(null);
            return;
        }

        if (reserva.getCancelacionAutomatica() == null) {
            reserva.setCancelacionAutomatica(true);
        }

        if (Boolean.TRUE.equals(reserva.getCancelacionAutomatica())) {
            reserva.setMotivoCancelacionAutomatica(null);
            reserva.setAutorizadoPor(null);
            if (reserva.getFechaLimitePago() == null) {
                reserva.setFechaLimitePago(inicioPlazo.plusHours(obtenerHorasValidacionPago(reserva)));
            }
            return;
        }

        reserva.setFechaLimitePago(null);
        if (reserva.getMotivoCancelacionAutomatica() == null || reserva.getMotivoCancelacionAutomatica().trim().isEmpty()) {
            throw new IllegalArgumentException("El motivo para no anular automaticamente la reserva por falta de pago es requerido");
        }
    }

    private int obtenerHorasValidacionPago(Reserva reserva) {
        String clave = obtenerClaveValidacionPago(reserva);
        return obtenerValorNumericoActivo(clave)
                .or(() -> obtenerValorNumericoActivo(HORAS_VALIDACION_PAGO))
                .orElse(HORAS_VALIDACION_PAGO_DEFAULT);
    }

    private String obtenerClaveValidacionPago(Reserva reserva) {
        if ("recurrente".equalsIgnoreCase(reserva.getTipoReserva())
                || "periodo".equalsIgnoreCase(reserva.getTipoReserva())) {
            return HORAS_VALIDACION_PAGO_RECURRENTES;
        }
        if (reserva.getTarifa() != null && "por_evento".equalsIgnoreCase(reserva.getTarifa().getTipoCobro())) {
            return HORAS_VALIDACION_PAGO_EVENTOS;
        }
        return HORAS_VALIDACION_PAGO;
    }

    private java.util.Optional<Integer> obtenerValorNumericoActivo(String clave) {
        Double value = configuracionResolver.valorNumerico(clave, null);
        return value != null && value > 0
                ? java.util.Optional.of(value.intValue())
                : java.util.Optional.empty();
    }

    private void registrarAuditoria(Reserva reserva, String accion, String estadoAnterior, String estadoNuevo,
                                    String usuarioUuid, String observaciones, String datosCambio) {
        ReservaAuditoria auditoria = new ReservaAuditoria();
        auditoria.setReserva(reserva);
        auditoria.setAccion(accion);
        auditoria.setEstadoAnterior(estadoAnterior);
        auditoria.setEstadoNuevo(estadoNuevo);
        auditoria.setUsuarioUuid(usuarioUuid);
        auditoria.setObservaciones(observaciones);
        auditoria.setDatosCambio(datosCambio == null ? buildReservaSnapshot(reserva) : normalizeJsonText(datosCambio));
        auditoria.setFechaCreacion(LocalDateTime.now());
        auditoria.setFechaAccion(LocalDateTime.now());
        // The local mutation and its audit must commit or roll back together.
        reservaAuditoriaRepository.save(auditoria);
    }

    private String normalizeJsonText(String datosCambio) {
        if (datosCambio == null || datosCambio.trim().isEmpty()) {
            return null;
        }
        return datosCambio;
    }

    private String buildReservaSnapshot(Reserva reserva) {
        return ReservaAuditoriaSnapshot.of(
                "uuid", reserva.getUuid(),
                "numeroReserva", reserva.getNumeroReserva(),
                "numeroTasa", reserva.getNumeroTasa(),
                "tipoReserva", reserva.getTipoReserva(),
                "estadoReserva", reserva.getEstadoReserva(),
                "estadoValidacion", reserva.getEstadoValidacion(),
                "fechaReserva", reserva.getFechaReserva(),
                "fechaLimitePago", reserva.getFechaLimitePago(),
                "cancelacionAutomatica", reserva.getCancelacionAutomatica(),
                "montoTotal", reserva.getMontoTotal(),
                "clasificadorRuatId", reserva.getClasificadorRuatId(),
                "observaciones", reserva.getObservaciones(),
                "creadoPor", reserva.getCreadoPor(),
                "aprobadoPor", reserva.getAprobadoPor(),
                "fechaAprobacion", reserva.getFechaAprobacion(),
                "fechaRechazo", reserva.getFechaRechazo(),
                "motivoRechazo", reserva.getMotivoRechazo(),
                "anuladoPor", reserva.getAnuladoPor(),
                "fechaActualizacion", reserva.getFechaActualizacion());
    }

    private void notificarReserva(Reserva reserva, String tipo, String titulo, String mensaje, String prioridad) {
        if (reserva.getContribuyente() == null || reserva.getContribuyente().getUuid() == null) {
            return;
        }
        NotificacionDto comun = new NotificacionDto()
                .setTipo(tipo)
                .setTitulo(ReservaNotificacionFormatter.titulo(titulo, reserva))
                .setMensaje(ReservaNotificacionFormatter.mensaje(reserva, mensaje))
                .setPrioridad(prioridad)
                .setCanal("APP")
                .setReferenciaTipo("RESERVA")
                .setReferenciaUuid(reserva.getUuid())
                .setAccionUrl(ReservaNotificacionFormatter.ruta(reserva));
        destinatariosService.publicar(tipo, reserva, comun, comun, null);
    }

    private String obtenerRutaReserva(Reserva reserva) {
        if ("recurrente".equalsIgnoreCase(reserva.getTipoReserva())) {
            return "/reservations/recurrent";
        }
        if ("periodo".equalsIgnoreCase(reserva.getTipoReserva())) {
            return "/reservations/schools";
        }
        if ("borderoux".equalsIgnoreCase(reserva.getTipoReserva())) {
            return "/reservations/borderoux";
        }
        return "/reservations/one-time";
    }

    private String detalleNotificacion(Reserva reserva) {
        StringBuilder detalle = new StringBuilder();
        if (reserva.getNumeroTasa() != null && !reserva.getNumeroTasa().isBlank()) {
            detalle.append(" Número de tasa: ").append(safeValue(reserva.getNumeroTasa())).append(".");
        }
        if (reserva.getCampoDeportivo() != null) {
            detalle.append(" Lugar: ").append(safeValue(reserva.getCampoDeportivo().getNombre()));
            if (reserva.getCampoDeportivo().getComplejo() != null) {
                detalle.append(", complejo ")
                        .append(safeValue(reserva.getCampoDeportivo().getComplejo().getNombre()));
            }
            detalle.append(".");
        }
        if (reserva.getReservaPuntual() != null) {
            ReservaPuntual puntual = reserva.getReservaPuntual();
            if (puntual.getFechaUso() != null) {
                detalle.append(" Fecha: ").append(puntual.getFechaUso().format(FORMATO_FECHA)).append(".");
            }
            if (puntual.getHoraInicio() != null) {
                detalle.append(" Horario: ").append(puntual.getHoraInicio().format(FORMATO_HORA));
                if (puntual.getHoraFin() != null) {
                    detalle.append(" a ").append(puntual.getHoraFin().format(FORMATO_HORA));
                }
                detalle.append(".");
            }
        } else if (reserva.getReservaRecurrente() != null) {
            ReservaRecurrente recurrente = reserva.getReservaRecurrente();
            if (recurrente.getFechaInicio() != null) {
                detalle.append(" Periodo: ")
                        .append(recurrente.getFechaInicio().format(FORMATO_FECHA));
                if (recurrente.getFechaFin() != null) {
                    detalle.append(" al ").append(recurrente.getFechaFin().format(FORMATO_FECHA));
                }
                detalle.append(".");
            }
            if (recurrente.getDiasSemana() != null && !recurrente.getDiasSemana().isBlank()) {
                detalle.append(" Días: ").append(safeValue(recurrente.getDiasSemana())).append(".");
            }
        } else if (reserva.getReservasPeriodoList() != null
                && !reserva.getReservasPeriodoList().isEmpty()) {
            String periodos = reserva.getReservasPeriodoList().stream()
                    .filter(periodo -> periodo.getMes() != null && periodo.getAño() != null)
                    .map(periodo -> periodo.getMes() + "/" + periodo.getAño())
                    .distinct()
                    .collect(Collectors.joining(", "));
            if (!periodos.isEmpty()) {
                detalle.append(" Periodo: ").append(periodos).append(".");
            }
        }
        return detalle.toString();
    }

    private void validarMotivo(String motivo, String mensaje) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private String safeValue(Object value) {
        return value == null ? "" : String.valueOf(value).replace("\"", "\\\"");
    }
}
