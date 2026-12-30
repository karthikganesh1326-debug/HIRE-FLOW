package com.hrinterviewsystem.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity @Table(name="notifications") public class Notification extends BaseEntity {
 @Column(nullable=false) public String title; @Column(nullable=false,columnDefinition="TEXT") public String message;
 @Column(nullable=false) public String type="general"; @Column(name="is_read",nullable=false) public Boolean read=false;
 @JdbcTypeCode(SqlTypes.CHAR) @Column(name="user_id",length=24,columnDefinition="CHAR(24)") public String userId; @JdbcTypeCode(SqlTypes.CHAR) @Column(name="related_id",length=24,columnDefinition="CHAR(24)") public String relatedId;
 public String icon; @Column(nullable=false) public String priority="medium";
 @JsonProperty("createdAt") public Instant getCreatedAtJson(){return createdAt;} @JsonProperty("updatedAt") public Instant getUpdatedAtJson(){return updatedAt;}
}
