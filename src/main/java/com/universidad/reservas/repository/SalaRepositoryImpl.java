package com.universidad.reservas.repository;

import com.universidad.reservas.model.Sala;
import com.universidad.reservas.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import java.util.List;
import java.util.Optional;

public class SalaRepositoryImpl implements SalaRepository {

    @Override
    public Sala save(Sala sala) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            if (sala.getId() == null) {
                session.persist(sala);
            } else {
                sala = session.merge(sala);
            }
            transaction.commit();
            return sala;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            throw new RuntimeException("Error persisting Sala", e);
        }
    }

    @Override
    public Optional<Sala> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Sala sala = session.get(Sala.class, id);
            return Optional.ofNullable(sala);
        } catch (Exception e) {
            throw new RuntimeException("Error finding Sala by ID", e);
        }
    }

    @Override
    public List<Sala> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Sala> query = session.createQuery("FROM Sala", Sala.class);
            return query.list();
        } catch (Exception e) {
            throw new RuntimeException("Error listing Salas", e);
        }
    }
}
