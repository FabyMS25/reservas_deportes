package com.gamq.deportes.security;

import com.gamq.deportes.model.EncargadoComplejo;
import com.gamq.deportes.model.ReservaBorderoux;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Subquery;

/** Apply ownership before both LIMIT/OFFSET and the count query. */
@Component
public class ReservationListScope {
    private final PermissionAuthorizationService permissions;

    public ReservationListScope(PermissionAuthorizationService permissions) {
        this.permissions = permissions;
    }

    public <T> Specification<T> children() {
        DeportesPrincipal principal = permissions.principal();
        boolean staff = permissions.staff();
        boolean admin = permissions.admin();
        return (root, query, cb) -> {
            if (principal == null) return cb.disjunction();
            if (admin) return cb.conjunction();
            var reservation = root.join("reserva");
            if (staff) {
                var assignments = query.subquery(String.class);
                var assignment = assignments.from(EncargadoComplejo.class);
                assignments.select(assignment.get("complejo").get("uuid"))
                        .where(cb.equal(assignment.get("userUuid"), principal.getSubject()),
                                cb.isTrue(assignment.get("activo")));
                return reservation.get("campoDeportivo").get("complejo").get("uuid").in(assignments);
            }
                return cb.equal(reservation.join("contribuyente", JoinType.LEFT).get("uuid"), principal.getSubject());
        };
    }

    /** Scope for monthly school rows. A contributor can see reservations registered
     * for them, enrollments they sponsor, or schools they represent. This scope is
     * applied to both the page content and Spring Data's count query. */
    public Specification<com.gamq.deportes.model.ReservaPeriodo> periodos() {
        DeportesPrincipal principal = permissions.principal();
        boolean staff = permissions.staff();
        boolean admin = permissions.admin();
        return (root, query, cb) -> {
            if (principal == null) return cb.disjunction();
            if (admin) return cb.conjunction();
            var reservation = root.join("reserva");
            if (staff) {
                Subquery<String> assignments = query.subquery(String.class);
                var assignment = assignments.from(EncargadoComplejo.class);
                assignments.select(assignment.get("complejo").get("uuid"))
                        .where(cb.equal(assignment.get("userUuid"), principal.getSubject()),
                                cb.isTrue(assignment.get("activo")));
                return reservation.get("campoDeportivo").get("complejo").get("uuid").in(assignments);
            }
            Subquery<Long> representative = query.subquery(Long.class);
            var link = representative.from(com.gamq.deportes.model.OrganizacionRepresentante.class);
            representative.select(link.get("id").get("idOrganizacion"))
                    .where(cb.equal(link.get("contribuyente").get("uuid"), principal.getSubject()),
                            cb.equal(link.get("organizacion"), reservation.get("organizacion")));
            return cb.or(
                    cb.equal(reservation.join("contribuyente", JoinType.LEFT).get("uuid"), principal.getSubject()),
                    cb.equal(root.join("estudianteEscuela", JoinType.LEFT)
                            .join("contribuyenteDto", JoinType.LEFT).get("uuid"), principal.getSubject()),
                    cb.exists(representative)
            );
        };
    }

    /** Scope for the root Reserva list; applied before both page content and count. */
    public Specification<com.gamq.deportes.model.Reserva> reservations() {
        DeportesPrincipal principal = permissions.principal();
        boolean staff = permissions.staff();
        boolean admin = permissions.admin();
        return (root, query, cb) -> {
            if (principal == null) return cb.disjunction();
            if (admin) return cb.conjunction();
            if (staff) {
                Subquery<String> assignments = query.subquery(String.class);
                var assignment = assignments.from(EncargadoComplejo.class);
                assignments.select(assignment.get("complejo").get("uuid"))
                        .where(cb.equal(assignment.get("userUuid"), principal.getSubject()),
                                cb.isTrue(assignment.get("activo")));
                // Borderoux liquidations have no field: every staff member with the
                // module permission can see them, independently of their complexes.
                Subquery<Long> punctualResagadaDetails = query.subquery(Long.class);
                var detail = punctualResagadaDetails.from(ReservaBorderoux.class);
                punctualResagadaDetails.select(detail.get("idReservaBorderoux"))
                        .where(cb.equal(detail.get("reserva"), root),
                                detail.get("complejoDeportivo").get("uuid").in(assignments));
                return cb.or(
                        cb.and(cb.equal(root.get("tipoReserva"), "borderoux"),
                                cb.isNull(root.get("campoDeportivo"))),
                        cb.and(cb.equal(root.get("tipoReserva"), "puntual_resagada"),
                                cb.exists(punctualResagadaDetails)),
                        root.get("campoDeportivo").get("complejo").get("uuid").in(assignments)
                );
            }
            Subquery<Long> representative = query.subquery(Long.class);
            var link = representative.from(com.gamq.deportes.model.OrganizacionRepresentante.class);
            representative.select(link.get("id").get("idOrganizacion"))
                    .where(cb.equal(link.get("contribuyente").get("uuid"), principal.getSubject()),
                            cb.equal(link.get("organizacion"), root.get("organizacion")));
            return cb.or(
                    cb.equal(root.join("contribuyente", JoinType.LEFT).get("uuid"), principal.getSubject()),
                    cb.exists(representative)
            );
        };
    }

    /** Additional school base reservations visible to an authorized tutor. */
    public Specification<com.gamq.deportes.model.Reserva> basesForTutor(String schoolUuid) {
        DeportesPrincipal principal = permissions.principal();
        boolean allowed = principal != null && !permissions.staff()
                && permissions.has("/reservations/schools", "CREAR");
        return (root, query, cb) -> {
            if (!allowed) return cb.disjunction();
            Subquery<Long> enrollment = query.subquery(Long.class);
            var student = enrollment.from(com.gamq.deportes.model.EstudianteEscuela.class);
            enrollment.select(student.get("idEstudiante"))
                    .where(cb.isTrue(student.get("activo")),
                            cb.isNull(student.get("fechaBaja")),
                            cb.equal(student.get("contribuyenteDto").get("uuid"), principal.getSubject()),
                            cb.equal(student.get("organizacionDto").get("uuid"), schoolUuid));
            return cb.and(cb.equal(root.get("tipoReserva"), "recurrente"),
                    cb.equal(root.get("organizacion").get("uuid"), schoolUuid), cb.exists(enrollment));
        };
    }

    /** Scope for the grouped monthly reservation list, including enrollment sponsors. */
    public Specification<com.gamq.deportes.model.Reserva> periodReservations() {
        DeportesPrincipal principal = permissions.principal();
        boolean staff = permissions.staff();
        boolean admin = permissions.admin();
        return (root, query, cb) -> {
            if (principal == null) return cb.disjunction();
            var monthlyReservation = cb.equal(root.get("tipoReserva"), "periodo");
            if (admin) return monthlyReservation;
            if (staff) {
                Subquery<String> assignments = query.subquery(String.class);
                var assignment = assignments.from(EncargadoComplejo.class);
                assignments.select(assignment.get("complejo").get("uuid"))
                        .where(cb.equal(assignment.get("userUuid"), principal.getSubject()),
                                cb.isTrue(assignment.get("activo")));
                return cb.and(monthlyReservation,
                        root.get("campoDeportivo").get("complejo").get("uuid").in(assignments));
            }

            Subquery<Long> representative = query.subquery(Long.class);
            var link = representative.from(com.gamq.deportes.model.OrganizacionRepresentante.class);
            representative.select(link.get("id").get("idOrganizacion"))
                    .where(cb.equal(link.get("contribuyente").get("uuid"), principal.getSubject()),
                            cb.equal(link.get("organizacion"), root.get("organizacion")));

            Subquery<Long> sponsoredEnrollment = query.subquery(Long.class);
            var period = sponsoredEnrollment.from(com.gamq.deportes.model.ReservaPeriodo.class);
            var enrollment = period.join("estudianteEscuela", JoinType.LEFT);
            sponsoredEnrollment.select(period.get("idReservaPeriodo"))
                    .where(cb.equal(period.get("reserva"), root),
                            cb.equal(enrollment.join("contribuyenteDto", JoinType.LEFT)
                                    .get("uuid"), principal.getSubject()));

            return cb.and(monthlyReservation, cb.or(
                    cb.equal(root.join("contribuyente", JoinType.LEFT).get("uuid"), principal.getSubject()),
                    cb.exists(representative),
                    cb.exists(sponsoredEnrollment)
            ));
        };
    }
}
