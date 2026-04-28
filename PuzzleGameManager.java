import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import javax.imageio.ImageIO;

public class PuzzleGameManager {

    private static JFrame currentFrame;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> showWelcomeScreen());
    }

    private static void showWelcomeScreen() {
        JFrame frame = new JFrame("PuzzleVerse");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(500, 300);

        JPanel panel = new JPanel(new BorderLayout());

        JLabel title = new JLabel("PuzzleVerse", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 22));

        JTextArea desc = new JTextArea(
                "Level 1: Jigsaw Puzzle\nSolve the image puzzle.\n\n" +
                "Level 2: Memory Game\nMatch all pairs to win."
        );
        desc.setEditable(false);
         
        JButton startBtn = new JButton("Start Game");
        startBtn.addActionListener(e -> {
            frame.dispose();
            startLevel1();
        });

        panel.add(title, BorderLayout.NORTH);
        panel.add(desc, BorderLayout.CENTER);
        panel.add(startBtn, BorderLayout.SOUTH);

        frame.add(panel);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // LEVEL 1

    private static void startLevel1() {
        currentFrame = new JFrame("Level 1: Jigsaw Puzzle");
        currentFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        currentFrame.setSize(650, 650);

        JigsawPuzzlePanel puzzle = new JigsawPuzzlePanel("image.png") {
            protected void onLevelComplete() {
                SwingUtilities.invokeLater(() -> {
                    currentFrame.dispose();
                    JOptionPane.showMessageDialog(null, "Level 1 Completed!");
                    startLevel2();
                });
            }
        };

        currentFrame.add(puzzle);
        currentFrame.setLocationRelativeTo(null);
        currentFrame.setVisible(true);
    }

    // LEVEL 2

    private static void startLevel2() {
        currentFrame = new JFrame("Level 2: Memory Game");
        currentFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        currentFrame.setSize(400, 400);

        MemoryGamePanel game = new MemoryGamePanel() {
            protected void onLevelComplete() {
                SwingUtilities.invokeLater(() -> {
                    currentFrame.dispose();
                    showFinalScreen();
                });
            }
        };

        currentFrame.add(game);
        currentFrame.setLocationRelativeTo(null);
        currentFrame.setVisible(true);
    }

    private static void showFinalScreen() {
        JFrame frame = new JFrame("Completed");
        frame.setSize(400, 200);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("Congratulations! You finished all levels!", SwingConstants.CENTER), BorderLayout.CENTER);

        JButton restartBtn = new JButton("Restart");
        restartBtn.addActionListener(e -> {
            frame.dispose();
            showWelcomeScreen();
        });

        panel.add(restartBtn, BorderLayout.SOUTH);
        frame.add(panel);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // JIGSAW

    static class JigsawPuzzlePanel extends JPanel {
        private final int rows = 3, cols = 3;
        private ArrayList<JigsawPiece> pieces = new ArrayList<>();
        private BufferedImage image;
        private int pieceWidth, pieceHeight;
        private JigsawPiece selectedPiece;
        public JigsawPuzzlePanel(String imagePath) {
            try {
                BufferedImage original = ImageIO.read(new File(imagePath));
                Image scaled = original.getScaledInstance(600, 600, Image.SCALE_SMOOTH);
                image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = image.createGraphics();
                g2.drawImage(scaled, 0, 0, null);
                g2.dispose();

                pieceWidth = image.getWidth() / cols;
                pieceHeight = image.getHeight() / rows;

                 initializePieces();
                shufflePieces();

                addMouseListener(new MouseAdapter() {
                    public void mousePressed(MouseEvent e) {
                        handleClick(e.getX(), e.getY());
                    }
                });

            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        private void initializePieces() {
            for (int row = 0; row < rows; row++) {
                for (int col = 0; col < cols; col++) {
                    BufferedImage sub = image.getSubimage(
                            col * pieceWidth, row * pieceHeight, pieceWidth, pieceHeight
                    );
                    pieces.add(new JigsawPiece(sub, col, row));
                }
            }
        }

        private void shufflePieces() {
            Collections.shuffle(pieces);
            int i = 0;
            for (int y = 0; y < rows; y++) {
                for (int x = 0; x < cols; x++) {
                    pieces.get(i++).setPosition(x, y);
                }
            }
        }

        private void handleClick(int x, int y) {
            for (JigsawPiece p : pieces) {
                if (p.contains(x, y)) {
                    if (selectedPiece == null) {
                        selectedPiece = p;
                        p.highlight(true);
                    } else if (areAdjacent(selectedPiece, p)) {
                        swapPieces(selectedPiece, p);
                        selectedPiece.highlight(false);
                        selectedPiece = null;
                        if (isSolved()) onLevelComplete();
                    }
                    repaint();
                    break;
                }
            }
        }

        protected void onLevelComplete() {}

        private boolean areAdjacent(JigsawPiece p1, JigsawPiece p2) {
            return (Math.abs(p1.curX - p2.curX) == 1 && p1.curY == p2.curY) ||
                    (Math.abs(p1.curY - p2.curY) == 1 && p1.curX == p2.curX);
        }

        private void swapPieces(JigsawPiece p1, JigsawPiece p2) {
            int tempX = p1.curX, tempY = p1.curY;
            p1.setPosition(p2.curX, p2.curY);
            p2.setPosition(tempX, tempY);
        }

        public boolean isSolved() {
            for (JigsawPiece piece : pieces) {
                if (!piece.isCorrectPosition()) return false;
            }
            return true;
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            for (JigsawPiece piece : pieces) piece.draw(g);
        }
    }

    static class JigsawPiece {
        BufferedImage image;
        int originalX, originalY;
        int curX, curY;
        private boolean isHighlighted = false;

        public JigsawPiece(BufferedImage img, int origX, int origY) {
            this.image = img;
            this.originalX = origX;
            this.originalY = origY;
            this.curX = origX;
            this.curY = origY;
        }

        public boolean isCorrectPosition() {
            return curX == originalX && curY == originalY;
        }

        public void setPosition(int x, int y) {
            curX = x;
            curY = y;
        }

        public boolean contains(int x, int y) {
            return x >= curX * image.getWidth() && x < (curX + 1) * image.getWidth()
                    && y >= curY * image.getHeight() && y < (curY + 1) * image.getHeight();
        }

        public void highlight(boolean val) {
            isHighlighted = val;
        }

        public void draw(Graphics g) {
            int x = curX * image.getWidth();
            int y = curY * image.getHeight();

            g.drawImage(image, x, y, null);

            if (isHighlighted) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(Color.RED);
                g2.setStroke(new BasicStroke(3));
                g2.drawRect(x, y, image.getWidth(), image.getHeight());
            }
        }
    }

    // MEMORY GAME 

    static class MemoryGamePanel extends JPanel {
        private final int SIZE = 4;
        private JButton[] buttons;
        private int[] values;
        private boolean[] revealed;

        private int first = -1, second = -1;

        public MemoryGamePanel() {
            setLayout(new GridLayout(SIZE, SIZE));
            init();
            createButtons();
        }

        private void init() {
            values = new int[SIZE * SIZE];
            revealed = new boolean[SIZE * SIZE];

            ArrayList<Integer> temp = new ArrayList<>();
            for (int i = 1; i <= 8; i++) {
                temp.add(i);
                temp.add(i);
            }

            Collections.shuffle(temp);

            for (int i = 0; i < temp.size(); i++) {
                values[i] = temp.get(i);
                revealed[i] = false;
            }
        }

        private void createButtons() {
            buttons = new JButton[SIZE * SIZE];

            for (int i = 0; i < SIZE * SIZE; i++) {
                final int index = i;
                JButton btn = new JButton("?");
                btn.setFont(new Font("Arial", Font.BOLD, 20));

                btn.addActionListener(e -> handleClick(index));

                buttons[i] = btn;
                add(btn);
            }
        }

        private void handleClick(int i) {
            if (revealed[i] || second != -1) return;

            buttons[i].setText(String.valueOf(values[i]));

            if (first == -1) {
                first = i;
            } else {
                second = i;

                javax.swing.Timer t = new javax.swing.Timer(600, e -> check());
                t.setRepeats(false);
                t.start();
            }
        }

        private void check() {
            if (values[first] == values[second]) {
                revealed[first] = true;
                revealed[second] = true;
            } else {
                buttons[first].setText("?");
                buttons[second].setText("?");
            }

            first = -1;
            second = -1;

            if (finished()) onLevelComplete();
        }

        private boolean finished() {
            for (boolean b : revealed) if (!b) return false;
            return true;
        }

        protected void onLevelComplete() {
            JOptionPane.showMessageDialog(this, "Memory Game Completed!");
        }
    }
}