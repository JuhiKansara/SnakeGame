import java.awt.*;
import java.awt.event.*;
import java.util.LinkedList; 
import java.util.Random;
import javax.swing.*;

public class SnakeGame {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { //EDT-Event Dispatch Thread
            JFrame frame = new JFrame("Snake Game - Core Java");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);

            GamePanel gamePanel = new GamePanel();
            frame.add(gamePanel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            gamePanel.startGame(); //initialize game state and start timer.
        }); 
    }
}

/* GamePanel contains game state, loop, drawing, input handling */
class GamePanel extends JPanel implements ActionListener, KeyListener {

    // --- configuration
    private static final int UNIT_SIZE = 30;       // size of each grid cell (pixels)
    private static final int GRID_WIDTH = 24;      // how many cells horizontally
    private static final int GRID_HEIGHT = 24;     // how many cells vertically
    private static final int SCREEN_WIDTH = UNIT_SIZE * GRID_WIDTH;
    private static final int SCREEN_HEIGHT = UNIT_SIZE * GRID_HEIGHT;
    private static final int START_LENGTH = 5;
    private static final int DELAY = 100;          // milliseconds between ticks (game speed)

    // --- game state
    private final LinkedList<Point> snake = new LinkedList<>(); // head at index 0
    private Direction direction = Direction.RIGHT;
    private boolean running = false;
    private Timer timer; //javax.swing.Timer triggers actionPerformed on the EDT every DELAY ms.
    private final Random random = new Random();

    private Point food;      // food position
    private int score = 0;

    // --- constructor
    public GamePanel() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
    }

    // --- initialize and start
    public void startGame() {
        initSnake();
        placeFood();
        score = 0;
        running = true;
        timer = new Timer(DELAY, this);
        timer.start();
    }

    private void initSnake() {
        snake.clear();
        int startX = GRID_WIDTH / 2;
        int startY = GRID_HEIGHT / 2;
        for (int i = 0; i < START_LENGTH; i++) {
            // put tail at the right side; head at index 0
            snake.add(new Point(startX - i, startY));
        }
        direction = Direction.RIGHT;
    }

    private void placeFood() {
        while (true) {
            int x = random.nextInt(GRID_WIDTH);
            int y = random.nextInt(GRID_HEIGHT);
            Point p = new Point(x, y);
            if (!snake.contains(p)) { // don't place food on the snake
                food = p;
                break;
            }
        }
    }

    // --- game loop tick (Heart of the game)
    @Override
    public void actionPerformed(ActionEvent e) {
        if (running) {
            moveSnake();
            checkFood();
            checkCollisions();
        }
        repaint();
    }

    private void moveSnake() {
        // compute new head position based on direction
        Point head = snake.getFirst();
        int newX = head.x;
        int newY = head.y;
        switch (direction) {
            case UP -> newY--;
            case DOWN -> newY++;
            case LEFT -> newX--;
            case RIGHT -> newX++;
        }
        Point newHead = new Point(newX, newY);
        snake.addFirst(newHead); // add new head

        // if we didn't eat food this move, remove tail (normal move)
        if (food == null || !newHead.equals(food)) {
            snake.removeLast();
        }
        // if we ate food, tail stays = snake grows
    }

    private void checkFood() {
        if (food != null && snake.getFirst().equals(food)) {
            score += 10;
            placeFood();
            // don't remove tail in moveSnake (we already preserved it by not removing)
        }
    }

    private void checkCollisions() {
        Point head = snake.getFirst();

        // check wall collisions
        if (head.x < 0 || head.x >= GRID_WIDTH || head.y < 0 || head.y >= GRID_HEIGHT) {
            gameOver();
            return;
        }

        // check self-collision (head collides with any later segment)
        for (int i = 1; i < snake.size(); i++) {
            if (head.equals(snake.get(i))) {
                gameOver();
                return;
            }
        }
    }

    private void gameOver() {
        running = false;
        timer.stop();
    }

    // --- drawing
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g); //clears the panel before drawing anything new. It prevents the new frame from drawing over the old frame. ✔ Avoids visual garbage ✔ Keeps movement smooth

        if (running) {
            // draw grid (optional, helpful to visualize)
            g.setColor(Color.DARK_GRAY);
            for (int i = 0; i <= SCREEN_WIDTH; i += UNIT_SIZE) {
                g.drawLine(i, 0, i, SCREEN_HEIGHT);
            }
            for (int j = 0; j <= SCREEN_HEIGHT; j += UNIT_SIZE) {
                g.drawLine(0, j, SCREEN_WIDTH, j);
            }

            // draw food
            if (food != null) {
                g.setColor(Color.RED);
                g.fillOval(food.x * UNIT_SIZE, food.y * UNIT_SIZE, UNIT_SIZE, UNIT_SIZE);
            }

            // draw snake
            for (int i = 0; i < snake.size(); i++) {
                Point p = snake.get(i);
                if (i == 0) {
                    g.setColor(Color.GREEN.brighter()); // head
                } else {
                    g.setColor(new Color(34, 139, 34)); // body
                }
                g.fillRect(p.x * UNIT_SIZE, p.y * UNIT_SIZE, UNIT_SIZE, UNIT_SIZE);
            }

            // draw score
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 18));
            g.drawString("Score: " + score, 10, 20);

        } else {
            // when not running show a message
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 36));
            drawCenteredString(g, "Press ENTER to start", new Rectangle(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT));
        }
    }

    private void drawCenteredString(Graphics g, String text, Rectangle rect) {
        FontMetrics metrics = g.getFontMetrics(g.getFont());
        int x = rect.x + (rect.width - metrics.stringWidth(text)) / 2;
        int y = rect.y + ((rect.height - metrics.getHeight()) / 2) + metrics.getAscent();
        g.drawString(text, x, y);
    }

    // --- input handling
    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        // arrow keys or WASD to change direction (disallow reverse)
        if ((key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) && direction != Direction.RIGHT) {
            direction = Direction.LEFT;
        } else if ((key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) && direction != Direction.LEFT) {
            direction = Direction.RIGHT;
        } else if ((key == KeyEvent.VK_UP || key == KeyEvent.VK_W) && direction != Direction.DOWN) {
            direction = Direction.UP;
        } else if ((key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) && direction != Direction.UP) {
            direction = Direction.DOWN;
        } else if (key == KeyEvent.VK_ENTER && !running) {
            // start the game if not running
            startGame();
        } else if (key == KeyEvent.VK_P) {
            // simple pause toggle
            if (running) {
                running = false;
                timer.stop();
            } else {
                running = true;
                timer.start();
            }
        }
    }

    @Override public void keyReleased(KeyEvent e) { /* not used */ }
    @Override public void keyTyped(KeyEvent e) { /* not used */ }

    // enum for directions
    private enum Direction { UP, DOWN, LEFT, RIGHT }
}