package RoboSimJava;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Random;

public class Main extends JFrame {

    // Настройки уровней сложности
    private static final int[][] LEVELS = {
            // rows, cols, mines
            {9, 9, 10},      // Легкий
            {16, 16, 40},    // Средний
            {16, 30, 99}     // Сложный
    };

    private int rows;
    private int cols;
    private int mineCount;
    private int flagsPlaced;
    private int cellsRevealed;

    private JButton[][] buttons;
    private boolean[][] mines;
    private boolean[][] revealed;
    private boolean[][] flagged;
    private boolean gameOver;
    private boolean firstClick;

    private JLabel statusLabel;
    private JPanel gamePanel;
    private Timer timer;
    private int secondsElapsed;

    public Main() {
        setTitle("Сапёр");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setResizable(false);

        // Верхняя панель с информацией
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 5));

        JButton newGameButton = new JButton("Новая игра");
        newGameButton.addActionListener(e -> showLevelDialog());

        statusLabel = new JLabel("Выберите уровень сложности");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));

        JLabel timerLabel = new JLabel("Время: 0 сек");
        timerLabel.setFont(new Font("Arial", Font.PLAIN, 12));

        topPanel.add(newGameButton);
        topPanel.add(statusLabel);
        topPanel.add(timerLabel);

        add(topPanel, BorderLayout.NORTH);

        // Таймер
        timer = new Timer(1000, e -> {
            secondsElapsed++;
            timerLabel.setText("Время: " + secondsElapsed + " сек");
        });

        // Меню выбора уровня при запуске
        SwingUtilities.invokeLater(this::showLevelDialog);

        setLocationRelativeTo(null);
    }

    private void showLevelDialog() {
        String[] options = {"Легкий (9x9, 10 мин)", "Средний (16x16, 40 мин)", "Сложный (16x30, 99 мин)"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Выберите уровень сложности:",
                "Новая игра",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice != JOptionPane.CLOSED_OPTION) {
            startNewGame(choice);
        } else if (buttons == null) {
            // Если окно закрыли при первом запуске, выбираем легкий уровень
            startNewGame(0);
        }
    }

    private void startNewGame(int level) {
        timer.stop();
        secondsElapsed = 0;
        gameOver = false;
        firstClick = true;
        flagsPlaced = 0;
        cellsRevealed = 0;

        rows = LEVELS[level][0];
        cols = LEVELS[level][1];
        mineCount = LEVELS[level][2];

        buttons = new JButton[rows][cols];
        mines = new boolean[rows][cols];
        revealed = new boolean[rows][cols];
        flagged = new boolean[rows][cols];

        updateStatusLabel();

        // Создаем или обновляем игровую панель
        if (gamePanel != null) {
            remove(gamePanel);
        }

        gamePanel = new JPanel(new GridLayout(rows, cols));
        gamePanel.setPreferredSize(new Dimension(cols * 30, rows * 30));

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                JButton button = new JButton();
                button.setFont(new Font("Arial", Font.BOLD, 14));
                button.setFocusPainted(false);
                button.setMargin(new Insets(0, 0, 0, 0));

                final int row = r;
                final int col = c;

                button.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent e) {
                        if (gameOver) return;

                        if (e.getButton() == MouseEvent.BUTTON1) {
                            // Левая кнопка - открыть клетку
                            if (!flagged[row][col]) {
                                if (firstClick) {
                                    firstClick = false;
                                    placeMines(row, col);
                                    timer.start();
                                }
                                revealCell(row, col);
                            }
                        } else if (e.getButton() == MouseEvent.BUTTON3) {
                            // Правая кнопка - поставить/убрать флаг
                            if (!revealed[row][col] && !firstClick) {
                                toggleFlag(row, col);
                            }
                        }
                    }
                });

                buttons[r][c] = button;
                gamePanel.add(button);
            }
        }

        add(gamePanel, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);
    }

    private void placeMines(int firstRow, int firstCol) {
        Random random = new Random();
        int minesPlaced = 0;

        while (minesPlaced < mineCount) {
            int r = random.nextInt(rows);
            int c = random.nextInt(cols);

            // Не ставим мину на первую открытую клетку и вокруг неё
            if (!mines[r][c] && (Math.abs(r - firstRow) > 1 || Math.abs(c - firstCol) > 1)) {
                mines[r][c] = true;
                minesPlaced++;
            }
        }
    }

    private void revealCell(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) return;
        if (revealed[row][col] || flagged[row][col] || gameOver) return;

        revealed[row][col] = true;
        cellsRevealed++;

        if (mines[row][col]) {
            // Нажали на мину - проигрыш
            gameOver = true;
            timer.stop();
            revealAllMines();
            statusLabel.setText("Вы проиграли! Мины: " + mineCount);
            JOptionPane.showMessageDialog(this, "Вы проиграли!", "Конец игры", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int adjacentMines = countAdjacentMines(row, col);
        JButton button = buttons[row][col];
        button.setEnabled(false);

        if (adjacentMines > 0) {
            button.setText(String.valueOf(adjacentMines));
            setNumberColor(button, adjacentMines);
        } else {
            button.setText("");
            // Открываем соседние клетки
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dr != 0 || dc != 0) {
                        revealCell(row + dr, col + dc);
                    }
                }
            }
        }

        // Проверка на победу
        if (cellsRevealed == rows * cols - mineCount) {
            gameOver = true;
            timer.stop();
            statusLabel.setText("Вы выиграли! Время: " + secondsElapsed + " сек");
            JOptionPane.showMessageDialog(this, "Поздравляем! Вы выиграли!", "Победа!", JOptionPane.INFORMATION_MESSAGE);
        }

        updateStatusLabel();
    }

    private void toggleFlag(int row, int col) {
        if (revealed[row][col]) return;

        JButton button = buttons[row][col];
        if (flagged[row][col]) {
            flagged[row][col] = false;
            button.setText("");
            button.setForeground(Color.BLACK);
            flagsPlaced--;
        } else {
            flagged[row][col] = true;
            button.setText("⚑");
            button.setForeground(Color.RED);
            flagsPlaced++;
        }

        updateStatusLabel();
    }

    private int countAdjacentMines(int row, int col) {
        int count = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                int nr = row + dr;
                int nc = col + dc;
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols) {
                    if (mines[nr][nc]) count++;
                }
            }
        }
        return count;
    }

    private void setNumberColor(JButton button, int number) {
        switch (number) {
            case 1 -> button.setForeground(Color.BLUE);
            case 2 -> button.setForeground(new Color(0, 128, 0));
            case 3 -> button.setForeground(Color.RED);
            case 4 -> button.setForeground(new Color(0, 0, 128));
            case 5 -> button.setForeground(new Color(128, 0, 0));
            default -> button.setForeground(Color.BLACK);
        }
    }

    private void revealAllMines() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (mines[r][c]) {
                    JButton button = buttons[r][c];
                    if (flagged[r][c]) {
                        button.setText("⚑");
                        button.setForeground(Color.GREEN);
                    } else {
                        button.setText("💣");
                        button.setForeground(Color.BLACK);
                    }
                } else if (flagged[r][c]) {
                    buttons[r][c].setText("✗");
                    buttons[r][c].setForeground(Color.RED);
                }
            }
        }
    }

    private void updateStatusLabel() {
        if (!gameOver && !firstClick) {
            statusLabel.setText("Мины: " + mineCount + " | Флаги: " + flagsPlaced);
        } else if (firstClick) {
            statusLabel.setText("Мины: " + mineCount + " | Сделайте первый ход");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new Main().setVisible(true);
        });
    }
}