package com.gamq.deportes.security;

import com.gamq.deportes.model.ConfiguracionSistema;
import com.gamq.deportes.repository.ConfiguracionSistemaRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MensualidadScopeTest {
    private static final String KEY = "HABILITAR_RESERVAS_PERIODO_ESCUELAS";
    private final ConfiguracionSistemaRepository repository = mock(ConfiguracionSistemaRepository.class);
    private final ConfiguracionResolver resolver = new ConfiguracionResolver(repository, null);

    @Test void representanteScopeNoSeConsultaParaContribuyenteComun() {
        var enabled = new ConfiguracionSistema(); enabled.setValorBoolean(true);
        when(repository.findAudienceCandidates(KEY, List.of("representante", "contribuyente", "global")))
                .thenReturn(List.of(enabled));
        when(repository.findAudienceCandidates(KEY, List.of("contribuyente", "global")))
                .thenReturn(List.of());
        assertTrue(resolver.permisoHabilitadoParaAudiencia(KEY, true));
        assertFalse(resolver.permisoHabilitadoParaAudiencia(KEY, false));
    }
    @Test void contribuyenteScopeAplicaATutorYRepresentante() {
        var enabled = new ConfiguracionSistema(); enabled.setValorBoolean(true);
        when(repository.findAudienceCandidates(KEY, List.of("representante", "contribuyente", "global")))
                .thenReturn(List.of(enabled));
        when(repository.findAudienceCandidates(KEY, List.of("contribuyente", "global")))
                .thenReturn(List.of(enabled));
        assertTrue(resolver.permisoHabilitadoParaAudiencia(KEY, true));
        assertTrue(resolver.permisoHabilitadoParaAudiencia(KEY, false));
    }
}
