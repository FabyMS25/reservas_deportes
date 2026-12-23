package com.gamq.deportes.report;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class TicketServicesReportTest {

    @Test
    void compilesServicesTicketTemplate() throws Exception {
        try (InputStream template = getClass().getResourceAsStream("/reportes/ticketservices.jrxml")) {
            assertNotNull(template);
            JasperReport report = JasperCompileManager.compileReport(template);
            assertNotNull(report);
        }
    }
}
