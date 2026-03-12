package com.java.EgitimPlatformu.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "rol")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Rol {
    
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "rol_id")
    private Integer rolId;
    
    @Column(name = "rol_adi", nullable = false, unique = true, length = 50)
    private String rolAdi;
    
    @OneToMany(mappedBy = "rol")
    private List<User> users;
}
