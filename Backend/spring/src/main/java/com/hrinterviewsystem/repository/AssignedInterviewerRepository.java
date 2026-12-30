package com.hrinterviewsystem.repository;
import com.hrinterviewsystem.entity.AssignedInterviewer; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface AssignedInterviewerRepository extends JpaRepository<AssignedInterviewer,String>{ List<AssignedInterviewer> findByUserId(String userId); Optional<AssignedInterviewer> findByIdAndUserId(String id,String userId); }
