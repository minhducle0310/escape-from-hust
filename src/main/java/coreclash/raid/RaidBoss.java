package coreclash.raid;

import coreclash.combat.Attack;
import coreclash.combat.Player;
import coreclash.combat.Projectile;
import coreclash.game.Arena;

public abstract class RaidBoss {
    public record Zone(int x, int y, int width, int height) {
        boolean contains(Player player) {
            return player.x() >= x && player.x() <= x + width
                && player.y() >= y && player.y() <= y + height;
        }
    }

    public abstract String name();
    public abstract int health();
    public abstract int maxHealth();
    public abstract int phase();
    public abstract boolean exposed();
    public abstract String status();
    public abstract void takeHit(Attack attack);
    public abstract boolean hitBy(Projectile shot);
    public abstract void update(double seconds, Player blue, Player red, Arena arena);
    public abstract void updateEffects(double seconds);
    public abstract double shutdownProgress();
}
