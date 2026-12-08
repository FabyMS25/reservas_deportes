package com.gamq.deportes.security;

import com.gamq.deportes.dto.CampoDeportivoDto;
import com.gamq.deportes.dto.ContribuyenteDto;
import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.model.CampoDeportivo;
import com.gamq.deportes.repository.CampoDeportivoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReservaCreationPermissionTest {
    private final CampoDeportivoRepository fields = mock(CampoDeportivoRepository.class);
    private final PermissionAuthorizationService service = new PermissionAuthorizationService(
            null, null, null, null, null, null, fields, null, null, null);

    @AfterEach
    void clearAuthentication() { SecurityContextHolder.clearContext(); }

    private void login(String permission) {
        DeportesPrincipal principal = new DeportesPrincipal("user", "TAXPAYER", false,
                Set.of(PermissionCatalog.key("/reservations/recurrent", permission)));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, java.util.List.of()));
    }

    private ReservaDto recurrente(boolean solicitud, boolean gratuita, boolean requiereAprobacion) {
        ReservaDto dto = new ReservaDto();
        dto.setTipoReserva("recurrente");
        dto.setEstadoReserva(solicitud ? "SOLICITADA" : "PENDIENTE");
        dto.setEstadoValidacion(solicitud ? "PENDIENTE" : "APROBADA");
        dto.setEsReservaGratuita(gratuita);
        ContribuyenteDto contribuyente = new ContribuyenteDto();
        contribuyente.setUuid("user");
        dto.setContribuyenteDto(contribuyente);
        CampoDeportivoDto campoDto = new CampoDeportivoDto();
        campoDto.setUuid("campo");
        dto.setCampoDeportivoDto(campoDto);
        CampoDeportivo campo = new CampoDeportivo();
        campo.setRequiereAprobacion(requiereAprobacion);
        when(fields.findByUuid("campo")).thenReturn(Optional.of(campo));
        return dto;
    }

    @Test
    void crearAutorizaSolicitudInclusoCuandoElCampoRequiereAprobacion() {
        login("CREAR");
        assertTrue(service.reservationBody("CREAR", recurrente(true, false, true)));
        assertTrue(service.reservationBody("CREAR", recurrente(true, true, true)));
        assertTrue(service.reservationBody("CREAR", recurrente(false, false, false)));
    }

    @Test
    void solicitudNoAutorizaReservaDirectaInclusoSiEsGratuita() {
        login("CREAR-SOLICITUD");
        assertTrue(service.reservationBody("CREAR", recurrente(true, false, false)));
        assertTrue(service.reservationBody("CREAR", recurrente(true, true, false)));
        assertFalse(service.reservationBody("CREAR", recurrente(false, false, false)));
        assertFalse(service.reservationBody("CREAR", recurrente(false, true, false)));
    }
}
