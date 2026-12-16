package com.procureflow.org.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "departments")
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 25)
    private String code;
    @Column(nullable = false, length = 150)
    private String name;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false,updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at",nullable = false)
    private  Instant updatedAt;

    public  Department(){}

    public Long getId(){
        return id;
    }
    public String getCode(){
        return  code;
    }
    public void setCode(String code){
        this.code = code;
    }
    public  String getName(){
        return name;
    }
    public void setName(String name){
        this.name = name;
    }
    public Instant getCreatedAt(){
        return createdAt;
    }
    public  Instant getUpdatedAt(){
        return  updatedAt;
    }
}
