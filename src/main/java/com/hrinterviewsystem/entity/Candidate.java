package com.hrinterviewsystem.entity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.*;
@Entity @Table(name="candidates") public class Candidate extends BaseEntity {
 @JdbcTypeCode(SqlTypes.CHAR) @Column(name="user_id",nullable=false,length=24,columnDefinition="CHAR(24)") public String userId;
 @Column(nullable=false) public String name; @Column(nullable=false) public String email;
 public String phone; public String location; @Column(columnDefinition="TEXT") public String avatar;
 public String status; public Double rating; @Column(name="applied_date") public String appliedDate;
 public String experience; @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition="JSON") public List<String> skills=new ArrayList<>(); public String department;
}
