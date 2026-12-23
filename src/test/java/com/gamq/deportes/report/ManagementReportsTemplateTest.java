package com.gamq.deportes.report;

import net.sf.jasperreports.engine.JasperCompileManager;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ManagementReportsTemplateTest {

    @Test
    void compilesManagementReportTemplates() throws Exception {
        List<String> templates = List.of(
                "Listado.jrxml",
                "ListadoRecu.jrxml",
                "ListadoMensual.jrxml",
                "LisMenAlumno.jrxml",
                "ListadoMensualResumen.jrxml",
                "ListadoBorderoux.jrxml",
                "listpago.jrxml",
                "ListadoServices.jrxml",
                "ResumenActivosGestion.jrxml"
        );

        for (String templateName : templates) {
            try (InputStream template = getClass().getResourceAsStream("/reportes/" + templateName)) {
                assertNotNull(template, templateName + " should be on the classpath");
                assertNotNull(JasperCompileManager.compileReport(template), templateName + " should compile");
            }
        }
    }
}
