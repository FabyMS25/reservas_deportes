package com.gamq.deportes.service.implement;

import com.gamq.deportes.model.Contribuyente;
import com.gamq.deportes.model.EstudianteEscuela;
import com.gamq.deportes.model.Organizacion;
import com.gamq.deportes.model.OrganizacionRepresentante;
import com.gamq.deportes.model.Reserva;
import com.gamq.deportes.security.DeportesPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MensualidadTutorTest {
    private final ReservaServiceImpl service = mock(ReservaServiceImpl.class, CALLS_REAL_METHODS);

    private void login() {
        DeportesPrincipal principal = new DeportesPrincipal("user", "TAXPAYER", false);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }

    @Test void tutorPuedeGestionarSuEstudianteSinRepresentarLaEscuela() {
        login();
        Contribuyente tutor = new Contribuyente(); tutor.setUuid("user");
        EstudianteEscuela enrollment = new EstudianteEscuela(); enrollment.setContribuyenteDto(tutor);
        Reserva reserva = new Reserva(); reserva.setOrganizacion(new Organizacion());
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(service,
                "validarAccesoMensualidadParaContribuyente", enrollment, reserva));
        tutor.setUuid("other");
        assertThrows(IllegalArgumentException.class, () -> ReflectionTestUtils.invokeMethod(service,
                "validarAccesoMensualidadParaContribuyente", enrollment, reserva));
    }

    @Test void representantePuedeGestionarEstudianteDeSuEscuela() {
        login();
        Contribuyente representante = new Contribuyente(); representante.setUuid("user"); representante.setEstadoUsuario("ACTIVO");
        OrganizacionRepresentante link = new OrganizacionRepresentante(); link.setContribuyente(representante);
        Organizacion school = new Organizacion(); school.getRepresentantes().add(link);
        Reserva reserva = new Reserva(); reserva.setOrganizacion(school);
        EstudianteEscuela enrollment = new EstudianteEscuela();
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(service,
                "validarAccesoMensualidadParaContribuyente", enrollment, reserva));
    }
}
