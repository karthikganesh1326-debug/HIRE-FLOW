package com.hrinterviewsystem.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
@MappedSuperclass public abstract class BaseEntity {
 @Id @JdbcTypeCode(SqlTypes.CHAR) @Column(length=24,columnDefinition="CHAR(24)") @JsonProperty("_id") public String id;
 @Column(name="created_at",nullable=false) @JsonIgnore public Instant createdAt;
 @Column(name="updated_at",nullable=false) @JsonIgnore public Instant updatedAt;
 @Column(name="version_key",nullable=false) @JsonProperty("__v") public Integer version=0;
 @PrePersist public void initialize(){ if(id==null) id=UUID.randomUUID().toString().replace("-","").substring(0,24); if(createdAt==null)createdAt=Instant.now(); if(updatedAt==null)updatedAt=createdAt;if(version==null)version=0; }
 @PreUpdate public void touch(){updatedAt=Instant.now();}
}
