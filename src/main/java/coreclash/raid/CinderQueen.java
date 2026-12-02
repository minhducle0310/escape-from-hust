package coreclash.raid;

import coreclash.combat.Attack;
import coreclash.combat.Player;
import coreclash.combat.Projectile;
import coreclash.game.Arena;

import java.util.ArrayList;
import java.util.List;

public final class CinderQueen extends RaidBoss {
    public enum Wave { STINGER, FIRESTORM, PINWHEEL, COOLING }
    public enum Kind { STING, METEOR, CINDER }

    public static final class Flame {
        final Kind kind;
        double x, y, vx, vy, age;
        final double warning;
        boolean burst;

        Flame(Kind kind, double x, double y, double vx, double vy, double warning) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.warning = warning;
        }

        public double x() { return x; }
        public double y() { return y; }
        public double age() { return age; }
        public double warning() { return warning; }
        public boolean burst() { return burst; }
        public double vx() { return vx; }
        public double vy() { return vy; }
        public Kind kind() { return kind; }

        public int radius() { return kind == Kind.METEOR ? 15 : 9; }

        boolean advance(double dt, Arena arena) {
            age += dt;
            if (burst) return age > 0.38;
            if (age < warning) return false;
            x += vx * dt;
            y += vy * dt;
            if (y >= arena.floor && vy > 0) {
                y = arena.floor;
                burst = true;
                age = 0;
            }
            return x < Arena.LEFT - 28 || x > Arena.LEFT + arena.width + 28 || y < Arena.TOP - 32;
        }

        boolean touches(Player p) {
            return !burst && age >= warning && Math.hypot(p.x() - x, p.y() - y) < radius() + 9;
        }
    }

    private static final int MAX_HP = 540;
    private final List<Flame> flames = new ArrayList<>();
    private Wave wave = Wave.STINGER;
    private int cycle, volley;
    private double clock, age, nextShot = 1.15, shutdown;
    private double x = Arena.LEFT + Arena.FOREST_WIDTH / 2.0, y = Arena.TOP + 195;
    private int facing = -1;
    private double blueGrace, redGrace, flash, lockedAim;
    private boolean aiming;
    private final int maxHealth;
    private int hp;

    public CinderQueen() { this(false); }

    public CinderQueen(boolean solo) {
        maxHealth = solo ? MAX_HP / 2 : MAX_HP;
        hp = maxHealth;
    }

    public String name() { return "Cinder Queen"; }
    public int health() { return hp; }
    public int maxHealth() { return maxHealth; }
    public int phase() { return hp * 3 > maxHealth * 2 ? 1 : hp * 3 > maxHealth ? 2 : 3; }
    public boolean exposed() { return hp > 0 && wave == Wave.COOLING; }
    public double x() { return x; }
    public double y() { return y; }
    public double clock() { return clock; }
    public int facing() { return facing; }
    public boolean flashing() { return flash > 0; }
    public List<Flame> flames() { return flames; }
    public Wave wave() { return wave; }
    public boolean aiming() { return aiming && hp > 0; }
    public double aim() { return lockedAim; }
    public double shutdownProgress() { return Math.min(1, shutdown / 0.8); }

    public String status() {
        return switch (wave) {
            case STINGER -> "Stinger fan - cross the spread";
            case FIRESTORM -> "Firestorm - leave marked lanes";
            case PINWHEEL -> "Pinwheel - slip between spokes";
            case COOLING -> "Overheated - double damage!";
        };
    }

    public void updateEffects(double seconds) {
        flash = Math.max(0, flash - seconds);
        if (hp == 0) shutdown += seconds;
    }

    public void update(double dt, Player blue, Player red, Arena arena) {
        clock += dt;
        age += dt;
        double center = Arena.LEFT + arena.width / 2.0;
        Player target = (volley % 2 == 0 && blue.health() > 0 || !Player.alive(red)) ? blue : red;
        double destX = center + (arena.width / 2 - 130) * Math.sin(clock * 0.63);
        double destY = Arena.TOP + 235 + 106 * Math.sin(clock * 1.29) + 55 * Math.cos(clock * .53);
        if (wave == Wave.COOLING) {
            destX = (blue.health() == 0 ? red.x() : !Player.alive(red) ? blue.x() : (blue.x() + red.x()) / 2);
            destY = arena.floor - 98;
        }
        double ease = 1 - Math.exp(-dt * (exposed() ? 2.0 : 3.0));
        x += (destX - x) * ease;
        y += (destY - y) * ease;
        facing = target.x() < x ? -1 : 1;
        if (wave == Wave.STINGER && !aiming && nextShot - age <= .36) {
            lockedAim = Math.atan2(target.y() - y, target.x() - x);
            aiming = true;
        }

        flames.removeIf(flame -> flame.advance(dt, arena));
        blueGrace = hurt(blue, blueGrace - dt);
        if (red != null) redGrace = hurt(red, redGrace - dt);

        if (wave != Wave.COOLING && age >= nextShot) {
            fire(arena, target);
            aiming = false;
            volley++;
            nextShot += switch (wave) {
                case STINGER -> .86 - .10 * phase();
                case FIRESTORM -> 1.12 - .12 * phase();
                case PINWHEEL -> .51 - .055 * phase();
                default -> throw new IllegalStateException();
            };
        }
        if (age >= (wave == Wave.COOLING ? 2.35 : 4.4)) {
            wave = switch (wave) {
                case STINGER -> Wave.FIRESTORM;
                case FIRESTORM -> Wave.PINWHEEL;
                case PINWHEEL -> Wave.COOLING;
                case COOLING -> Wave.STINGER;
            };
            if (wave == Wave.STINGER) cycle++;
            age = 0;
            aiming = false;
            volley = 0;
            nextShot = .70;
        }
    }

    private void fire(Arena arena, Player target) {
        switch (wave) {
            case STINGER -> fan(lockedAim);
            case FIRESTORM -> {
                int spacing = 140 - 12 * phase();
                int shift = Math.floorMod(volley * 49 + cycle * 31, spacing);
                for (int lane = Arena.LEFT + shift; lane < Arena.LEFT + arena.width; lane += spacing) {
                    flames.add(new Flame(Kind.METEOR, lane, Arena.TOP + 16, 0, 300 + phase() * 38, .68));
                }
                if (phase() == 3 && volley % 2 == 1) fan(Math.atan2(target.y()-y,target.x()-x));
            }
            case PINWHEEL -> {
                int spokes = 4 + phase();
                for (int i = 0; i < spokes; i++) {
                    double angle = i * 2 * Math.PI / spokes + volley * .31 * (cycle % 2 == 0 ? 1 : -1);
                    launch(Kind.CINDER, angle, 162 + 16 * phase());
                }
            }
            default -> throw new IllegalStateException();
        }
    }

    private void fan(double aim) {
        int side = phase() == 1 ? 2 : 3;
        for (int i = -side; i <= side; i++) launch(Kind.STING, aim + i * .19, 253 + 28 * phase());
    }

    private void launch(Kind kind, double angle, double speed) {
        double dx = Math.cos(angle), dy = Math.sin(angle);
        flames.add(new Flame(kind, x + dx * 40, y + dy * 38, dx * speed, dy * speed, 0));
    }

    private double hurt(Player p, double grace) {
        if (grace > 0 || p.health() == 0 || p.isDashing()) return grace;
        for (Flame flame : flames) {
            if (flame.touches(p)) {
                p.takeHit(flame.kind == Kind.METEOR ? 20 : 12);
                return .78;
            }
        }
        return 0;
    }

    public void takeHit(Attack attack) {
        if (attack == null || hp == 0) return;
        if (attack.hitsAt(x, y) || attack.hitsAt(x - 40, y) || attack.hitsAt(x + 40, y)
                || attack.hitsAt(x, y + 42) || attack.hitsAt(x, y - 38)) damage(attack.weapon().damage());
    }

    public boolean hitBy(Projectile shot) {
        if (hp == 0 || !Double.isFinite(shot.contact(x, y, 53))) return false;
        damage(shot.weapon.damage());
        return true;
    }

    private void damage(int amount) {
        hp = Math.max(0, hp - amount * (exposed() ? 2 : 1));
        flash = .095;
        if (hp == 0) flames.clear();
    }
}
