package com.gamq.deportes.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @Accessors(chain = true)
public class ReservaServicesBookDto {
    private Long idReservaServicesBook;
    private String uuid;
    /** Internal soft-delete flag; returned for compatibility but never shown as a column. */
    private boolean estado;
    private LocalDateTime fechaCreacion;
    private String estadoDetalle;
    private String reservaServicesUuid;
    private String campoUuid;
    private String campoNombre;
    private String campoCodigo;
    private String complejoUuid;
    private String complejoNombre;
    private String tarifaDescripcion;
    private String tarifaTipoCobro;
    private BigDecimal tarifaPrecioBase;
    private LocalDate tarifaFechaInicio;
    private LocalDate tarifaFechaFin;
    private String tarifaFrecuencia;
    private BigDecimal tarifaSesionesIncluidas;
    private String clasificadorRuatNombre;
    private String contribuyenteUuid;
    private String contribuyenteNombre;
    private String clienteNombre;
    private String tarifaUuid;
    private String tipoEntrada;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private LocalDate fechaSesion;
    private BigDecimal cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal subtotal;
}
