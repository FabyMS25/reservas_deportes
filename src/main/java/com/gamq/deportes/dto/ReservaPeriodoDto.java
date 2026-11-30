package com.gamq.deportes.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
@ToString
@JsonInclude(value = JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReservaPeriodoDto {
    private String uuid;
    private boolean estado;
    private Date fechaCreacion;

    // Period information
    private Integer mes; // 1-12
    // Keep the established API field for existing clients; accept the ASCII
    // spelling as an input alias for newer integrations.
    @JsonProperty("año")
    @JsonAlias("anio")
    private Integer anio;

    // School context
    private String matricula;
    private String disciplina;
    private String entrenador;

    private EstudianteEscuelaDto estudianteEscuelaDto;

    private ReservaDto reservaRecurrenteBaseDto;

    private ReservaDto reservaDto;
}
