package com.dada.hibernate.app;

import org.hibernate.*;
import org.hibernate.boot.*;
import org.hibernate.boot.registry.*;
import org.hibernate.cfg.Configuration;

import com.dada.hibernate.model.Student;

@SuppressWarnings("unused")
public class App {
  public static void main(String[] args) {
    System.out.println("hello, world !");

    // * Sample for Working with Hibernate (Legacy API - Till Hibernate 5)
    // ^ Step 1: Configuration Object
    // Configuration configuration = new Configuration();

    // ^ Step 2: Configure hibernate.cfg.xml file to Configuration object
    // configuration.configure();

    // ^ Step 3: Create SessionFactory Object
    // SessionFactory sessionFactory = configuration.buildSessionFactory();

    // ^ Step 4: Get the Session Object from Session Factory
    // Session session = sessionFactory.openSession();

    // ^ Step 5: Begin Transaction Within Session
    // Transaction transaction = session.beginTransaction();

    // ^ Step 6: Make an Object From the Entity and add it to the Database using the
    // session
    // Student student = new Student("Rugved", "Mumbai");
    // session.persist(student);
    // * This is the only step which differentiates Hibernate and JDBC as in
    // Hibernate we can save the entire Object

    // ^ Step 7: Perform Transaction Operations
    // transaction.commit();

    // ^ Step 8: Close the sessionFactory and session Object
    // sessionFactory.close();
    // session.close();

    // * Standard Modern Approach (Hibernate 6+)
    Transaction tx = null;  
    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
      tx = session.beginTransaction();
      Student student = new Student("Dada", "Pune");
      session.persist(student);
      tx.commit();
    } catch (Exception e) {
      if (tx != null && tx.isActive()) {
        tx.rollback();
      }
      e.printStackTrace();
    } finally {
      HibernateUtil.shutdown();
    }
    com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
  }
}