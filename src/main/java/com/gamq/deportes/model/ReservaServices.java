package com.gamq.deportes.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @Accessors(chain = true)
@Entity
@Table(name = "reservas_services", indexes = {
        @Index(name = "idx_res_services_uuid", columnList = "uuid", unique = true),
        @Index(name = "idx_res_services_reserva", columnList = "id_reserva", unique = true),
        @Index(name = "idx_res_services_dates", columnList = "fecha_inicio, fecha_fin")
})
@SQLDelete(sql = "UPDATE reservas_services SET estado = true WHERE id_reserva_services = ?")
@SQLRestriction("estado = false")
public class ReservaServices {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva_services") private Long idReservaServices;
    @Column(name = "uuid", nullable = false, unique = true, length = 50) private String uuid;
    @Column(name = "estado", nullable = false) private boolean estado;
    @Column(name = "fecha_creacion", nullable = false, updatable = false) private LocalDateTime fechaCreacion;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_reserva", nullable = false, unique = true)
    private Reserva reserva;
    @Column(name = "fecha_inicio", nullable = false) private LocalDate fechaInicio;
    @Column(name = "fecha_fin", nullable = false) private LocalDate fechaFin;
    @OneToMany(mappedBy = "reservaServices", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReservaServicesBook> bookEntries = new ArrayList<>();
    @PrePersist public void prePersist() { if (uuid == null) uuid = UUID.randomUUID().toString(); if (fechaCreacion == null) fechaCreacion = LocalDateTime.now(); }
}
