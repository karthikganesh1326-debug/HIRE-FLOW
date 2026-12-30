package com.hrinterviewsystem.repository;
import com.hrinterviewsystem.entity.Section; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface SectionRepository extends JpaRepository<Section,String>{ List<Section> findByUserIdAndIsActiveTrueOrderByOrderAscCreatedAtAsc(String userId); Optional<Section> findByIdAndUserId(String id,String userId); }
