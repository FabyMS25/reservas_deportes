package com.gamq.deportes.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import jakarta.persistence.Column;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.ArrayList;

@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
@ToString
@JsonInclude(value = JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class TarifaDto {
    private Long idTarifa;
    private String uuid;
    private boolean estado;
    private LocalDateTime fechaCreacion;

    private BigDecimal precioBase;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private LocalTime desde;
    private LocalTime hasta;
    private Boolean activo = true;
    private String descripcion;
    private String observaciones;
    @Column(name = "tipo_cobro", length = 20)
    @Pattern(regexp = "por_hora|por_persona|por_evento|por_sesion|mensualidad", message = "Tipo de cobro no válido")
    private String tipoCobro; // 'por_hora' | 'por_persona' | 'por_evento' | 'por_sesion' | 'mensualidad' | 'por_club';

    /** Reject the retired billing type on tariff writes, including nested field tariffs. */
    public void validarTipoCobroPermitido() {
        if ("por_club".equalsIgnoreCase(tipoCobro == null ? "" : tipoCobro.trim())) {
            throw new IllegalArgumentException("El tipo de cobro por club ya no esta disponible; seleccione mensualidad o por sesion");
        }
    }

    private String frecuencia; // 'diaria' | 'semanal' | 'mensual'; // For recurring calculations
    private BigDecimal sesionesIncluidas; // number; // For 'mensualidad' or 'por_club' types

    private CampoDeportivoDto campoDeportivoDto;
    private ClasificadorRuatDto clasificadorRuatDto;

    private List<TarifaCategoriaDto> categoriasDtoList = new ArrayList<>();
    private List<TarifaConceptoDto> conceptosDtos = new ArrayList<>();
}
