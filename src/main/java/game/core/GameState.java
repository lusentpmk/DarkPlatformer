package game.core;

import game.entities.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class GameState implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum MatchStatus { WAITING, RUNNING, GAME_OVER }
    public MatchStatus status    = MatchStatus.WAITING;
    public String      difficulty = "Easy";
    public long        matchTimeMs = 0;

    public List<Player>      players     = new ArrayList<>();
    public List<Enemy>       enemies     = new ArrayList<>();
    public List<Platform>    platforms   = new ArrayList<>();
    public List<Collectible> collectibles = new ArrayList<>();
    public List<Hazard>      hazards     = new ArrayList<>();
    public List<Projectile>  projectiles = new ArrayList<>();

    public float cameraX = 0;

    public List<Player> finalRanking = new ArrayList<>();

    public int connectedPlayers = 0;
    public int maxPlayers       = 4;

    public boolean allPlayersDead() {
        if (players.isEmpty()) return false;
        return players.stream().noneMatch(p -> p.alive);
    }

    public boolean allPlayersFinished() {
        if (players.isEmpty()) return false;
        return players.stream().allMatch(p -> p.finished);
    }

    public Player getPlayerById(int id) {
        return players.stream().filter(p -> p.id == id).findFirst().orElse(null);
    }

    public Player nearestLivingPlayer(float x, float y) {
        Player nearest = null;
        float  minDist = Float.MAX_VALUE;
        for (Player p : players) {
            if (!p.alive) continue;
            float dist = (float) Math.hypot(p.getCenterX() - x, p.getCenterY() - y);
            if (dist < minDist) { minDist = dist; nearest = p; }
        }
        return nearest;
    }

    public Player nearestLivingPlayerWithinRange(float x, float y, float maxRange) {
        Player nearest = null;
        float  minDist = Float.MAX_VALUE;
        for (Player p : players) {
            if (!p.alive) continue;
            float dist = (float) Math.hypot(p.getCenterX() - x, p.getCenterY() - y);
            if (dist <= maxRange && dist < minDist) {
                minDist = dist;
                nearest = p;
            }
        }
        return nearest;
    }
}
