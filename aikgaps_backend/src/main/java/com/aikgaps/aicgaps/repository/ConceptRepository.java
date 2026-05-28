package com.aikgaps.aicgaps.repository;

import com.aikgaps.aicgaps.model.Concept;
import com.aikgaps.aicgaps.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConceptRepository extends JpaRepository<Concept, UUID> {
    @Query("SELECT c FROM Concept c JOIN c.job j JOIN j.upload u WHERE u.user = :user AND c.status = :status")
    List<Concept> findByUserAndStatus(@Param("user") User user, @Param("status") Concept.ConceptStatus status);

    @Query("SELECT c FROM Concept c JOIN c.job j JOIN j.upload u WHERE c.id = :id AND u.user = :user")
    Optional<Concept> findByIdAndUser(@Param("id") UUID id, @Param("user") User user);
}
