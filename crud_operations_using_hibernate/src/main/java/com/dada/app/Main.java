package com.dada.app;

import org.hibernate.*;
import org.hibernate.boot.*;
import org.hibernate.boot.registry.*;
import org.hibernate.cfg.Configuration;

import com.dada.dao.StudentDao;
import com.dada.model.Student;

@SuppressWarnings("unused")
public class Main {
  public static void main(String[] args) {
    System.out.println("hello, world !");

    // * Best Practice to shutdown Hibernate Applications
    Runtime.getRuntime().addShutdownHook(new Thread(HibernateUtil::shutdown));
    HibernateUtil hibernateUtil = new HibernateUtil();
    try {
      StudentDao dao = new StudentDao();
      Student student = dao.findStudentById(3);
      if (student != null) {
        dao.deleteStudent(student);
      }
    } catch (Exception e) {
      e.printStackTrace();
    }

    // hibernateUtil.updateStudent();
    // hibernateUtil.deleteStudent();
    // com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
  }
}