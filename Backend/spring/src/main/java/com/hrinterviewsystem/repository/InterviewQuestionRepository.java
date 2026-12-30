package com.hrinterviewsystem.repository;
import com.hrinterviewsystem.entity.InterviewQuestion; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface InterviewQuestionRepository extends JpaRepository<InterviewQuestion,String>{ List<InterviewQuestion> findByInterviewIdOrderByOrderAsc(String interviewId); }
