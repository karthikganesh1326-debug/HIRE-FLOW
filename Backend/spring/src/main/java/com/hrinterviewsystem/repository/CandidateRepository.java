package com.hrinterviewsystem.repository;
import com.hrinterviewsystem.entity.Candidate; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface CandidateRepository extends JpaRepository<Candidate,String>{ List<Candidate> findByUserId(String userId); Optional<Candidate> findByIdAndUserId(String id,String userId); }
