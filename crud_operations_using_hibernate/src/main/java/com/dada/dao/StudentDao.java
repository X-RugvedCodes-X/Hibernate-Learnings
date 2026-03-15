package com.dada.dao;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.dada.app.HibernateUtil;
import com.dada.model.Student;

public class StudentDao {
  public Student findStudentById(Integer id) {
    Transaction tx = null;
    Student student = null;
    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
      tx = session.beginTransaction();
      student = session.find(Student.class, id);
      tx.commit();
      return student;
    } catch (Exception e) {
      if (tx != null && tx.isActive()) {
        tx.rollback();
      }
      e.printStackTrace();
      return null;
    }
  }

  public void updateStudent() {
    Transaction tx = null;
    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
      tx = session.beginTransaction();

      // * First Check whether Student Exists or not
      Student student = session.find(Student.class, 1);
      if (student != null && student.getId() == 1) {
        student.setName("Rugved Hemant Raorane");
        student.setCity("Pune");
      }
      tx.commit();
    } catch (Exception e) {
      if (tx != null && tx.isActive()) {
        tx.rollback();
      }
      e.printStackTrace();
      System.out.println("Failed to Update Student Details ....");
    }
  }

  public void deleteStudent(Student student) {
    Transaction tx = null;
    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
      tx = session.beginTransaction();
      // * Checking Whether Student Exists or not
      if (student != null) {
        session.remove(student);
      }
      // * Don't forget to commit
      tx.commit();
    } catch (Exception e) {
      if (tx != null && tx.isActive()) {
        tx.rollback();
      }
      e.printStackTrace();
    }
  }
}
