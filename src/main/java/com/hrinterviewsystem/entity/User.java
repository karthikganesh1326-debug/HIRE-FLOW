package com.hrinterviewsystem.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
@Entity @Table(name="users") public class User extends BaseEntity {
 @Column(nullable=false) public String name;
 @Column(nullable=false, unique=true) public String email;
 @Column(nullable=false) public String password;
 @Column(columnDefinition="TEXT") public String avatar="";
 @JsonProperty("createdAt") public Instant getCreatedAtJson(){return createdAt;}
}
