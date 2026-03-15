package com.dada.app;

import java.util.Objects;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

import com.dada.model.Student;

@SuppressWarnings("unused")
public class HibernateUtil {

  private static StandardServiceRegistry registry;
  private static SessionFactory sessionFactory;

  public static SessionFactory getSessionFactory() {
    if (sessionFactory == null) {
      try {
        registry = new StandardServiceRegistryBuilder().configure().build();  // reads hibernate.cfg.xml
        MetadataSources sources = new MetadataSources(registry).addAnnotatedClass(Student.class); // By this we can remove the mapping xml code from hibernate.cfg.xml -> This allows us to input the class manually this way from the Java code
        Metadata metadata = sources.buildMetadata();
        sessionFactory = metadata.buildSessionFactory();
      } catch (Exception e) {
        System.out.println("SessionFactory creation failed!");
        e.printStackTrace();
        if (registry != null) {
          StandardServiceRegistryBuilder.destroy(registry);
        }
      }
    }
    return sessionFactory;
  }

  public static void shutdown() {
    if (sessionFactory != null) {
      sessionFactory.close();
      sessionFactory = null;
    }
    if (registry != null) {
      StandardServiceRegistryBuilder.destroy(registry);
      registry = null;
    }
  }
}

