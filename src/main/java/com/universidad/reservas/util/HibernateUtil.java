package com.universidad.reservas.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {
    private static SessionFactory sessionFactory;
    private static boolean useH2 = false;

    public static synchronized void setUseH2(boolean value) {
        useH2 = value;
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            try {
                Configuration configuration = new Configuration();
                configuration.configure("hibernate.cfg.xml");

                if (useH2) {
                    // Programmatic override for testing with H2 database
                    configuration.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
                    configuration.setProperty("hibernate.connection.url", "jdbc:h2:mem:reservas_db;DB_CLOSE_DELAY=-1;MODE=PostgreSQL");
                    configuration.setProperty("hibernate.connection.username", "sa");
                    configuration.setProperty("hibernate.connection.password", "");
                    configuration.setProperty("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
                    configuration.setProperty("hibernate.hbm2ddl.auto", "create-drop");
                }

                sessionFactory = configuration.buildSessionFactory();
            } catch (Throwable ex) {
                System.err.println("Initial SessionFactory creation failed." + ex);
                throw new ExceptionInInitializerError(ex);
            }
        }
        return sessionFactory;
    }

    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
