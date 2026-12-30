package com.hrinterviewsystem.repository;
import com.hrinterviewsystem.entity.Interview; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface InterviewRepository extends JpaRepository<Interview,String>{ List<Interview> findByUserId(String userId); Optional<Interview> findByIdAndUserId(String id,String userId); }
