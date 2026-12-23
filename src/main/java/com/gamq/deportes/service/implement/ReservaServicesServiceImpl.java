package com.gamq.deportes.service.implement;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.gamq.deportes.audit.ReservaAuditoriaSnapshot;
import com.gamq.deportes.dto.ReservaServicesBookDto;
import com.gamq.deportes.dto.ReservaServicesDto;
import com.gamq.deportes.dto.ReservaServicesFilter;
import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.dto.ReservaTarifaDetalleDto;
import com.gamq.deportes.dto.mapper.ReservaMapper;
import com.gamq.deportes.dto.mapper.ReservaTarifaDetalleMapper;
import com.gamq.deportes.dto.mapper.TarifaMapper;
import com.gamq.deportes.model.*;
import com.gamq.deportes.repository.*;
import com.gamq.deportes.service.ReservaServicesService;
import com.gamq.deportes.service.SistemaAuditoriaService;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReservaServicesServiceImpl implements ReservaServicesService {
    private final ReservaServicesRepository repository;
    private final ReservaServicesBookRepository bookRepository;
    private final ReservaRepository reservaRepository;
    private final TarifaRepository tarifaRepository;
    private final ContribuyenteRepository contribuyenteRepository;
    private final CampoDeportivoRepository campoDeportivoRepository;
    private final ReservaAuditoriaRepository reservaAuditoriaRepository;
    private final SistemaAuditoriaService sistemaAuditoriaService;

    public ReservaServicesServiceImpl(ReservaServicesRepository repository,
                                      ReservaServicesBookRepository bookRepository,
                                      ReservaRepository reservaRepository,
                                      TarifaRepository tarifaRepository,
                                      ContribuyenteRepository contribuyenteRepository,
                                      CampoDeportivoRepository campoDeportivoRepository,
                                      ReservaAuditoriaRepository reservaAuditoriaRepository,
                                      SistemaAuditoriaService sistemaAuditoriaService) {
        this.repository = repository;
        this.bookRepository = bookRepository;
        this.reservaRepository = reservaRepository;
        this.tarifaRepository = tarifaRepository;
        this.contribuyenteRepository = contribuyenteRepository;
        this.campoDeportivoRepository = campoDeportivoRepository;
        this.reservaAuditoriaRepository = reservaAuditoriaRepository;
        this.sistemaAuditoriaService = sistemaAuditoriaService;
    }

    @Override @Transactional
    public Page<ReservaServicesDto> findAll(Pageable pageable) {
        Pageable effective = pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("fechaCreacion"), Sort.Order.desc("idReservaServices")))
                : pageable;
        return repository.findAll(effective).map(this::toDto);
    }

    @Override
    @Transactional
    public Page<ReservaServicesDto> findAll(ReservaServicesFilter filter, Pageable pageable) {
        return repository.findAll(buildSpecification(filter), withDefaultSort(pageable)).map(this::toDto);
    }

    @Override
    @Transactional
    public List<ReservaServicesDto> findAll(ReservaServicesFilter filter) {
        return repository.findAll(buildSpecification(filter),
                        Sort.by(Sort.Order.desc("fechaCreacion"), Sort.Order.desc("idReservaServices")))
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    private Pageable withDefaultSort(Pageable pageable) {
        return pageable.getSort().isUnsorted()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("fechaCreacion"), Sort.Order.desc("idReservaServices")))
                : pageable;
    }

    private Specification<ReservaServices> buildSpecification(ReservaServicesFilter filter) {
        ReservaServicesFilter criteria = filter == null ? new ReservaServicesFilter() : filter;
        Specification<ReservaServices> spec = (root, query, cb) -> cb.conjunction();
        String reservationState = criteria.getEstadoReserva();
        if (reservationState == null || reservationState.isBlank()) {
            reservationState = criteria.getEstadoReservaFromTab();
        }
        if (reservationState != null && !reservationState.isBlank()) {
            List<String> states = Arrays.stream(reservationState.split(","))
                    .map(value -> value.trim().toUpperCase(Locale.ROOT))
                    .toList();
            spec = spec.and((root, query, cb) -> cb.upper(root.join("reserva").get("estadoReserva")).in(states));
        }
        if (criteria.getEstadoValidacion() != null && !criteria.getEstadoValidacion().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    cb.upper(root.join("reserva").get("estadoValidacion")),
                    criteria.getEstadoValidacion().trim().toUpperCase(Locale.ROOT)));
        }
        if (criteria.getCampoUuid() != null && !criteria.getCampoUuid().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join("reserva").join("campoDeportivo", JoinType.LEFT).get("uuid"), criteria.getCampoUuid()));
        }
        if (criteria.getComplejoUuid() != null && !criteria.getComplejoUuid().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join("reserva").join("campoDeportivo", JoinType.LEFT)
                            .join("complejo", JoinType.LEFT).get("uuid"), criteria.getComplejoUuid()));
        }
        if (criteria.getContribuyenteUuid() != null && !criteria.getContribuyenteUuid().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join("reserva").join("contribuyente", JoinType.LEFT).get("uuid"), criteria.getContribuyenteUuid()));
        }
        if (criteria.getOrganizacionUuid() != null && !criteria.getOrganizacionUuid().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join("reserva").join("organizacion", JoinType.LEFT).get("uuid"), criteria.getOrganizacionUuid()));
        }
        if (criteria.getClasificadorUuid() != null && !criteria.getClasificadorUuid().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join("reserva").get("clasificadorRuatId"), criteria.getClasificadorUuid()));
        }
        if (criteria.getFromDate() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaFin"), criteria.getFromDate()));
        }
        if (criteria.getToDate() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaInicio"), criteria.getToDate()));
        }
        if (criteria.getTipoEntrada() != null && !criteria.getTipoEntrada().isBlank()) {
            spec = spec.and((root, query, cb) -> {
                query.distinct(true);
                return cb.equal(cb.upper(root.join("bookEntries", JoinType.LEFT).get("tipoEntrada")),
                        criteria.getTipoEntrada().trim().toUpperCase(Locale.ROOT));
            });
        }
        if (criteria.getSearchTerm() != null && !criteria.getSearchTerm().isBlank()) {
            String term = "%" + criteria.getSearchTerm().trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> {
                Join<ReservaServices, Reserva> reserva = root.join("reserva", JoinType.LEFT);
                Join<Reserva, Contribuyente> contributor = reserva.join("contribuyente", JoinType.LEFT);
                Join<Reserva, CampoDeportivo> field = reserva.join("campoDeportivo", JoinType.LEFT);
                Join<CampoDeportivo, ComplejoDeportivo> complex = field.join("complejo", JoinType.LEFT);
                return cb.or(
                        cb.like(cb.lower(reserva.get("numeroReserva")), term),
                        cb.like(cb.lower(reserva.get("numeroTasa")), term),
                        cb.like(cb.lower(reserva.get("observaciones")), term),
                        cb.like(cb.lower(contributor.get("nombre")), term),
                        cb.like(cb.lower(contributor.get("primerApellido")), term),
                        cb.like(cb.lower(contributor.get("segundoApellido")), term),
                        cb.like(cb.lower(contributor.get("numeroDocumento")), term),
                        cb.like(cb.lower(field.get("nombre")), term),
                        cb.like(cb.lower(complex.get("nombre")), term)
                );
            });
        }
        return spec;
    }

    @Override @Transactional
    public ReservaServicesDto findByUuid(String uuid) {
        return toDto(repository.findByUuid(uuid).orElseThrow(() -> new IllegalArgumentException("Liquidación de servicios no encontrada")));
    }

    @Override @Transactional
    public ReservaServicesDto findByReservaUuid(String reservaUuid) {
        return toDto(repository.findByReservaUuid(reservaUuid).orElseThrow(() -> new IllegalArgumentException("Liquidación de servicios no encontrada")));
    }

    @Override
    public ReservaServicesDto create(ReservaServicesDto dto) {
        if (dto == null || dto.getReservaDto() == null || dto.getReservaDto().getUuid() == null) {
            throw new IllegalArgumentException("La reserva matriz es obligatoria");
        }
        Reserva reserva = reservaRepository.findByUuid(dto.getReservaDto().getUuid())
                .orElseThrow(() -> new IllegalArgumentException("Reserva matriz no encontrada"));
        if (!"services".equalsIgnoreCase(reserva.getTipoReserva())) {
            throw new IllegalArgumentException("La reserva matriz debe ser de tipo services");
        }
        if (reserva.getCampoDeportivo() == null || reserva.getContribuyente() == null) {
            throw new IllegalArgumentException("La reserva services requiere campo y contribuyente responsable");
        }
        if (reserva.getNumeroTasa() == null || reserva.getNumeroTasa().isBlank()) {
            throw new IllegalArgumentException("La liquidación services requiere una tasa RUAT registrada");
        }
        ValidacionObservacion.validar(reserva.getObservaciones());
        if (dto.getFechaInicio() == null || dto.getFechaFin() == null || dto.getFechaFin().isBefore(dto.getFechaInicio())) {
            throw new IllegalArgumentException("El rango de fechas de servicios no es válido");
        }
        if (repository.findByReservaUuid(reserva.getUuid()).isPresent()) {
            throw new IllegalArgumentException("La reserva ya tiene una liquidación services");
        }
        validarDetalles(reserva);
        ReservaServices entity = new ReservaServices()
                .setReserva(reserva)
                .setFechaInicio(dto.getFechaInicio())
                .setFechaFin(dto.getFechaFin());
        ReservaServices saved = repository.save(entity);
        for (ReservaServicesBookDto entry : dto.getBookEntries()) {
            saved.getBookEntries().add(toBookEntity(entry, saved, reserva));
        }
        ReservaServices persisted = repository.save(saved);
        registrarAuditoriaReserva(
                reserva,
                "CREATE_SERVICES",
                null,
                buildLiquidacionSnapshot(persisted),
                "Liquidación services creada");
        return toDto(persisted);
    }

    @Override
    public ReservaServicesDto update(String uuid, ReservaServicesDto dto) {
        ReservaServices entity = repository.findByUuid(uuid)
                .orElseThrow(() -> new IllegalArgumentException("Liquidación de servicios no encontrada"));
        String snapshotAnterior = buildLiquidacionSnapshot(entity);
        if (dto == null || dto.getFechaInicio() == null || dto.getFechaFin() == null
                || dto.getFechaFin().isBefore(dto.getFechaInicio())) {
            throw new IllegalArgumentException("El rango de fechas de servicios no es válido");
        }
        if (entity.getReserva().getNumeroTasa() == null || entity.getReserva().getNumeroTasa().isBlank()) {
            throw new IllegalArgumentException("La liquidación services requiere una tasa RUAT registrada");
        }
        ValidacionObservacion.validar(entity.getReserva().getObservaciones());
        validarDetalles(entity.getReserva());
        entity.setFechaInicio(dto.getFechaInicio()).setFechaFin(dto.getFechaFin());
        entity.getBookEntries().clear();
        for (ReservaServicesBookDto entry : dto.getBookEntries()) {
            entity.getBookEntries().add(toBookEntity(entry, entity, entity.getReserva()));
        }
        ReservaServices updated = repository.save(entity);
        registrarAuditoriaReserva(
                entity.getReserva(),
                "UPDATE_SERVICES",
                snapshotAnterior,
                buildLiquidacionSnapshot(updated),
                "Liquidación services actualizada");
        return toDto(updated);
    }

    @Override
    @Transactional
    public void restoreBookEntriesAfterCancellation(String reservaUuid) {
        if (reservaUuid == null || reservaUuid.isBlank()) {
            return;
        }
        ReservaServices liquidation = repository.findByReservaUuid(reservaUuid).orElse(null);
        if (liquidation == null) {
            return;
        }
        ArrayNode restoredEntryUuids = JsonNodeFactory.instance.arrayNode();
        for (ReservaServicesBook entry : liquidation.getBookEntries()) {
            restoredEntryUuids.add(entry.getUuid());
        }
        int restored = bookRepository.restoreAfterReservationCancellation(reservaUuid);
        if (restored > 0) {
            registrarAuditoriaReserva(
                    liquidation.getReserva(),
                    "RESTORE_SERVICES_BOOK",
                    "DECLARADO",
                    "REGISTRADO",
                    ReservaAuditoriaSnapshot.of(
                            "liquidacionUuid", liquidation.getUuid(),
                            "detallesRestaurados", restored,
                            "detalleUuids", restoredEntryUuids),
                    "Detalles del libro liberados por anulación de la reserva");
        }
    }

    private void validarDetalles(Reserva reserva) {
        if (reserva.getTarifaDetallesList() == null || reserva.getTarifaDetallesList().isEmpty()) {
            throw new IllegalArgumentException("La liquidación services requiere al menos un detalle de tarifa");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (ReservaTarifaDetalle detail : reserva.getTarifaDetallesList()) {
            Tarifa tarifa = detail.getTarifa();
            if (tarifa == null || tarifa.getCampoDeportivo() == null || tarifa.getClasificadorRuat() == null) {
                throw new IllegalArgumentException("Cada detalle services debe tener una tarifa válida");
            }
            if (!tarifa.getCampoDeportivo().getUuid().equals(reserva.getCampoDeportivo().getUuid())) {
                throw new IllegalArgumentException("La tarifa no pertenece al campo seleccionado");
            }
            if (reserva.getClasificadorRuatId() != null
                    && !reserva.getClasificadorRuatId().equals(tarifa.getClasificadorRuat().getUuid())) {
                throw new IllegalArgumentException("La tarifa no pertenece al clasificador services");
            }
            if (!("mensualidad".equalsIgnoreCase(tarifa.getTipoCobro()) || "por_sesion".equalsIgnoreCase(tarifa.getTipoCobro()))) {
                throw new IllegalArgumentException("Services solo acepta tarifas mensualidad o por_sesion");
            }
            if (detail.getCantidad() == null || detail.getCantidad().signum() <= 0
                    || detail.getPrecioUnitario() == null || detail.getSubtotal() == null) {
                throw new IllegalArgumentException("La cantidad, precio y subtotal del detalle son obligatorios");
            }
            if (tarifa.getPrecioBase() == null
                    || tarifa.getPrecioBase().setScale(2, RoundingMode.HALF_UP)
                    .compareTo(detail.getPrecioUnitario().setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new IllegalArgumentException("El precio enviado no coincide con la tarifa registrada");
            }
            BigDecimal expected = detail.getPrecioUnitario().multiply(detail.getCantidad()).setScale(2, RoundingMode.HALF_UP);
            if (expected.compareTo(detail.getSubtotal().setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new IllegalArgumentException("El subtotal de una tarifa no coincide con su cantidad");
            }
            total = total.add(detail.getSubtotal());
        }
        if (reserva.getMontoTotal() == null || total.setScale(2, RoundingMode.HALF_UP).compareTo(reserva.getMontoTotal().setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new IllegalArgumentException("El total de la reserva no coincide con sus detalles");
        }
    }

    private ReservaServicesBook toBookEntity(ReservaServicesBookDto dto, ReservaServices header, Reserva reserva) {
        if (dto == null || dto.getTarifaUuid() == null || dto.getClienteNombre() == null || dto.getClienteNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("Cada entrada del libro requiere cliente y tarifa");
        }
        if (dto.getUuid() != null && !dto.getUuid().isBlank()) {
            ReservaServicesBook existing = bookRepository.findByUuid(dto.getUuid())
                    .orElseThrow(() -> new IllegalArgumentException("Detalle de libro no encontrado"));
            if (existing.getReservaServices() != null && existing.getReservaServices() != header) {
                throw new IllegalArgumentException("El detalle de libro ya fue utilizado en otra liquidación");
            }
            if ("DECLARADO".equalsIgnoreCase(existing.getEstadoDetalle())) {
                throw new IllegalArgumentException("El detalle de libro ya fue declarado y no puede reutilizarse");
            }
            if (existing.getCampoDeportivo() == null || !existing.getCampoDeportivo().getUuid().equals(reserva.getCampoDeportivo().getUuid())
                    || !existing.getTarifa().getUuid().equals(dto.getTarifaUuid())) {
                throw new IllegalArgumentException("El detalle de libro no corresponde al campo o tarifa seleccionados");
            }
            existing.setReservaServices(header);
            existing.setEstadoDetalle("DECLARADO");
            validarDetalleDentroDelRango(existing, header.getFechaInicio(), header.getFechaFin());
            return existing;
        }
        Tarifa tarifa = tarifaRepository.findByUuid(dto.getTarifaUuid()).orElseThrow(() -> new IllegalArgumentException("Tarifa del libro no encontrada"));
        if (tarifa.getCampoDeportivo() == null || !tarifa.getCampoDeportivo().getUuid().equals(reserva.getCampoDeportivo().getUuid())
                || !("mensualidad".equalsIgnoreCase(tarifa.getTipoCobro()) || "por_sesion".equalsIgnoreCase(tarifa.getTipoCobro()))) {
            throw new IllegalArgumentException("La tarifa del libro no es válida para este campo services");
        }
        if (dto.getCantidad() == null || dto.getCantidad().signum() <= 0
                || dto.getPrecioUnitario() == null || dto.getSubtotal() == null) {
            throw new IllegalArgumentException("Cada detalle requiere cantidad, precio y subtotal");
        }
        BigDecimal quantity = dto.getCantidad();
        BigDecimal price = dto.getPrecioUnitario();
        BigDecimal subtotal = dto.getSubtotal();
        if (tarifa.getPrecioBase() == null
                || tarifa.getPrecioBase().setScale(2, RoundingMode.HALF_UP)
                .compareTo(price.setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new IllegalArgumentException("El precio enviado no coincide con la tarifa registrada");
        }
        BigDecimal expectedSubtotal = price.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
        if (expectedSubtotal.compareTo(subtotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new IllegalArgumentException("El subtotal enviado no coincide con cantidad por precio");
        }
        ReservaServicesBook entry = new ReservaServicesBook().setReservaServices(header).setCampoDeportivo(reserva.getCampoDeportivo()).setTarifa(tarifa)
                .setClienteNombre(dto.getClienteNombre().trim()).setTipoEntrada(dto.getTipoEntrada())
                .setFechaInicio(dto.getFechaInicio()).setFechaFin(dto.getFechaFin()).setFechaSesion(dto.getFechaSesion())
                .setCantidad(quantity).setPrecioUnitario(price).setSubtotal(subtotal)
                .setEstadoDetalle("DECLARADO");
        validarDetalleDentroDelRango(entry, header.getFechaInicio(), header.getFechaFin());
        if (dto.getContribuyenteUuid() != null && !dto.getContribuyenteUuid().isBlank()) {
            entry.setContribuyente(contribuyenteRepository.findByUuid(dto.getContribuyenteUuid()).orElseThrow(() -> new IllegalArgumentException("Contribuyente del libro no encontrado")));
        }
        if ("MEMBRESIA".equalsIgnoreCase(dto.getTipoEntrada())) {
            if (dto.getFechaInicio() == null || dto.getFechaFin() == null || dto.getFechaFin().isBefore(dto.getFechaInicio())) throw new IllegalArgumentException("Las fechas de membresía no son válidas");
        } else if ("SESION".equalsIgnoreCase(dto.getTipoEntrada())) {
            if (dto.getFechaSesion() == null) throw new IllegalArgumentException("La sesión requiere fecha");
        } else throw new IllegalArgumentException("Tipo de entrada inválido");
        return entry;
    }

    private void validarDetalleDentroDelRango(ReservaServicesBook entry, java.time.LocalDate inicio, java.time.LocalDate fin) {
        if ("MEMBRESIA".equalsIgnoreCase(entry.getTipoEntrada())) {
            if (entry.getFechaInicio() == null || entry.getFechaFin() == null
                    || entry.getFechaInicio().isBefore(inicio) || entry.getFechaFin().isAfter(fin)) {
                throw new IllegalArgumentException("La membresía del libro debe estar completamente dentro del rango de la liquidación");
            }
        } else if ("SESION".equalsIgnoreCase(entry.getTipoEntrada())) {
            if (entry.getFechaSesion() == null || entry.getFechaSesion().isBefore(inicio) || entry.getFechaSesion().isAfter(fin)) {
                throw new IllegalArgumentException("La sesión del libro debe estar dentro del rango de la liquidación");
            }
        }
    }

    @Override
    public void delete(String uuid) {
        ReservaServices entity = repository.findByUuid(uuid)
                .orElseThrow(() -> new IllegalArgumentException("Liquidación no encontrada"));
        String snapshotAnterior = buildLiquidacionSnapshot(entity);
        repository.delete(entity);
        registrarAuditoriaReserva(
                entity.getReserva(),
                "DELETE_SERVICES",
                snapshotAnterior,
                null,
                "Liquidación services eliminada");
    }

    @Override
    public List<ReservaServicesBookDto> findAvailableBookEntries(String campoUuid) {
        if (campoUuid == null || campoUuid.isBlank()) {
            throw new IllegalArgumentException("El campo deportivo es obligatorio");
        }
        return bookRepository.findAvailableByCampoUuid(campoUuid)
                .stream().map(this::toBookDto).collect(Collectors.toList());
    }

    @Override
    public List<ReservaServicesBookDto> findAllAvailableBookEntries() {
        return bookRepository.findAllActive()
                .stream().map(this::toBookDto).collect(Collectors.toList());
    }

    @Override
    public ReservaServicesBookDto createBookEntry(ReservaServicesBookDto dto) {
        if (dto == null || dto.getCampoUuid() == null || dto.getCampoUuid().isBlank()) {
            throw new IllegalArgumentException("El campo deportivo es obligatorio");
        }
        CampoDeportivo campo = campoDeportivoRepository.findByUuid(dto.getCampoUuid())
                .orElseThrow(() -> new IllegalArgumentException("Campo deportivo no encontrado"));
        ReservaServicesBook entry = toStandaloneBookEntity(dto, campo);
        ReservaServicesBook saved = bookRepository.save(entry);
        registrarAuditoriaLibro(
                "CREATE_SERVICES_BOOK_ENTRY",
                saved,
                null,
                buildBookEntrySnapshot(saved),
                "Detalle del libro de servicios registrado");
        return toBookDto(saved);
    }

    @Override
    public void deleteBookEntry(String uuid) {
        ReservaServicesBook entry = bookRepository.findByUuid(uuid)
                .orElseThrow(() -> new IllegalArgumentException("Detalle de libro no encontrado"));
        if (entry.getReservaServices() != null) {
            throw new IllegalArgumentException("Un detalle ya utilizado en una liquidación no puede eliminarse desde el libro");
        }
        String snapshotAnterior = buildBookEntrySnapshot(entry);
        bookRepository.delete(entry);
        registrarAuditoriaLibro(
                "DELETE_SERVICES_BOOK_ENTRY",
                entry,
                snapshotAnterior,
                null,
                "Detalle del libro de servicios eliminado");
    }

    private void registrarAuditoriaReserva(Reserva reserva, String accion, String anterior, String nuevo, String descripcion) {
        registrarAuditoriaReserva(reserva, accion, anterior, nuevo, null, descripcion);
    }

    private void registrarAuditoriaReserva(
            Reserva reserva,
            String accion,
            String anterior,
            String nuevo,
            String datosCambio,
            String descripcion) {
        ReservaAuditoria auditoria = new ReservaAuditoria()
                .setReserva(reserva)
                .setAccion(accion)
                .setEstadoAnterior(reserva.getEstadoReserva())
                .setEstadoNuevo(reserva.getEstadoReserva())
                .setObservaciones(descripcion)
                .setDatosCambio(datosCambio == null ? auditChange(anterior, nuevo) : datosCambio)
                .setFechaAccion(LocalDateTime.now());
        reservaAuditoriaRepository.save(auditoria);
    }

    private String auditChange(String anterior, String nuevo) {
        if (anterior == null) return nuevo;
        if (nuevo == null) return anterior;
        return ReservaAuditoriaSnapshot.change(anterior, nuevo);
    }

    private void registrarAuditoriaLibro(
            String accion,
            ReservaServicesBook entry,
            String anterior,
            String nuevo,
            String descripcion) {
        String cambios = anterior == null
                ? nuevo
                : nuevo == null
                ? anterior
                : ReservaAuditoriaSnapshot.change(anterior, nuevo);
        sistemaAuditoriaService.registrarAccion(
                null,
                accion,
                "RESERVAS",
                "SERVICES_BOOK",
                entry.getUuid(),
                descripcion,
                cambios,
                null,
                null);
    }

    private String buildLiquidacionSnapshot(ReservaServices liquidation) {
        ArrayNode entries = JsonNodeFactory.instance.arrayNode();
        for (ReservaServicesBook entry : liquidation.getBookEntries()) {
            ObjectNode detail = entries.addObject();
            detail.put("uuid", entry.getUuid());
            detail.put("clienteNombre", entry.getClienteNombre());
            detail.put("contribuyenteUuid", entry.getContribuyente() == null
                    ? null : entry.getContribuyente().getUuid());
            detail.put("campoUuid", entry.getCampoDeportivo() == null
                    ? null : entry.getCampoDeportivo().getUuid());
            detail.put("tarifaUuid", entry.getTarifa() == null ? null : entry.getTarifa().getUuid());
            detail.put("tipoEntrada", entry.getTipoEntrada());
            detail.put("fechaInicio", entry.getFechaInicio() == null ? null : entry.getFechaInicio().toString());
            detail.put("fechaFin", entry.getFechaFin() == null ? null : entry.getFechaFin().toString());
            detail.put("fechaSesion", entry.getFechaSesion() == null ? null : entry.getFechaSesion().toString());
            detail.put("cantidad", entry.getCantidad() == null ? null : entry.getCantidad().toPlainString());
            detail.put("precioUnitario", entry.getPrecioUnitario() == null ? null : entry.getPrecioUnitario().toPlainString());
            detail.put("subtotal", entry.getSubtotal() == null ? null : entry.getSubtotal().toPlainString());
            detail.put("estadoDetalle", entry.getEstadoDetalle());
        }
        return ReservaAuditoriaSnapshot.of(
                "uuid", liquidation.getUuid(),
                "fechaInicio", liquidation.getFechaInicio(),
                "fechaFin", liquidation.getFechaFin(),
                "detalles", entries);
    }

    private String buildBookEntrySnapshot(ReservaServicesBook entry) {
        return ReservaAuditoriaSnapshot.of(
                "uuid", entry.getUuid(),
                "clienteNombre", entry.getClienteNombre(),
                "contribuyenteUuid", entry.getContribuyente() == null
                        ? null : entry.getContribuyente().getUuid(),
                "campoUuid", entry.getCampoDeportivo() == null
                        ? null : entry.getCampoDeportivo().getUuid(),
                "tarifaUuid", entry.getTarifa() == null ? null : entry.getTarifa().getUuid(),
                "tipoEntrada", entry.getTipoEntrada(),
                "fechaInicio", entry.getFechaInicio(),
                "fechaFin", entry.getFechaFin(),
                "fechaSesion", entry.getFechaSesion(),
                "cantidad", entry.getCantidad(),
                "precioUnitario", entry.getPrecioUnitario(),
                "subtotal", entry.getSubtotal(),
                "estadoDetalle", entry.getEstadoDetalle());
    }

    private ReservaServicesBook toStandaloneBookEntity(ReservaServicesBookDto dto, CampoDeportivo campo) {
        if (dto.getClienteNombre() == null || dto.getClienteNombre().trim().isEmpty()
                || dto.getTarifaUuid() == null || dto.getTarifaUuid().isBlank()) {
            throw new IllegalArgumentException("Cada detalle requiere cliente y tarifa");
        }
        Tarifa tarifa = tarifaRepository.findByUuid(dto.getTarifaUuid())
                .orElseThrow(() -> new IllegalArgumentException("Tarifa no encontrada"));
        validarTarifaDeServicios(tarifa, campo);
        ReservaServicesBook entry = new ReservaServicesBook()
                .setCampoDeportivo(campo)
                .setTarifa(tarifa)
                .setClienteNombre(dto.getClienteNombre().trim())
                .setTipoEntrada(dto.getTipoEntrada())
                .setFechaInicio(dto.getFechaInicio())
                .setFechaFin(dto.getFechaFin())
                .setFechaSesion(dto.getFechaSesion());
        if (dto.getCantidad() == null || dto.getCantidad().signum() <= 0
                || dto.getPrecioUnitario() == null || dto.getSubtotal() == null) {
            throw new IllegalArgumentException("Cada detalle requiere cantidad, precio y subtotal");
        }
        BigDecimal quantity = dto.getCantidad();
        BigDecimal price = dto.getPrecioUnitario();
        BigDecimal subtotal = dto.getSubtotal();
        if (tarifa.getPrecioBase() == null
                || tarifa.getPrecioBase().setScale(2, RoundingMode.HALF_UP)
                .compareTo(price.setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new IllegalArgumentException("El precio enviado no coincide con la tarifa registrada");
        }
        BigDecimal expectedSubtotal = price.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
        if (expectedSubtotal.compareTo(subtotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new IllegalArgumentException("El subtotal enviado no coincide con cantidad por precio");
        }
        entry.setCantidad(quantity).setPrecioUnitario(price).setSubtotal(subtotal);
        if ("MEMBRESIA".equalsIgnoreCase(dto.getTipoEntrada())) {
            if (dto.getFechaInicio() == null || dto.getFechaFin() == null || dto.getFechaFin().isBefore(dto.getFechaInicio()))
                throw new IllegalArgumentException("Las fechas de membresía no son válidas");
        } else if ("SESION".equalsIgnoreCase(dto.getTipoEntrada())) {
            if (dto.getFechaSesion() == null) throw new IllegalArgumentException("La sesión requiere fecha");
        } else throw new IllegalArgumentException("Tipo de entrada inválido");
        if (dto.getContribuyenteUuid() != null && !dto.getContribuyenteUuid().isBlank()) {
            entry.setContribuyente(contribuyenteRepository.findByUuid(dto.getContribuyenteUuid())
                    .orElseThrow(() -> new IllegalArgumentException("Contribuyente no encontrado")));
        }
        return entry;
    }

    private void validarTarifaDeServicios(Tarifa tarifa, CampoDeportivo campo) {
        if (tarifa.getCampoDeportivo() == null || !campo.getUuid().equals(tarifa.getCampoDeportivo().getUuid())
                || !("mensualidad".equalsIgnoreCase(tarifa.getTipoCobro()) || "por_sesion".equalsIgnoreCase(tarifa.getTipoCobro()))) {
            throw new IllegalArgumentException("La tarifa no es válida para servicios de este campo");
        }
    }

    private ReservaServicesBookDto toBookDto(ReservaServicesBook entry) {
        CampoDeportivo campo = entry.getCampoDeportivo();
        Tarifa tarifa = entry.getTarifa();
        ComplejoDeportivo complejo = campo == null ? null : campo.getComplejo();
        Contribuyente contribuyente = entry.getContribuyente();
        return new ReservaServicesBookDto()
                .setIdReservaServicesBook(entry.getIdReservaServicesBook())
                .setUuid(entry.getUuid())
                .setEstado(entry.isEstado())
                .setFechaCreacion(entry.getFechaCreacion())
                .setEstadoDetalle(entry.getEstadoDetalle())
                .setReservaServicesUuid(entry.getReservaServices() == null ? null : entry.getReservaServices().getUuid())
                .setCampoUuid(campo == null ? null : campo.getUuid())
                .setCampoNombre(campo == null ? null : campo.getNombre())
                .setCampoCodigo(campo == null ? null : campo.getCodigo())
                .setComplejoUuid(complejo == null ? null : complejo.getUuid())
                .setComplejoNombre(complejo == null ? null : complejo.getNombre())
                .setContribuyenteUuid(contribuyente == null ? null : contribuyente.getUuid())
                .setContribuyenteNombre(contribuyente == null ? null : contribuyente.getNombreCompleto())
                .setClienteNombre(entry.getClienteNombre())
                .setTarifaUuid(tarifa == null ? null : tarifa.getUuid())
                .setTarifaDescripcion(tarifa == null ? null : tarifa.getDescripcion())
                .setTarifaTipoCobro(tarifa == null ? null : tarifa.getTipoCobro())
                .setTarifaPrecioBase(tarifa == null ? null : tarifa.getPrecioBase())
                .setTarifaFechaInicio(tarifa == null ? null : tarifa.getFechaInicio())
                .setTarifaFechaFin(tarifa == null ? null : tarifa.getFechaFin())
                .setTarifaFrecuencia(tarifa == null ? null : tarifa.getFrecuencia())
                .setTarifaSesionesIncluidas(tarifa == null ? null : tarifa.getSesionesIncluidas())
                .setClasificadorRuatNombre(tarifa == null || tarifa.getClasificadorRuat() == null
                        ? null : tarifa.getClasificadorRuat().getNombre())
                .setTipoEntrada(entry.getTipoEntrada())
                .setFechaInicio(entry.getFechaInicio()).setFechaFin(entry.getFechaFin())
                .setFechaSesion(entry.getFechaSesion()).setCantidad(entry.getCantidad())
                .setPrecioUnitario(entry.getPrecioUnitario()).setSubtotal(entry.getSubtotal());
    }

    private ReservaServicesDto toDto(ReservaServices entity) {
        ReservaDto reservaDto = ReservaMapper.toDto(entity.getReserva());
        if (entity.getReserva().getTarifaDetallesList() != null) {
            List<ReservaTarifaDetalleDto> details = entity.getReserva().getTarifaDetallesList().stream()
                    .map(detail -> {
                        ReservaTarifaDetalleDto detailDto = ReservaTarifaDetalleMapper.toDto(detail, false);
                        if (detail.getTarifa() != null) {
                            detailDto.setTarifaDto(TarifaMapper.toDto(detail.getTarifa(), false));
                        }
                        return detailDto;
                    })
                    .collect(Collectors.toList());
            reservaDto.setTarifaDetallesDtoList(details);
        }
        ReservaServicesDto dto = new ReservaServicesDto()
                .setIdReservaServices(entity.getIdReservaServices())
                .setUuid(entity.getUuid())
                .setEstado(entity.isEstado())
                .setFechaCreacion(entity.getFechaCreacion())
                .setReservaDto(reservaDto)
                .setFechaInicio(entity.getFechaInicio()).setFechaFin(entity.getFechaFin());
        for (ReservaServicesBook entry : entity.getBookEntries()) dto.getBookEntries().add(toBookDto(entry));
        return dto;
    }
}
