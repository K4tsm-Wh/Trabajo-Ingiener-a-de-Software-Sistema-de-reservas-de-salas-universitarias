package com.universidad.reservas.repository;

import com.universidad.reservas.model.Usuario;
import com.universidad.reservas.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import java.util.Optional;

public class UsuarioRepositoryImpl implements UsuarioRepository {

    @Override
    public Usuario save(Usuario usuario) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            if (usuario.getId() == null) {
                session.persist(usuario);
            } else {
                usuario = session.merge(usuario);
            }
            transaction.commit();
            return usuario;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            throw new RuntimeException("Error persisting Usuario", e);
        }
    }

    @Override
    public Optional<Usuario> findById(Long id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Usuario usuario = session.get(Usuario.class, id);
            return Optional.ofNullable(usuario);
        } catch (Exception e) {
            throw new RuntimeException("Error finding Usuario by ID", e);
        }
    }

    @Override
    public Optional<Usuario> findByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Usuario> query = session.createQuery("FROM Usuario WHERE email = :email", Usuario.class);
            query.setParameter("email", email);
            return query.uniqueResultOptional();
        } catch (Exception e) {
            throw new RuntimeException("Error finding Usuario by email", e);
        }
    }
}
