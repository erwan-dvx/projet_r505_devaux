package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.exception.GameNotFoundException;
import com.example.demo.exception.ParticipationConflictException;
import com.example.demo.exception.ParticipationNotFoundException;
import com.example.demo.exception.PlayerNotFoundException;
import com.example.demo.model.Game;
import com.example.demo.model.Participation;
import com.example.demo.model.Player;
import com.example.demo.model.Position;
import com.example.demo.model.Statut;
import com.example.demo.repository.GameRepository;
import com.example.demo.repository.ParticipationRepository;
import com.example.demo.repository.PlayerRepository;

@Service
@Transactional
public class ParticipationService {

    private final ParticipationRepository participationRepository;
    private final GameRepository gameRepository;
    private final PlayerRepository playerRepository;

    public ParticipationService(
            ParticipationRepository participationRepository,
            GameRepository gameRepository,
            PlayerRepository playerRepository) {
        this.participationRepository = participationRepository;
        this.gameRepository = gameRepository;
        this.playerRepository = playerRepository;
    }

    @Transactional(readOnly = true)
    public Participation findById(Long participationId) {
        return participationRepository.findById(participationId)
                .orElseThrow(() -> new ParticipationNotFoundException(participationId));
    }

    @Transactional(readOnly = true)
    public List<Participation> findByGameId(Long gameId) {
        getGame(gameId);
        return participationRepository.findByGameId(gameId);
    }

    public Participation create(Long gameId, Position namePosition, Long playerId) {
        Game game = getGame(gameId);
        if (namePosition == null) {
            throw new ParticipationConflictException("The position is required");
        }

        ensureBeforeGame(game, "A participation cannot be created after the game");

        boolean positionAlreadyUsed = participationRepository.findByGameId(gameId).stream()
                .anyMatch(existing -> namePosition == existing.getNamePosition());
        if (positionAlreadyUsed) {
            throw new ParticipationConflictException("The position is already used for this game");
        }

        Player player = playerId == null ? null : getPlayer(playerId);
        if (player != null) {
            if (player.getStatut() != Statut.AVAILABLE) {
                throw new ParticipationConflictException("The player is not available");
            }

            boolean playerAlreadyAssigned = participationRepository.findByGameId(gameId).stream()
                    .anyMatch(existing -> player.equals(existing.getPlayer()));
            if (playerAlreadyAssigned) {
                throw new ParticipationConflictException("The player is already assigned to this game");
            }
        }

        Participation participation = new Participation(game, player, namePosition);
        game.setSheetValidated(false);
        return participationRepository.save(participation);
    }

    public Participation assignPlayer(Long participationId, Long playerId) {
        Participation participation = findById(participationId);
        Game game = getGame(participation.getGame().getId());
        Player player = getPlayer(playerId);

        ensureBeforeGame(game, "A player cannot be assigned after the game");

        if (player.getStatut() != Statut.AVAILABLE) {
            throw new ParticipationConflictException("The player is not available");
        }

        boolean alreadyAssigned = participationRepository.findByGameId(game.getId()).stream()
                .anyMatch(existing -> player.equals(existing.getPlayer())
                        && !existing.getId().equals(participation.getId()));
        if (alreadyAssigned) {
            throw new ParticipationConflictException("The player is already assigned to this game");
        }

        participation.setPlayer(player);
        game.setSheetValidated(false);
        return participationRepository.save(participation);
    }

    public Participation removePlayer(Long participationId) {
        Participation participation = findById(participationId);
        ensureBeforeGame(participation.getGame(), "A player cannot be removed after the game");

        participation.setPlayer(null);
        participation.getGame().setSheetValidated(false);
        return participationRepository.save(participation);
    }

    public Participation updateNote(Long participationId, Integer note) {
        Participation participation = findById(participationId);

        if (participation.getGame().getDate() == null
                || !LocalDateTime.now().isAfter(participation.getGame().getDate())) {
            throw new ParticipationConflictException("A participation note can only be changed after the game");
        }
        if (participation.getPlayer() == null) {
            throw new ParticipationConflictException("A participation without a player cannot have a note");
        }
        if (note == null) {
            throw new ParticipationConflictException("The note cannot be null");
        }

        participation.setNote(note);
        return participationRepository.save(participation);
    }

    private Game getGame(Long gameId) {
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));
    }

    private Player getPlayer(Long playerId) {
        return playerRepository.findById(playerId)
                .orElseThrow(() -> new PlayerNotFoundException(playerId));
    }

    private void ensureBeforeGame(Game game, String message) {
        if (game.getDate() != null && !LocalDateTime.now().isBefore(game.getDate())) {
            throw new ParticipationConflictException(message);
        }
    }
}
