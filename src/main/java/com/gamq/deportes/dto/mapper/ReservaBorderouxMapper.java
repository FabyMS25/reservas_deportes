package com.gamq.deportes.dto.mapper;

import com.gamq.deportes.dto.ReservaBorderouxDto;
import com.gamq.deportes.dto.ComplejoDeportivoDto;
import com.gamq.deportes.model.ReservaBorderoux;
import com.gamq.deportes.model.ComplejoDeportivo;

import java.util.stream.Collectors;

public class ReservaBorderouxMapper {

    private ReservaBorderouxMapper() {
    }

    public static ReservaBorderouxDto toDto(
            ReservaBorderoux borderoux, boolean includeReservation) {
        if (borderoux == null) {
            return null;
        }
        ReservaBorderouxDto dto = new ReservaBorderouxDto();
        dto.setIdReservaBorderoux(borderoux.getIdReservaBorderoux());
        dto.setUuid(borderoux.getUuid());
        dto.setEstado(borderoux.isEstado());
        dto.setFechaCreacion(borderoux.getFechaCreacion());
        dto.setFechaActividad(borderoux.getFechaActividad());
        dto.setPorcentajeAplicado(borderoux.getPorcentajeAplicado());
        dto.setSubtotal(borderoux.getSubtotal());
        dto.setObservaciones(borderoux.getObservaciones());

        ComplejoDeportivo complejo = borderoux.getComplejoDeportivo();
        if (complejo == null && borderoux.getCampoDeportivo() != null) {
            complejo = borderoux.getCampoDeportivo().getComplejo();
        }
        if (complejo != null) {
            ComplejoDeportivoDto complejoDto = new ComplejoDeportivoDto();
            complejoDto.setUuid(complejo.getUuid());
            complejoDto.setNombre(complejo.getNombre());
            dto.setComplejoDto(complejoDto);
        }
        if (borderoux.getCampoDeportivo() != null) {
            dto.setCampoDeportivoDto(CampoDeportivoMapper.toDto(borderoux.getCampoDeportivo(), false));
        }
        if (borderoux.getCategoriaDeportiva() != null) {
            dto.setCategoriaDeportivaDto(CategoriaMapper.toDto(borderoux.getCategoriaDeportiva()));
        }
        if (borderoux.getTalonariosList() != null) {
            dto.setTalonariosDtoList(borderoux.getTalonariosList().stream()
                    .map(ReservaBorderouxTalonarioMapper::toDto)
                    .collect(Collectors.toList()));
        }
        if (includeReservation && borderoux.getReserva() != null) {
            dto.setReservaDto(ReservaMapper.toDto(borderoux.getReserva()));
        }
        return dto;
    }

    public static ReservaBorderoux toEntity(ReservaBorderouxDto dto) {
        if (dto == null) {
            return null;
        }
        ReservaBorderoux borderoux = new ReservaBorderoux();
        borderoux.setUuid(dto.getUuid());
        borderoux.setEstado(dto.isEstado());
        borderoux.setFechaActividad(dto.getFechaActividad());
        borderoux.setPorcentajeAplicado(dto.getPorcentajeAplicado());
        borderoux.setSubtotal(dto.getSubtotal());
        borderoux.setObservaciones(dto.getObservaciones());
        return borderoux;
    }
}
