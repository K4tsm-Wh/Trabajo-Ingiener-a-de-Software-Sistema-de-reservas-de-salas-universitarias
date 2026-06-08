package com.universidad.reservas.repository;

import com.universidad.reservas.model.EstadoReserva;
import com.universidad.reservas.model.Reserva;
import com.universidad.reservas.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class ReservaRepositoryImpl implements ReservaRepository {

    @Override
    public Reserva save(Reserva reserva) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            if (reserva.getId() == null) {
                session.persist(reserva);
            } else {
                reserva = session.merge(reserva);
            }
            transaction.commit();
            return reserva;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            throw new RuntimeException("Error persisting Reserva", e);
        }
    }

    @Override
    public Optional<Reserva> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Reserva reserva = session.get(Reserva.class, id);
            return Optional.ofNullable(reserva);
        } catch (Exception e) {
            throw new RuntimeException("Error finding Reserva by ID", e);
        }
    }

    @Override
    public List<Reserva> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Reserva> query = session.createQuery("FROM Reserva", Reserva.class);
            return query.list();
        } catch (Exception e) {
            throw new RuntimeException("Error listing Reservas", e);
        }
    }

    @Override
    public List<Reserva> findByFilters(Long salaId, LocalDate fecha, EstadoReserva estado) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            StringBuilder jpql = new StringBuilder("SELECT r FROM Reserva r WHERE 1=1");
            if (salaId != null) {
                jpql.append(" AND r.sala.id = :salaId");
            }
            if (fecha != null) {
                jpql.append(" AND r.fecha = :fecha");
            }
            if (estado != null) {
                jpql.append(" AND r.estado = :estado");
            }

            Query<Reserva> query = session.createQuery(jpql.toString(), Reserva.class);
            if (salaId != null) {
                query.setParameter("salaId", salaId);
            }
            if (fecha != null) {
                query.setParameter("fecha", fecha);
            }
            if (estado != null) {
                query.setParameter("estado", estado);
            }
            return query.list();
        } catch (Exception e) {
            throw new RuntimeException("Error filtering Reservas", e);
        }
    }

    @Override
    public List<Reserva> findOverlappingReservations(Long salaId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            // Un solapamiento ocurre si:
            // 1. Es de la misma sala y fecha
            // 2. Está activa (PENDIENTE o APROBADA)
            // 3. Su horaInicio es estrictamente menor a horaFin de la nueva reserva
            // 4. Su horaFin es estrictamente mayor a horaInicio de la nueva reserva
            String jpql = "SELECT r FROM Reserva r WHERE r.sala.id = :salaId AND r.fecha = :fecha " +
                          "AND r.estado IN (com.universidad.reservas.model.EstadoReserva.PENDIENTE, com.universidad.reservas.model.EstadoReserva.APROBADA) " +
                          "AND r.horaInicio < :horaFin AND r.horaFin > :horaInicio";
            Query<Reserva> query = session.createQuery(jpql, Reserva.class);
            query.setParameter("salaId", salaId);
            query.setParameter("fecha", fecha);
            query.setParameter("horaInicio", horaInicio);
            query.setParameter("horaFin", horaFin);
            return query.list();
        } catch (Exception e) {
            throw new RuntimeException("Error searching overlapping Reservas", e);
        }
    }
}
