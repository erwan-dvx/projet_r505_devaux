package com.example.demo.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.model.Game;
import com.example.demo.service.GameService;

@RestController 
@RequestMapping("/games")
public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping
    public List<Game> getAllGames() {
        return gameService.findAll();
    }

    @GetMapping("/{id}")
    public Game getGameById(@PathVariable Long id) {
        return gameService.findById(id);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @PostMapping 
    public ResponseEntity<Game> createGame(@RequestBody Game game) {
        Game saved = gameService.create(game);
        URI location = URI.create("/games/" + saved.getId());
        return ResponseEntity.created(location).body(saved);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @PutMapping("/{id}")
    public Game updateGame(@PathVariable Long id, @RequestBody Game updated) {
        return gameService.update(id, updated);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @PatchMapping("/{id}/sheet/validate")
    public Game validateSheet(@PathVariable Long id) {
        return gameService.validateSheet(id);
    }

    @PreAuthorize("hasAnyRole('COACH', 'ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGame(@PathVariable Long id) {
        gameService.delete(id);
    }
}
