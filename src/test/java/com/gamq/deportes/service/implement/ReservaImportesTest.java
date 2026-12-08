package com.gamq.deportes.service.implement;

import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.dto.ReservaTarifaDetalleDto;
import com.gamq.deportes.model.Contribuyente;
import com.gamq.deportes.model.Organizacion;
import com.gamq.deportes.model.Reserva;
import com.gamq.deportes.model.ReservaPeriodo;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReservaImportesTest {
    private final ReservaServiceImpl service = mock(ReservaServiceImpl.class, CALLS_REAL_METHODS);

    @Test
    void gratuidadAceptaCerosSinModificarLosImportesYRechazaOtrosValores() {
        Contribuyente contribuyente = new Contribuyente();
        contribuyente.setEsDeportistaElite(true);
        ReservaDto dto = new ReservaDto();
        dto.setEsReservaGratuita(true);
        BigDecimal cero = new BigDecimal("0.00");
        dto.setMontoTotal(cero);
        ReservaTarifaDetalleDto linea = new ReservaTarifaDetalleDto();
        linea.setSubtotal(cero);
        linea.setPrecioUnitario(cero);
        dto.setTarifaDetallesDtoList(List.of(linea));
        ReflectionTestUtils.invokeMethod(service, "validarGratuidadFinal", dto, contribuyente, null);
        assertSame(cero, dto.getMontoTotal());
        assertSame(cero, linea.getSubtotal());
        assertSame(cero, linea.getPrecioUnitario());
        linea.setSubtotal(BigDecimal.ONE);
        assertThrows(IllegalArgumentException.class, () ->
                ReflectionTestUtils.invokeMethod(service, "validarGratuidadFinal", dto, contribuyente, null));
        assertEquals(BigDecimal.ONE, linea.getSubtotal());
    }

    @Test
    void mensualidadValidaTarifaSinReemplazarMontoEnviado() {
        Organizacion escuela = new Organizacion();
        escuela.setRequierePagoMensualidad(true);
        escuela.setTarifaMensual(50);
        Reserva reserva = new Reserva();
        reserva.setOrganizacion(escuela);
        reserva.getReservasPeriodoList().add(new ReservaPeriodo());
        BigDecimal monto = new BigDecimal("50.000");
        reserva.setMontoTotal(monto);
        ReflectionTestUtils.invokeMethod(service, "validarTotalMensualidad", reserva, monto);
        assertSame(monto, reserva.getMontoTotal());
        assertThrows(IllegalArgumentException.class, () ->
                ReflectionTestUtils.invokeMethod(service, "validarTotalMensualidad", reserva, BigDecimal.ONE));
        assertSame(monto, reserva.getMontoTotal());
    }
}
