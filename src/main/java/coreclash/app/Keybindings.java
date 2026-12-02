package coreclash.app;

import coreclash.combat.Attack;
import coreclash.combat.Player;
import coreclash.game.Game;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

final class Keybindings {
    private enum Action {
        LEFT("Move left", KeyEvent.VK_A, KeyEvent.VK_LEFT),
        RIGHT("Move right", KeyEvent.VK_D, KeyEvent.VK_RIGHT),
        JUMP("Jump", KeyEvent.VK_W, KeyEvent.VK_UP),
        ATTACK("Attack", KeyEvent.VK_F, KeyEvent.VK_ENTER),
        DASH("Dash", KeyEvent.VK_Q, KeyEvent.VK_SLASH);

        final String label;
        final int blue, red;

        Action(String label, int blue, int red) {
            this.label = label;
            this.blue = blue;
            this.red = red;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private static final Rectangle BACK = new Rectangle(64, 423, 148, 39);
    private static final Path FILE = Path.of("keybindings.properties");
    private int[][] keys = defaults();
    private int player, row;
    private boolean listening;
    private String message = "";

    Keybindings() {
        if (!Files.isRegularFile(FILE)) return;
        Properties saved = new Properties();
        try (var stream = Files.newInputStream(FILE)) {
            saved.load(stream);
            int[][] loaded = defaults();
            Set<Integer> used = new HashSet<>();
            for (int p = 0; p < loaded.length; p++) {
                for (Action action : ACTIONS) {
                    int key = Integer.parseInt(saved.getProperty(p + "." + action.name()));
                    if (!allowed(key) || !used.add(key)) return;
                    loaded[p][action.ordinal()] = key;
                }
            }
            keys = loaded;
        } catch (IOException | IllegalArgumentException ignored) {
            // Use the default layout if a previous settings file cannot be read.
        }
    }

    private static int[][] defaults() {
        int[][] layout = new int[2][ACTIONS.length];
        for (Action action : ACTIONS) {
            layout[0][action.ordinal()] = action.blue;
            layout[1][action.ordinal()] = action.red;
        }
        return layout;
    }

    Game.Input input(int player, Set<Integer> held, Set<Integer> pressed) {
        int[] layout = keys[player];
        int left = held.contains(layout[Action.LEFT.ordinal()]) ? 1 : 0;
        int right = held.contains(layout[Action.RIGHT.ordinal()]) ? 1 : 0;
        return new Game.Input(right - left, pressed.contains(layout[Action.JUMP.ordinal()]),
            pressed.contains(layout[Action.ATTACK.ordinal()]), pressed.contains(layout[Action.DASH.ordinal()]),
            held.contains(layout[Action.ATTACK.ordinal()]));
    }

    void open() {
        listening = false;
        message = "";
    }

    private static boolean allowed(int key) {
        return key > 0 && switch (key) {
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_F11, KeyEvent.VK_M, KeyEvent.VK_R,
                KeyEvent.VK_BACK_SPACE, KeyEvent.VK_ALT, KeyEvent.VK_ALT_GRAPH,
                KeyEvent.VK_META, KeyEvent.VK_WINDOWS, KeyEvent.VK_CONTROL -> false;
            default -> true;
        };
    }

    boolean handleKey(int key) {
        if (key == KeyEvent.VK_BACK_SPACE) {
            if (!listening) return false;
            open();
        } else if (listening) {
            assign(key);
        } else {
            switch (key) {
                case KeyEvent.VK_UP -> row = Math.floorMod(row - 1, ACTIONS.length);
                case KeyEvent.VK_DOWN -> row = (row + 1) % ACTIONS.length;
                case KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT -> player = 1 - player;
                case KeyEvent.VK_ENTER -> listening = true;
                default -> { }
            }
            message = "";
        }
        return true;
    }

    private void assign(int key) {
        if (!allowed(key)) {
            message = "Reserved key. Choose another.";
            return;
        }
        for (int p = 0; p < keys.length; p++) {
            for (int r = 0; r < keys[p].length; r++) {
                if (keys[p][r] == key && (p != player || r != row)) {
                    message = "Already assigned to " + (p == 0 ? "Blue" : "Red") + " / " + ACTIONS[r].label;
                    return;
                }
            }
        }
        keys[player][row] = key;
        listening = false;
        Properties saved = new Properties();
        for (int p = 0; p < keys.length; p++) {
            for (Action action : ACTIONS) saved.setProperty(p + "." + action.name(),
                Integer.toString(keys[p][action.ordinal()]));
        }
        try {
            Path temp = Files.createTempFile(FILE.toAbsolutePath().getParent(), ".keybindings-", ".tmp");
            try {
                try (var stream = Files.newOutputStream(temp)) {
                    saved.store(stream, "Core Clash controls");
                }
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            message = "Saved";
        } catch (IOException e) {
            message = "Applied for this session. Could not save the file.";
        }
    }

    private static Rectangle cell(int p, int r) {
        return new Rectangle(266 + p * 215, 145 + r * 44, 194, 36);
    }

    boolean click(int x, int y) {
        if (BACK.contains(x, y)) return false;
        for (int p = 0; p < keys.length; p++) {
            for (int r = 0; r < ACTIONS.length; r++) {
                if (cell(p, r).contains(x, y)) {
                    player = p;
                    row = r;
                    listening = true;
                    message = "";
                }
            }
        }
        return true;
    }

    void draw(Graphics2D g) {
        g.setColor(new Color(16, 24, 36));
        g.fillRect(0, 0, 768, 500);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        g.drawString("Keybindings", 64, 65);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        g.drawString("Click a key, or use the arrows and Enter to change it.", 64, 96);
        for (int p = 0; p < keys.length; p++) {
            Color accent = p == 0 ? new Color(105, 211, 252) : new Color(255, 150, 150);
            g.setColor(accent);
            g.drawString(p == 0 ? "Blue / Player 1" : "Red / Player 2", cell(p, 0).x, 134);
            for (int r = 0; r < ACTIONS.length; r++) {
                Rectangle box = cell(p, r);
                boolean selected = p == player && r == row;
                g.setColor(new Color(31, 46, 63));
                g.fillRoundRect(box.x, box.y, box.width, box.height, 10, 10);
                if (selected) {
                    g.setColor(accent);
                    g.drawRoundRect(box.x, box.y, box.width, box.height, 10, 10);
                }
                g.setColor(Color.WHITE);
                if (p == 0) g.drawString(ACTIONS[r].label, 64, box.y + 24);
                g.drawString(selected && listening ? "Press a key..." : KeyEvent.getKeyText(keys[p][r]),
                    box.x + 12, box.y + 24);
            }
        }
        g.drawString(message.isEmpty() && listening ? "Backspace cancels" : message, 64, 393);
        g.setColor(new Color(31, 46, 63));
        g.fillRoundRect(BACK.x, BACK.y, BACK.width, BACK.height, 10, 10);
        g.setColor(Color.WHITE);
        g.drawString("Backspace  Back", BACK.x + 11, BACK.y + 25);
    }
}
