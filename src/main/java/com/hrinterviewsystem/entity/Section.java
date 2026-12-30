package com.hrinterviewsystem.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity @Table(name="sections") public class Section extends BaseEntity {
 @Column(nullable=false,length=100) public String name; @Column(length=200,nullable=false) public String details="";
 @Column(nullable=false) public Integer duration=0; @Column(name="question_count",nullable=false) public Integer questionCount=0;
 @Column(name="section_order",nullable=false) public Integer order=0; @Column(name="is_active",nullable=false) public Boolean isActive=true;
 @JdbcTypeCode(SqlTypes.CHAR) @Column(name="user_id",nullable=false,length=24,columnDefinition="CHAR(24)") public String userId;
 @JsonProperty("createdAt") public Instant getCreatedAtJson(){return createdAt;} @JsonProperty("updatedAt") public Instant getUpdatedAtJson(){return updatedAt;}
}
