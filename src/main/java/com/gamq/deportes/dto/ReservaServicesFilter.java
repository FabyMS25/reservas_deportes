package com.gamq.deportes.dto;

import lombok.Data;
import java.time.LocalDate;

/** Filters used by the services-liquidation list. */
@Data
public class ReservaServicesFilter {
    private Integer tab;
    private String searchTerm;
    private String estadoReserva;
    private String estadoValidacion;
    private String campoUuid;
    private String complejoUuid;
    private String contribuyenteUuid;
    private String organizacionUuid;
    private String clasificadorUuid;
    private String tipoEntrada;
    private LocalDate fromDate;
    private LocalDate toDate;

    public String getEstadoReservaFromTab() {
        if (tab == null) return null;
        return switch (tab) {
            case 1 -> "SOLICITADA";
            case 2 -> "PENDIENTE";
            case 3 -> "PAGADA";
            case 4 -> "EN_CURSO";
            case 5 -> "COMPLETADA";
            case 6 -> "CANCELADA,EXPIRADA,NO_SHOW";
            default -> null;
        };
    }
}
