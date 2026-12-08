package com.gamq.deportes.security;

import com.gamq.deportes.dto.ContribuyenteDto;
import com.gamq.deportes.dto.OrganizacionDto;
import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.repository.OrganizacionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MensualidadPermissionTest {
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private void login(Set<String> permissions) {
        var principal = new DeportesPrincipal("user", "TAXPAYER", false, permissions);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }
    @Test void requierePermisoYContribuyentePropioNoRepresentacion() {
        OrganizacionRepository organizations = mock(OrganizacionRepository.class);
        when(organizations.findByUuid("school")).thenReturn(Optional.empty());
        var service = new PermissionAuthorizationService(null, null, null, null,
                organizations, null, null, null, null, null);
        ReservaDto dto = new ReservaDto(); dto.setTipoReserva("periodo");
        ContribuyenteDto payer = new ContribuyenteDto(); payer.setUuid("user"); dto.setContribuyenteDto(payer);
        OrganizacionDto school = new OrganizacionDto(); school.setUuid("school"); dto.setOrganizacionDto(school);
        login(Set.of(PermissionCatalog.key("/reservations/schools", "CREAR")));
        assertTrue(service.reservationBody("CREAR", dto));
        payer.setUuid("other");
        assertFalse(service.reservationBody("CREAR", dto));
        payer.setUuid("user");
        login(Set.of());
        assertFalse(service.reservationBody("CREAR", dto));
    }
}
