package coreclash.app;

import coreclash.combat.Player;
import coreclash.game.GameMode;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

final class ModeMenu {
    private static final List<GameMode> SOLO = List.of(GameMode.SOLO_BOSS, GameMode.SOLO_HIVE);
    private static final List<GameMode> MULTIPLAYER = List.of(GameMode.BOSS, GameMode.HIVE, GameMode.DUEL);
    static final Rectangle CONTROLS = new Rectangle(280, 430, 208, 42);
    static final Rectangle BACK = new Rectangle(76, 430, 178, 42);
    private int players;
    private int selected;
    private static final Color TEXT = new Color(240, 245, 253);
    private static final Color MUTED = new Color(161, 179, 201);
    private static final Color BLUE = new Color(105, 211, 252);
    private static final Color VIOLET = new Color(206, 155, 255);
    private static final Color AMBER = new Color(255, 196, 104);
    private static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 56);
    private static final Font MODE = new Font(Font.SANS_SERIF, Font.BOLD, 24);
    private static final Font LABEL = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
    private static final Font KEY = new Font(Font.MONOSPACED, Font.BOLD, 14);

    private List<GameMode> modes() {
        return players == 1 ? SOLO : MULTIPLAYER;
    }

    int count() {
        return players == 0 ? 2 : modes().size();
    }

    private Rectangle card(int index) {
        return new Rectangle(172, (count() == 2 ? 163 : 122) + index * 84, 424, 74);
    }

    int choiceAt(int x, int y) {
        for (int i = 0; i < count(); i++) {
            if (card(i).contains(x, y)) return i;
        }
        return -1;
    }

    void move(int direction) {
        selected = Math.floorMod(selected + direction, count());
    }

    int selected() { return selected; }

    GameMode choose(int index) {
        if (players != 0) return modes().get(index);
        players = index + 1;
        selected = 0;
        return null;
    }

    void back() {
        if (players == 0) return;
        selected = players - 1;
        players = 0;
    }

    void returnFrom(GameMode mode) {
        players = mode.solo() ? 1 : 2;
        selected = modes().indexOf(mode);
    }

    void draw(Graphics2D canvas, int width, int height) {
        canvas.setPaint(new GradientPaint(0, 0, new Color(23, 38, 54),
            0, height, new Color(10, 15, 25)));
        canvas.fillRect(0, 0, width, height);
        canvas.setColor(new Color(42, 61, 79));
        canvas.drawLine(68, 370, width - 68, 370);
        canvas.setColor(TEXT);
        canvas.setFont(TITLE);
        drawCentered(canvas, "Core Clash", width / 2, 59);
        canvas.setColor(MUTED);
        canvas.setFont(LABEL);
        String heading = players == 0 ? "Choose the number of players"
            : players == 1 ? "1 Player / Choose a boss fight" : "2 Players / Choose a game";
        drawCentered(canvas, heading, width / 2, 92);

        for (int i = 0; i < count(); i++) {
            String key = Integer.toString(i + 1);
            Rectangle bounds = card(i);
            if (players == 0) {
                drawCard(canvas, bounds, key, i == 0 ? "1 Player" : "2 Players",
                    i == 0 ? "Solo boss fights" : "Co-op boss fights and Local Duel",
                    i == 0 ? BLUE : AMBER, selected == i);
            } else {
                GameMode mode = modes().get(i);
                String title = mode == GameMode.DUEL ? "Local Duel" : mode.forest() ? "Ember Hive" : "Overtime Raid";
                String description = mode == GameMode.DUEL ? "Head-to-head arena fight"
                    : (mode.forest() ? "Cinder Queen" : "Foreman B.O.L.T.") + (mode.solo() ? " / Easy" : " / Co-op");
                drawCard(canvas, bounds, key, title, description,
                    mode == GameMode.DUEL ? BLUE : mode.forest() ? VIOLET : AMBER, selected == i);
            }
        }
        if (players != 0) {
            canvas.setColor(new Color(30, 46, 62));
            canvas.fillRoundRect(BACK.x, BACK.y, BACK.width, BACK.height, 12, 12);
            canvas.setFont(KEY);
            canvas.setColor(TEXT);
            drawCentered(canvas, "Backspace   Back", BACK.x + BACK.width / 2, 456);
        }
        canvas.setColor(new Color(30, 46, 62));
        canvas.fillRoundRect(CONTROLS.x, CONTROLS.y, CONTROLS.width, CONTROLS.height, 12, 12);
        canvas.setFont(KEY);
        canvas.setColor(TEXT);
        drawCentered(canvas, "K   Keybindings", width / 2, 456);
        canvas.setColor(MUTED);
        drawCentered(canvas, "\u2191 \u2193  Select     Enter  Confirm", width / 2, 407);
    }

    private static void drawCard(Graphics2D canvas, Rectangle bounds, String key, String title,
                                 String description, Color accent, boolean selected) {
        int x = bounds.x;
        int y = bounds.y;
        canvas.setColor(selected ? new Color(30, 46, 62) : new Color(20, 30, 44));
        canvas.fillRoundRect(x, y, bounds.width, bounds.height, 20, 20);
        canvas.setStroke(new BasicStroke(selected ? 2 : 1));
        canvas.setColor(selected ? accent : new Color(62, 80, 101));
        canvas.drawRoundRect(x, y, bounds.width, bounds.height, 20, 20);

        canvas.setColor(new Color(11, 18, 29));
        canvas.fillRoundRect(x + 23, y + 21, 28, 28, 8, 8);
        canvas.setColor(accent);
        canvas.setFont(KEY);
        drawCentered(canvas, key, x + 37, y + 40);

        canvas.setColor(TEXT);
        canvas.setFont(MODE);
        canvas.drawString(title, x + 64, y + 32);
        canvas.setColor(MUTED);
        canvas.setFont(LABEL);
        canvas.drawString(description, x + 64, y + 57);
    }

    private static void drawCentered(Graphics2D canvas, String text, int centerX, int baseline) {
        canvas.drawString(text, centerX - canvas.getFontMetrics().stringWidth(text) / 2, baseline);
    }
}
