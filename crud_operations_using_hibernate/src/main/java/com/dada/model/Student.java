package com.dada.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "student_table")  // * Table Can be created from the app from here itself, No need to create it manually from the Database, If we dont write table annotation then by default class name is considered as Table Name
public class Student {
  @Id   // * This Annotation is used to specify that id is Primary Key now, We can also add one more Annotation as Column and specify column name, But if we don't give any column name then by default variable name is considered as column name, here id will be the column name (Similar Analogy to the @Table Annotation)
  @Column(name = "Id")
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "Name")
  private String  name;

  @Column(name = "City")
  @Transient    // * Transient Annotation is used to uncheck the entity value, Hence now city is not part of the table
  private String  city;
  
  // * Constructors -> Zero Parameterized Construtor is Mandatory
  public Student() {
  }

  // * Dont Include id in Parameterized Constructor here, As it is Primary Key And we did the AutoIncreament Generate Identity Annotation to it
  public Student(String name, String city) {
    this.name = name;
    this.city = city;
  }

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getCity() {
    return city;
  }

  public void setCity(String city) {
    this.city = city;
  }

  @Override
  public String toString() {
    return "Student [id=" + id + ", name=" + name + ", city=" + city + "]";
  }
  
}

