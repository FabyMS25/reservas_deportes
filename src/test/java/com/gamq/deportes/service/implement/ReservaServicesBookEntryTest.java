package com.gamq.deportes.service.implement;

import com.gamq.deportes.dto.ReservaServicesBookDto;
import com.gamq.deportes.model.CampoDeportivo;
import com.gamq.deportes.model.ReservaServicesBook;
import com.gamq.deportes.model.Tarifa;
import com.gamq.deportes.repository.TarifaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReservaServicesBookEntryTest {
    @Test
    void derivesEntryAmountsFromTheSelectedTariffWhenClientOnlySendsQuantity() {
        CampoDeportivo field = new CampoDeportivo().setUuid("field-uuid");
        Tarifa tariff = new Tarifa("tariff-uuid")
                .setCampoDeportivo(field)
                .setTipoCobro("por_sesion")
                .setPrecioBase(new BigDecimal("27.50"));
        TarifaRepository tariffRepository = mock(TarifaRepository.class);
        when(tariffRepository.findByUuid("tariff-uuid")).thenReturn(Optional.of(tariff));

        ReservaServicesServiceImpl service = mock(ReservaServicesServiceImpl.class, CALLS_REAL_METHODS);
        ReflectionTestUtils.setField(service, "tarifaRepository", tariffRepository);
        ReservaServicesBookDto request = new ReservaServicesBookDto()
                .setCampoUuid("field-uuid")
                .setClienteNombre("Cliente")
                .setTarifaUuid("tariff-uuid")
                .setTipoEntrada("SESION")
                .setFechaSesion(LocalDate.of(2026, 12, 23))
                .setCantidad(new BigDecimal("2"));

        ReservaServicesBook entry = ReflectionTestUtils.invokeMethod(
                service, "toStandaloneBookEntity", request, field);

        assertEquals(new BigDecimal("2.00"), entry.getCantidad());
        assertEquals(new BigDecimal("27.50"), entry.getPrecioUnitario());
        assertEquals(new BigDecimal("55.00"), entry.getSubtotal());
    }
}
