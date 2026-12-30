package com.hrinterviewsystem.entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
@Entity @Table(name="assigned_interviewers") public class AssignedInterviewer extends BaseEntity {
 @Column(nullable=false) public String name; @Column(nullable=false,columnDefinition="TEXT") public String avatar;
 @JdbcTypeCode(SqlTypes.CHAR) @Column(name="user_id",nullable=false,length=24,columnDefinition="CHAR(24)") public String userId;
}
