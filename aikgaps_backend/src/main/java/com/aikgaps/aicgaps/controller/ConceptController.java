package com.aikgaps.aicgaps.controller;

import com.aikgaps.aicgaps.model.CardDataDto;
import com.aikgaps.aicgaps.model.Concept;
import com.aikgaps.aicgaps.model.User;
import com.aikgaps.aicgaps.repository.ConceptRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/concepts")
public class ConceptController {

    private final ConceptRepository conceptRepository;

    public ConceptController(ConceptRepository conceptRepository) {
        this.conceptRepository = conceptRepository;
    }

    @GetMapping
    public ResponseEntity<?> getActiveConcepts(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }

        List<Concept> activeConcepts = conceptRepository.findByUserAndStatus(user, Concept.ConceptStatus.ACTIVE);
        return ResponseEntity.ok(toResponse(activeConcepts));
    }

    @GetMapping("/archived")
    public ResponseEntity<?> getArchivedConcepts(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }

        List<Concept> archivedConcepts = conceptRepository.findByUserAndStatus(user, Concept.ConceptStatus.UNDERSTOOD);
        return ResponseEntity.ok(toResponse(archivedConcepts));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getConcept(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal User user
    ) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }

        Concept concept = conceptRepository.findByIdAndUser(id, user).orElse(null);
        if (concept == null) {
            if (conceptRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
            }
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(toResponse(concept));
    }

    @PatchMapping("/{id}/understand")
    public ResponseEntity<?> markAsUnderstood(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal User user
    ) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }

        Concept concept = conceptRepository.findByIdAndUser(id, user).orElse(null);
        if (concept == null) {
            if (conceptRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
            }
            return ResponseEntity.notFound().build();
        }

        concept.setStatus(Concept.ConceptStatus.UNDERSTOOD);
        conceptRepository.save(concept);

        return ResponseEntity.ok(Map.of(
                "conceptId", concept.getId().toString(),
                "status", concept.getStatus().name()
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteConcept(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal User user
    ) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }

        Concept concept = conceptRepository.findByIdAndUser(id, user).orElse(null);
        if (concept == null) {
            if (conceptRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
            }
            return ResponseEntity.notFound().build();
        }

        conceptRepository.delete(concept);
        return ResponseEntity.noContent().build();
    }

    private List<ConceptResponse> toResponse(List<Concept> concepts) {
        return concepts.stream().map(this::toResponse).toList();
    }

    private ConceptResponse toResponse(Concept concept) {
        return new ConceptResponse(
                concept.getId(),
                concept.getTopic(),
                concept.getPriority().name(),
                concept.getStatus().name(),
                concept.getContextNotes(),
                concept.getCardData()
        );
    }

    private record ConceptResponse(
            UUID id,
            String topic,
            String priority,
            String status,
            String contextNotes,
            CardDataDto cardData
    ) {}
}
