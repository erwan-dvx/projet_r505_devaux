package com.example.demo.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.GameStatistics;
import com.example.demo.dto.PlayerStatistics;
import com.example.demo.exception.PlayerNotFoundException;
import com.example.demo.model.Game;
import com.example.demo.model.Participation;
import com.example.demo.model.Player;
import com.example.demo.repository.GameRepository;
import com.example.demo.repository.ParticipationRepository;
import com.example.demo.repository.PlayerRepository;

@Service
@Transactional(readOnly = true)
public class StatisticsService {

    private final PlayerRepository playerRepository;
    private final ParticipationRepository participationRepository;
    private final GameRepository gameRepository;

    public StatisticsService(
        PlayerRepository playerRepository,
        ParticipationRepository participationRepository,
        GameRepository gameRepository) {

        this.playerRepository = playerRepository;
        this.participationRepository = participationRepository;
        this.gameRepository = gameRepository;
    }

    public PlayerStatistics getPlayerStatistics(Long playerId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new PlayerNotFoundException(playerId));
        List<Game> completedGames = getCompletedGames();
        Set<Long> completedGameIds = completedGames.stream()
            .map(Game::getId)
            .collect(Collectors.toSet());
        List<Participation> participations = participationRepository.findByPlayerId(playerId).stream()
            .filter(participation -> completedGameIds.contains(participation.getGame().getId()))
            .toList();

        int starters = (int) participations.stream()
            .filter(participation -> participation.getNumberJersey() >= 1
                && participation.getNumberJersey() <= 15)
            .count();
        int substitutes = (int) participations.stream()
                .filter(participation -> participation.getNumberJersey() >= 16
                        && participation.getNumberJersey() <= 23)
                .count();
        Double averageRatings = participations.stream()
                .map(Participation::getNote)
                .filter(note -> note != null)
                .mapToInt(Integer::intValue)
                .average()
                .stream()
                .boxed()
                .findFirst()
                .map(value -> Math.round(value * 100.0) / 100.0)
                .orElse(null);

        String preferredPosition = participations.stream()
                .filter(participation -> participation.getNumberJersey() >= 1
                        && participation.getNumberJersey() <= 15)
                .collect(Collectors.groupingBy(
                        participation -> participation.getNamePosition().getLabel(),
                        Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Non défini");

        long wins = participations.stream()
                .filter(participation -> hasWon(participation.getGame()))
                .count();
        double winPercentage = participations.isEmpty()
                ? 0
                : Math.round((wins * 100.0 / participations.size()) * 100.0) / 100.0;

        return new PlayerStatistics(
                player.getStatut() == null ? null : player.getStatut().getLabel(),
                preferredPosition,
                starters,
                substitutes,
                averageRatings,
                winPercentage,
                getConsecutiveSelections(playerId, completedGames),
                participations.size());
    }

    public GameStatistics getGameStatistics() {
        List<Game> completedGames = getCompletedGames();
        int won = (int) completedGames.stream().filter(this::hasWon).count();
        int lost = (int) completedGames.stream().filter(this::hasLost).count();
        int draw = completedGames.size() - won - lost;
        int total = completedGames.size();

        return new GameStatistics(
                total,
                won,
                draw,
                lost,
                percentage(won, total),
                percentage(draw, total),
                percentage(lost, total));
    }

    private List<Game> getCompletedGames() {
        LocalDateTime now = LocalDateTime.now();
        return gameRepository.findAll().stream()
                .filter(game -> game.getDate() != null
                    && !game.getDate().isAfter(now)
                    && game.getScoreHome() != null
                    && game.getScoreOutside() != null)
                .sorted(Comparator.comparing(Game::getDate).reversed())
                .toList();
    }

    private int getConsecutiveSelections(Long playerId, List<Game> completedGames) {
        Set<Long> selectedGameIds = participationRepository.findByPlayerId(playerId).stream()
            .map(participation -> participation.getGame().getId())
            .collect(Collectors.toSet());
        int consecutive = 0;
        for (Game game : completedGames) {
            if (!selectedGameIds.contains(game.getId())) {
                break;
            }
            consecutive++;
        }
        return consecutive;
    }

    private boolean hasWon(Game game) {
        return game.getAtHome()
            ? game.getScoreHome() > game.getScoreOutside()
            : game.getScoreOutside() > game.getScoreHome();
    }

    private boolean hasLost(Game game) {
        return game.getAtHome()
            ? game.getScoreHome() < game.getScoreOutside()
            : game.getScoreOutside() < game.getScoreHome();
    }

    private double percentage(int value, int total) {
        return total == 0 ? 0 : Math.round(value * 1000.0 / total) / 10.0;
    }
}
