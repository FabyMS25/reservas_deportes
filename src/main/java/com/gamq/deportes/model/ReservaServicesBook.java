package com.gamq.deportes.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @Accessors(chain = true)
@Entity
@Table(name = "reservas_services_book", indexes = {
        @Index(name = "idx_services_book_uuid", columnList = "uuid", unique = true),
        @Index(name = "idx_services_book_header", columnList = "id_reserva_services"),
        @Index(name = "idx_services_book_tarifa", columnList = "id_tarifa")
})
@SQLDelete(sql = "UPDATE reservas_services_book SET estado = true WHERE id_reserva_services_book = ?")
@SQLRestriction("estado = false")
public class ReservaServicesBook {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva_services_book") private Long idReservaServicesBook;
    @Column(name = "uuid", nullable = false, unique = true, length = 50) private String uuid;
    @Column(name = "estado", nullable = false) private boolean estado;
    @Column(name = "estado_detalle", nullable = false, length = 20) private String estadoDetalle = "REGISTRADO";
    @Column(name = "fecha_creacion", nullable = false, updatable = false) private LocalDateTime fechaCreacion;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_reserva_services") private ReservaServices reservaServices;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "id_campo_deportivo", nullable = false) private CampoDeportivo campoDeportivo;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_contribuyente") private Contribuyente contribuyente;
    @Column(name = "cliente_nombre", nullable = false, length = 250) private String clienteNombre;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "id_tarifa", nullable = false) private Tarifa tarifa;
    @Column(name = "tipo_entrada", nullable = false, length = 20) private String tipoEntrada;
    @Column(name = "fecha_inicio") private LocalDate fechaInicio;
    @Column(name = "fecha_fin") private LocalDate fechaFin;
    @Column(name = "fecha_sesion") private LocalDate fechaSesion;
    @Column(name = "cantidad", nullable = false, precision = 10, scale = 2) private BigDecimal cantidad;
    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2) private BigDecimal precioUnitario;
    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2) private BigDecimal subtotal;
    @PrePersist public void prePersist() { if (uuid == null) uuid = UUID.randomUUID().toString(); if (fechaCreacion == null) fechaCreacion = LocalDateTime.now(); }
}
