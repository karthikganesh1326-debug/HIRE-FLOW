package com.hrinterviewsystem.entity;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity @Table(name="interview_questions") public class InterviewQuestion extends BaseEntity {
 @JdbcTypeCode(SqlTypes.CHAR) @Column(name="interview_id",nullable=false,length=24,columnDefinition="CHAR(24)") public String interviewId; @Column(nullable=false,columnDefinition="TEXT") public String prompt;
 @Column(nullable=false) public String competency; @Column(name="question_time",nullable=false) public String time;
 @Column(nullable=false) public String level; @Column(name="question_order",nullable=false) public Integer order=0;
 @JsonProperty("createdAt") public Instant getCreatedAtJson(){return createdAt;} @JsonProperty("updatedAt") public Instant getUpdatedAtJson(){return updatedAt;}
}
