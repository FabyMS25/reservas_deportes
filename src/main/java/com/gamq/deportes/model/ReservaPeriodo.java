package com.gamq.deportes.model;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Entity
@Table(name = "reservas_periodo", indexes = {
        @Index(name = "idx_res_periodo_reserva", columnList = "id_reserva"),
        @Index(name = "idx_res_periodo_inscripcion", columnList = "id_inscripcion_escuela")
})
@SQLDelete(sql = "UPDATE reservas_periodo SET estado = true WHERE id_reserva_periodo = ?")
@SQLRestriction("estado = false")
public class ReservaPeriodo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva_periodo")
    private Long idReservaPeriodo;

    @Column(name = "uuid", updatable = false, unique = true, nullable = false, length = 50)
    private String uuid;

    @Column(name = "estado", columnDefinition = "BOOLEAN NOT NULL DEFAULT '0'")
    private boolean estado;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    // Period information
    @Column(name = "mes", nullable = false)
    private Integer mes; // 1-12

    @Column(name = "año", nullable = false)
    private Integer año;

    // School context
    @Column(name = "matricula", length = 50)
    private String matricula;

    @Column(name = "disciplina", length = 100)
    private String disciplina;

    @Column(name = "entrenador", length = 100)
    private String entrenador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reserva", nullable = false)
    private Reserva reserva;

    /** Operational recurrent booking which authorizes this monthly charge. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reserva_recurrente_base", nullable = false)
    private Reserva reservaRecurrenteBase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_inscripcion_escuela", nullable = false)
    private EstudianteEscuela estudianteEscuela;

    public ReservaPeriodo(String uuid) {
        this.uuid = uuid;
    }

    @PrePersist
    public void prePersist() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID().toString();
        }
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
    }
}
