package com.gamq.deportes.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter @Setter @NoArgsConstructor @Accessors(chain = true)
public class ReservaServicesDto {
    private Long idReservaServices;
    private String uuid;
    /** Internal soft-delete flag; returned for compatibility but never shown as a column. */
    private boolean estado;
    private LocalDateTime fechaCreacion;
    private ReservaDto reservaDto;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private List<ReservaServicesBookDto> bookEntries = new ArrayList<>();
}
