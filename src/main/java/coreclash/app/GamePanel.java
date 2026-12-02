package coreclash.app;

import coreclash.game.Game;
import coreclash.game.GameMode;
import coreclash.render.GameView;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.Set;
import javax.swing.JPanel;
import javax.swing.Timer;

final class GamePanel extends JPanel {
    private static final int TICK_MS = 16;
    private final Keybindings bindings = new Keybindings();
    private boolean editingControls;
    private Game game;
    private final ModeMenu menu = new ModeMenu();
    private final GameView gameView = new GameView();
    private final Set<Integer> pressedKeys = new HashSet<>();
    private final Set<Integer> newlyPressedKeys = new HashSet<>();
    private final Timer timer;

    GamePanel(Game game) {
        this.game = game;
        setPreferredSize(new Dimension(GameView.VIEW_WIDTH, GameView.VIEW_HEIGHT));
        setBackground(GameView.BACKGROUND);

        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                int key = event.getKeyCode();
                if (!pressedKeys.add(key)) return;
                if (editingControls) {
                    editingControls = bindings.handleKey(key);
                    repaint();
                } else {
                    newlyPressedKeys.add(key);
                }
            }

            @Override
            public void keyReleased(KeyEvent event) {
                pressedKeys.remove(event.getKeyCode());
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                selectModeAt(event);
            }
        });

        timer = new Timer(TICK_MS, event -> tick());
    }

    void start() {
        timer.start();
    }

    void clearInput() {
        pressedKeys.clear();
        newlyPressedKeys.clear();
    }

    private void tick() {
        if (game == null) {
            if (!editingControls) updateMenu();
            newlyPressedKeys.clear();
            return;
        }
        if (newlyPressedKeys.contains(KeyEvent.VK_M)) {
            menu.returnFrom(game.mode());
            game = null;
            clearInput();
            repaint();
            return;
        }
        if (!newlyPressedKeys.contains(KeyEvent.VK_R) || !game.rematch()) {
            updateGame();
        }
        newlyPressedKeys.clear();
        repaint();
    }

    private void updateMenu() {
        if (newlyPressedKeys.contains(KeyEvent.VK_K)) {
            editingControls = true;
            bindings.open();
            repaint();
        } else if (newlyPressedKeys.contains(KeyEvent.VK_BACK_SPACE)) {
            menu.back();
            repaint();
        } else if (newlyPressedKeys.contains(KeyEvent.VK_ENTER)) {
            choose(menu.selected());
        } else if (newlyPressedKeys.contains(KeyEvent.VK_UP) || newlyPressedKeys.contains(KeyEvent.VK_LEFT)) {
            menu.move(-1);
            repaint();
        } else if (newlyPressedKeys.contains(KeyEvent.VK_DOWN) || newlyPressedKeys.contains(KeyEvent.VK_RIGHT)) {
            menu.move(1);
            repaint();
        } else {
            for (int i = 0; i < menu.count(); i++) {
                if (newlyPressedKeys.contains(KeyEvent.VK_1 + i)) {
                    choose(i);
                    return;
                }
            }
        }
    }

    private void selectModeAt(MouseEvent event) {
        if (game != null || event.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        Rectangle view = viewport();
        if (view.contains(event.getPoint())) {
            int x = (event.getX() - view.x) * GameView.VIEW_WIDTH / view.width;
            int y = (event.getY() - view.y) * GameView.VIEW_HEIGHT / view.height;
            requestFocusInWindow();
            if (editingControls) {
                editingControls = bindings.click(x, y);
                repaint();
                return;
            }
            if (ModeMenu.CONTROLS.contains(x, y)) {
                bindings.open();
                editingControls = true;
                repaint();
                return;
            }
            if (ModeMenu.BACK.contains(x, y)) {
                menu.back();
                repaint();
                return;
            }
            int index = menu.choiceAt(x, y);
            if (index >= 0) choose(index);
        }
    }

    private void choose(int index) {
        GameMode mode = menu.choose(index);
        if (mode != null) {
            game = new Game(mode);
            gameView.resetArenaBackground();
        }
        newlyPressedKeys.clear();
        repaint();
    }

    private void updateGame() {
        game.update(bindings.input(0, pressedKeys, newlyPressedKeys),
            bindings.input(1, pressedKeys, newlyPressedKeys), TICK_MS / 1000.0);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        int panelWidth = getWidth();
        int panelHeight = getHeight();
        Rectangle view = viewport();
        if (view.isEmpty()) {
            super.paintComponent(graphics);
            return;
        }
        Graphics2D display = (Graphics2D) graphics.create();
        display.setColor(getBackground());
        // The scene and menu are opaque, so only the margins need clearing.
        if (view.width < panelWidth) {
            display.fillRect(0, 0, view.x, panelHeight);
            display.fillRect(view.x + view.width, 0, panelWidth - view.x - view.width, panelHeight);
        }
        if (view.height < panelHeight) {
            display.fillRect(view.x, 0, view.width, view.y);
            display.fillRect(view.x, view.y + view.height, view.width, panelHeight - view.y - view.height);
        }
        if (game != null) {
            gameView.drawScene(display, view, game);
        }

        // Rasterize interface text and shapes at the display's pixel density.
        display.clip(view);
        display.translate(view.x, view.y);
        display.scale(view.width / (double) GameView.VIEW_WIDTH, view.height / (double) GameView.VIEW_HEIGHT);
        display.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        display.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        display.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        if (game == null) {
            if (editingControls) bindings.draw(display);
            else menu.draw(display, GameView.VIEW_WIDTH, GameView.VIEW_HEIGHT);
        } else {
            gameView.drawOverlay(display, game);
        }
        display.dispose();
    }

    private Rectangle viewport() {
        double scale = Math.min(getWidth() / (double) GameView.VIEW_WIDTH, getHeight() / (double) GameView.VIEW_HEIGHT);
        int width = (int) Math.round(GameView.VIEW_WIDTH * scale);
        int height = (int) Math.round(GameView.VIEW_HEIGHT * scale);
        return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

}
