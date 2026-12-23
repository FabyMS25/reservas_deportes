package com.gamq.deportes.controller;

import com.gamq.deportes.dto.ReservaServicesDto;
import com.gamq.deportes.dto.ReservaServicesFilter;
import com.gamq.deportes.dto.ReservaServicesBookDto;
import com.gamq.deportes.dto.response.Response;
import com.gamq.deportes.service.ReservaServicesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservas-services")
@PreAuthorize("denyAll()")
@Tag(name = "Liquidaciones de servicios", description = "API para liquidaciones agrupadas de servicios")
public class ReservaServicesController {
    private final ReservaServicesService service;
    public ReservaServicesController(ReservaServicesService service) { this.service = service; }

    @GetMapping
    @PreAuthorize("@permissions.has('/reservations/services','VER')")
    @Operation(summary = "Obtener liquidaciones de servicios con filtros y paginación")
    public Response findFiltered(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Integer tab,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) String estadoReserva,
            @RequestParam(required = false) String estadoValidacion,
            @RequestParam(required = false) String campoUuid,
            @RequestParam(required = false) String complejoUuid,
            @RequestParam(required = false) String contribuyenteUuid,
            @RequestParam(required = false) String organizacionUuid,
            @RequestParam(required = false) String clasificadorUuid,
            @RequestParam(required = false) String tipoEntrada,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDirection) {
        return findPage(page, size, tab, searchTerm, estadoReserva, estadoValidacion,
                campoUuid, complejoUuid, contribuyenteUuid,
                organizacionUuid, clasificadorUuid, tipoEntrada, fromDate, toDate,
                sortBy, sortDirection);
    }

    @GetMapping("/all")
    @PreAuthorize("@permissions.has('/reservations/services','VER')")
    @Operation(summary = "Obtener todas las liquidaciones de servicios sin paginación")
    public Response findAllUnpaged(
            @RequestParam(required = false) Integer tab,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) String estadoReserva,
            @RequestParam(required = false) String estadoValidacion,
            @RequestParam(required = false) String campoUuid,
            @RequestParam(required = false) String complejoUuid,
            @RequestParam(required = false) String contribuyenteUuid,
            @RequestParam(required = false) String organizacionUuid,
            @RequestParam(required = false) String clasificadorUuid,
            @RequestParam(required = false) String tipoEntrada,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate) {
        return Response.ok().setPayload(service.findAll(buildFilter(tab, searchTerm, estadoReserva,
                estadoValidacion, campoUuid, complejoUuid, contribuyenteUuid,
                organizacionUuid, clasificadorUuid, tipoEntrada, fromDate, toDate)));
    }

    private Response findPage(int page, int size, Integer tab, String searchTerm, String estadoReserva,
                              String estadoValidacion, String campoUuid,
                              String complejoUuid, String contribuyenteUuid, String organizacionUuid,
                              String clasificadorUuid, String tipoEntrada, String fromDate, String toDate,
                              String sortBy, String sortDirection) {
        if (page < 0 || size < 1 || size > 200) {
            return Response.unprocessableEntity().setPayload("Los parámetros de paginación no son válidos");
        }
        ReservaServicesFilter filter = buildFilter(tab, searchTerm, estadoReserva, estadoValidacion,
                campoUuid, complejoUuid, contribuyenteUuid, organizacionUuid,
                clasificadorUuid, tipoEntrada, fromDate, toDate);
        Map<String, String> sortableFields = Map.ofEntries(
                Map.entry("fechaCreacion", "fechaCreacion"),
                Map.entry("fechaInicio", "fechaInicio"),
                Map.entry("fechaFin", "fechaFin"),
                Map.entry("reservaDto.campoDeportivoDto.complejoDto.nombre", "reserva.campoDeportivo.complejo.nombre"),
                Map.entry("reservaDto.campoDeportivoDto.nombre", "reserva.campoDeportivo.nombre"),
                Map.entry("reservaDto.contribuyenteDto.nombreCompleto", "reserva.contribuyente.nombreCompleto"),
                Map.entry("reservaDto.organizacionDto.nombre", "reserva.organizacion.nombre"),
                Map.entry("reservaDto.tipoReserva", "reserva.tipoReserva"),
                Map.entry("reservaDto.estadoValidacion", "reserva.estadoValidacion"),
                Map.entry("reservaDto.estadoReserva", "reserva.estadoReserva"),
                Map.entry("reservaDto.fechaReserva", "reserva.fechaReserva"),
                Map.entry("reservaDto.fechaLimitePago", "reserva.fechaLimitePago"),
                Map.entry("reservaDto.fechaActualizacion", "reserva.fechaActualizacion"),
                Map.entry("reservaDto.cancelacionAutomatica", "reserva.cancelacionAutomatica"),
                Map.entry("reservaDto.observaciones", "reserva.observaciones"),
                Map.entry("reservaDto.motivoCancelacionAutomatica", "reserva.motivoCancelacionAutomatica"),
                Map.entry("reservaDto.motivoRechazo", "reserva.motivoRechazo"),
                Map.entry("reservaDto.motivoGratuidad", "reserva.motivoGratuidad"),
                Map.entry("reservaDto.fechaAprobacion", "reserva.fechaAprobacion"),
                Map.entry("reservaDto.fechaRechazo", "reserva.fechaRechazo"),
                Map.entry("reservaDto.esReservaGratuita", "reserva.esReservaGratuita"),
                Map.entry("reservaDto.montoTotal", "reserva.montoTotal"),
                Map.entry("reservaDto.numeroReserva", "reserva.numeroReserva"),
                Map.entry("reservaDto.numeroTasa", "reserva.numeroTasa"));
        String sortField = sortableFields.getOrDefault(sortBy, "fechaCreacion");
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(new Sort.Order(direction, sortField),
                new Sort.Order(direction, "idReservaServices"));
        return Response.ok().setPayload(service.findAll(filter, PageRequest.of(page, size, sort)));
    }

    private ReservaServicesFilter buildFilter(Integer tab, String searchTerm, String estadoReserva,
                                              String estadoValidacion,
                                              String campoUuid, String complejoUuid, String contribuyenteUuid,
                                              String organizacionUuid, String clasificadorUuid, String tipoEntrada,
                                              String fromDate, String toDate) {
        ReservaServicesFilter filter = new ReservaServicesFilter();
        filter.setTab(tab);
        filter.setSearchTerm(searchTerm);
        filter.setEstadoReserva(estadoReserva);
        filter.setEstadoValidacion(estadoValidacion);
        filter.setCampoUuid(campoUuid);
        filter.setComplejoUuid(complejoUuid);
        filter.setContribuyenteUuid(contribuyenteUuid);
        filter.setOrganizacionUuid(organizacionUuid);
        filter.setClasificadorUuid(clasificadorUuid);
        filter.setTipoEntrada(tipoEntrada);
        if (fromDate != null && !fromDate.isBlank()) filter.setFromDate(LocalDate.parse(fromDate.substring(0, 10)));
        if (toDate != null && !toDate.isBlank()) filter.setToDate(LocalDate.parse(toDate.substring(0, 10)));
        return filter;
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("@permissions.has('/reservations/services','VER')")
    public Response find(@PathVariable String uuid) { return Response.ok().setPayload(service.findByUuid(uuid)); }

    @GetMapping("/reserva/{reservaUuid}")
    @PreAuthorize("@permissions.has('/reservations/services','VER')")
    public Response findByReserva(@PathVariable String reservaUuid) { return Response.ok().setPayload(service.findByReservaUuid(reservaUuid)); }

    @PostMapping
    @PreAuthorize("@permissions.has('/reservations/services','CREAR')")
    public Response create(@RequestBody ReservaServicesDto dto) { return Response.ok().setPayload(service.create(dto)); }

    @PutMapping("/{uuid}")
    // There is no EDITAR/ACTUALIZAR action for services. A completed
    // liquidation is immutable; corrections go through cancellation and a
    // new RUAT-first registration.
    @PreAuthorize("denyAll()")
    public Response update(@PathVariable String uuid, @RequestBody ReservaServicesDto dto) {
        return Response.ok().setPayload(service.update(uuid, dto));
    }

    @DeleteMapping("/{uuid}")
    @PreAuthorize("@permissions.has('/reservations/services','ANULAR')")
    public Response delete(@PathVariable String uuid) { service.delete(uuid); return Response.ok().setPayload(uuid); }

    @GetMapping("/book")
    @PreAuthorize("@permissions.has('/reservations/services','CREAR-LIBRO-DETALLE') or @permissions.has('/reservations/services','CREAR')")
    public Response findAvailableBook(@RequestParam String campoUuid) {
        return Response.ok().setPayload(service.findAvailableBookEntries(campoUuid));
    }

    @GetMapping("/book/all")
    @PreAuthorize("@permissions.has('/reservations/services','VER')")
    public Response findAllAvailableBook() {
        return Response.ok().setPayload(service.findAllAvailableBookEntries());
    }

    @PostMapping("/book")
    @PreAuthorize("@permissions.has('/reservations/services','CREAR-LIBRO-DETALLE')")
    public Response createBook(@RequestBody ReservaServicesBookDto dto) {
        return Response.ok().setPayload(service.createBookEntry(dto));
    }

    @DeleteMapping("/book/{uuid}")
    @PreAuthorize("@permissions.has('/reservations/services','CREAR-LIBRO-DETALLE')")
    public Response deleteBook(@PathVariable String uuid) {
        service.deleteBookEntry(uuid);
        return Response.ok().setPayload(uuid);
    }
}
