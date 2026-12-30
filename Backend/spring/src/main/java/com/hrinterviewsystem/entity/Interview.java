package com.hrinterviewsystem.entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
@Entity @Table(name="interviews") public class Interview extends BaseEntity {
 @JdbcTypeCode(SqlTypes.CHAR) @Column(name="candidate_id",nullable=false,length=24,columnDefinition="CHAR(24)") public String candidateId;
 @Column(nullable=false) public String interviewer; @Column(nullable=false) public String position; @Column(nullable=false) public String department;
 @Column(name="interview_date",nullable=false) public String date; @Column(name="interview_time",nullable=false) public String time;
 @Column(nullable=false) public String duration; @Column(nullable=false) public String stage; @JdbcTypeCode(SqlTypes.CHAR) @Column(name="user_id",nullable=false,length=24,columnDefinition="CHAR(24)") public String userId;
}
