package com.example.demo.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.model.Participation;
import com.example.demo.model.Position;
import com.example.demo.service.ParticipationService;

@RestController
@RequestMapping("/participation")
public class ParticipationController {

    private final ParticipationService participationService;

    public ParticipationController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    @GetMapping("/{id}")
    public Participation getParticipation(@PathVariable Long id) {
        return participationService.findById(id);
    }

    @GetMapping("/games/{gameId}")
    public List<Participation> getParticipationsByGame(@PathVariable Long gameId) {
        return participationService.findByGameId(gameId);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @PostMapping
    public ResponseEntity<Participation> createParticipation(@RequestBody ParticipationRequest request) {
        if (request == null || request.gameId() == null || request.namePosition() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "gameId and namePosition are required");
        }

        Participation saved = participationService.create(
                request.gameId(),
                request.namePosition(),
                request.playerId());
        URI location = URI.create("/participation/" + saved.getId());
        return ResponseEntity.created(location).body(saved);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @PatchMapping("/{id}/player")
    public Participation assignPlayer(
            @PathVariable Long id,
            @RequestBody PlayerRequest request) {
        if (request == null || request.playerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "playerId is required");
        }
        return participationService.assignPlayer(id, request.playerId());
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @DeleteMapping("/{id}/player")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePlayer(@PathVariable Long id) {
        participationService.removePlayer(id);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @PatchMapping("/{id}/note")
    public Participation updateNote(
            @PathVariable Long id,
            @RequestBody NoteRequest request) {
        if (request == null || request.note() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "note is required");
        }
        return participationService.updateNote(id, request.note());
    }

    public record PlayerRequest(Long playerId) {
    }

    public record NoteRequest(Integer note) {
    }

    public record ParticipationRequest(Long gameId, Position namePosition, Long playerId) {
    }
}