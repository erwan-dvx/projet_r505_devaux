package com.example.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.exception.GameNotFoundException;
import com.example.demo.exception.ParticipationConflictException;
import com.example.demo.model.Game;
import com.example.demo.model.Participation;
import com.example.demo.model.Statut;
import com.example.demo.repository.GameRepository;
import com.example.demo.repository.ParticipationRepository;

@Service
@Transactional
public class GameService {

    private final GameRepository gameRepository;
    private final ParticipationRepository participationRepository;

    public GameService(GameRepository gameRepository, ParticipationRepository participationRepository) {
        this.gameRepository = gameRepository;
        this.participationRepository = participationRepository;
    }

    @Transactional(readOnly = true)
    public List<Game> findAll() {
        return gameRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Game findById(Long id) {
        return gameRepository.findById(id)
                .orElseThrow(() -> new GameNotFoundException(id));
    }

    public Game create(Game game) {
        game.setSheetValidated(false);
        return gameRepository.save(game);
    }

    public Game validateSheet(Long gameId) {
        Game game = findById(gameId);
        List<Participation> participations = participationRepository.findByGameId(gameId);
        for (int jerseyNumber = 1; jerseyNumber <= 15; jerseyNumber++) {
            int requiredNumber = jerseyNumber;
            boolean filled = participations.stream().anyMatch(participation ->
                    participation.getNumberJersey() == requiredNumber
                            && participation.getPlayer() != null
                            && participation.getPlayer().getStatut() == Statut.AVAILABLE);
            if (!filled) {
                throw new ParticipationConflictException(
                        "The 15 starting positions must be assigned to available players");
            }
        }
        game.setSheetValidated(true);
        return gameRepository.save(game);
    }

    public Game update(Long id, Game updated) {
        Game game = findById(id);

        game.setDate(updated.getDate());
        game.setNameOpponent(updated.getNameOpponent());
        game.setAdress(updated.getAdress());
        game.setAtHome(updated.getAtHome());
        game.setScoreHome(updated.getScoreHome());
        game.setScoreOutside(updated.getScoreOutside());

        return gameRepository.save(game);
    }

    public void delete(Long id) {
        gameRepository.delete(findById(id));
    }
}
