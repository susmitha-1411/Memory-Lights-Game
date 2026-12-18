
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Random;
import java.util.prefs.Preferences;

public class MemoryLightsGame extends JFrame {

    private final Color[] colors = {
        Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW
    };

    private final String[] colorNames = {
        "RED", "GREEN", "BLUE", "YELLOW"
    };

    private final JButton[] buttons = new JButton[4];

    private final ArrayList<Integer> sequence = new ArrayList<>();
    private final Random random = new Random();

    private final Preferences preferences =
        Preferences.userNodeForPackage(MemoryLightsGame.class);

    private JLabel scoreLabel;
    private JLabel levelLabel;
    private JLabel highScoreLabel;
    private JLabel messageLabel;

    private JButton startButton;
    private JButton reportButton;
    private JComboBox<String> modeSelector;

    private int score = 0;
    private int level = 1;
    private int highScore = 0;
    private int sequenceIndex = 0;
    private int userIndex = 0;

    // Performance statistics
    private int correctPresses = 0;
    private int wrongPresses = 0;
    private int perfectBeats = 0;
    private int beatAttempts = 0;
    private int currentCombo = 0;
    private int bestCombo = 0;
    private int longestSequence = 0;

    private long totalResponseTime = 0;
    private int responseCount = 0;

    private long gameStartTime;
    private long inputStartTime;
    private long lastInputTime;
    private long nextExpectedBeat;

    private boolean acceptingInput = false;
    private boolean rhythmMode = false;

    private Timer sequenceTimer;
    private Timer flashTimer;
    private Timer nextRoundTimer;
    private Timer beatTimer;

    private static final int CLASSIC_INTERVAL = 850;
    private static final int FLASH_DURATION = 280;

    public MemoryLightsGame() {

        setTitle("Memory Lights - Brain Challenge Arcade");
        setSize(750, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        highScore = preferences.getInt("highScore", 0);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBackground(new Color(25, 25, 45));
        mainPanel.setBorder(
            BorderFactory.createEmptyBorder(25, 30, 25, 30)
        );

        // TITLE
        JLabel title = new JLabel(
            "MEMORY LIGHTS",
            SwingConstants.CENTER
        );

        title.setFont(new Font("Arial", Font.BOLD, 32));
        title.setForeground(Color.WHITE);

        // SCORE INFORMATION
        scoreLabel = createInfoLabel("Score: 0", Color.YELLOW);
        levelLabel = createInfoLabel("Level: 1", Color.CYAN);
        highScoreLabel = createInfoLabel(
            "High Score: " + highScore,
            Color.ORANGE
        );

        JPanel infoPanel = new JPanel(new GridLayout(4, 1, 8, 8));
        infoPanel.setBackground(new Color(25, 25, 45));

        infoPanel.add(title);
        infoPanel.add(scoreLabel);
        infoPanel.add(levelLabel);
        infoPanel.add(highScoreLabel);

        // COLOUR BUTTONS
        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 20, 20));
        buttonPanel.setBackground(new Color(25, 25, 45));

        for (int i = 0; i < 4; i++) {

            final int index = i;

            buttons[i] = new JButton(colorNames[i]);
            buttons[i].setBackground(colors[i]);
            buttons[i].setForeground(Color.WHITE);
            buttons[i].setFont(new Font("Arial", Font.BOLD, 24));
            buttons[i].setFocusPainted(false);
            buttons[i].setOpaque(true);
            buttons[i].setBorderPainted(false);

            buttons[i].addActionListener(
                e -> checkAnswer(index)
            );

            buttonPanel.add(buttons[i]);
        }

        // MESSAGE
        messageLabel = new JLabel(
            "<html><center>WELCOME TO MEMORY LIGHTS!<br><br>" +
            "Choose a mode and press START GAME.<br>" +
            "Watch the colours and repeat the sequence.</center></html>",
            SwingConstants.CENTER
        );

        messageLabel.setForeground(Color.WHITE);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 16));

        // MODE SELECTOR
        modeSelector = new JComboBox<>(new String[] {
            "CLASSIC MEMORY MODE",
            "RHYTHM & BEAT SYNC MODE"
        });

        modeSelector.setFont(new Font("Arial", Font.BOLD, 15));

        // START BUTTON
        startButton = new JButton("START GAME");
        startButton.setFont(new Font("Arial", Font.BOLD, 19));
        startButton.setFocusPainted(false);
        startButton.addActionListener(e -> startGame());

        // PERFORMANCE REPORT BUTTON
        reportButton = new JButton("VIEW PERFORMANCE REPORT");
        reportButton.setFont(new Font("Arial", Font.BOLD, 15));
        reportButton.setFocusPainted(false);
        reportButton.addActionListener(e -> showPerformanceReport());

        JPanel controlPanel = new JPanel(
            new GridLayout(3, 1, 10, 10)
        );

        controlPanel.setBackground(new Color(25, 25, 45));

        controlPanel.add(modeSelector);
        controlPanel.add(startButton);
        controlPanel.add(reportButton);

        JPanel bottomPanel = new JPanel(
            new GridLayout(2, 1, 10, 10)
        );

        bottomPanel.setBackground(new Color(25, 25, 45));
        bottomPanel.add(messageLabel);
        bottomPanel.add(controlPanel);

        mainPanel.add(infoPanel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JLabel createInfoLabel(String text, Color color) {

        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(color);
        label.setFont(new Font("Arial", Font.BOLD, 20));

        return label;
    }

    // START GAME
    private void startGame() {

        stopTimers();

        sequence.clear();

        score = 0;
        level = 1;
        userIndex = 0;

        correctPresses = 0;
        wrongPresses = 0;
        perfectBeats = 0;
        beatAttempts = 0;
        currentCombo = 0;
        bestCombo = 0;
        longestSequence = 0;

        totalResponseTime = 0;
        responseCount = 0;

        gameStartTime = System.nanoTime();

        rhythmMode = modeSelector.getSelectedIndex() == 1;

        modeSelector.setEnabled(false);
        startButton.setEnabled(false);
        startButton.setText("GAME RUNNING");

        updateScore();

        if (rhythmMode) {
            messageLabel.setText(
                "RHYTHM MODE: Remember colours and follow the beat!"
            );
        } else {
            messageLabel.setText(
                "CLASSIC MODE: Remember the colour sequence!"
            );
        }

        addRandomColor();
        playSequence();
    }

    // ADD RANDOM COLOUR
    private void addRandomColor() {

        int randomColor = random.nextInt(4);
        sequence.add(randomColor);

        longestSequence = Math.max(
            longestSequence,
            sequence.size()
        );
    }

    // GET CURRENT BEAT INTERVAL
    private int getBeatInterval() {

        return Math.max(
            450,
            900 - (level - 1) * 35
        );
    }

    // DISPLAY SEQUENCE
    private void playSequence() {

        stopTimers();

        acceptingInput = false;
        sequenceIndex = 0;

        resetButtons();

        if (rhythmMode) {
            messageLabel.setText(
                "WATCH THE LIGHTS AND LISTEN TO THE BEAT!"
            );
        } else {
            messageLabel.setText(
                "WATCH THE COLOURS CAREFULLY!"
            );
        }

        int interval = rhythmMode
            ? getBeatInterval()
            : CLASSIC_INTERVAL;

        sequenceTimer = new Timer(interval, e -> {

            if (sequenceIndex < sequence.size()) {

                int colorIndex = sequence.get(sequenceIndex);

                resetButtons();

                buttons[colorIndex].setBackground(Color.WHITE);
                buttons[colorIndex].setForeground(colors[colorIndex]);

                Toolkit.getDefaultToolkit().beep();

                if (flashTimer != null) {
                    flashTimer.stop();
                }

                flashTimer = new Timer(
                    FLASH_DURATION,
                    event -> {
                        buttons[colorIndex].setBackground(colors[colorIndex]);
                        buttons[colorIndex].setForeground(Color.WHITE);
                        ((Timer) event.getSource()).stop();
                    }
                );

                flashTimer.setRepeats(false);
                flashTimer.start();

                sequenceIndex++;

            } else {

                ((Timer) e.getSource()).stop();

                resetButtons();

                acceptingInput = true;
                userIndex = 0;

                inputStartTime = System.nanoTime();
                lastInputTime = inputStartTime;

                if (rhythmMode) {

                    int beatInterval = getBeatInterval();

                    nextExpectedBeat =
                        System.nanoTime() +
                        beatInterval * 1_000_000L;

                    messageLabel.setText(
                        "FOLLOW THE BEEP! Press each colour on the beat."
                    );

                    beatTimer = new Timer(
                        beatInterval,
                        event -> Toolkit.getDefaultToolkit().beep()
                    );

                    beatTimer.setInitialDelay(beatInterval);
                    beatTimer.start();

                } else {

                    messageLabel.setText(
                        "YOUR TURN! Repeat the colours in order."
                    );
                }
            }
        });

        sequenceTimer.setInitialDelay(500);
        sequenceTimer.start();
    }

    // CHECK PLAYER ANSWER
    private void checkAnswer(int selectedColor) {

        if (!acceptingInput) {
            return;
        }

        long now = System.nanoTime();

        // WRONG COLOUR
        if (selectedColor != sequence.get(userIndex)) {

            wrongPresses++;
            currentCombo = 0;

            gameOver();
            return;
        }

        // CORRECT COLOUR
        correctPresses++;

        currentCombo++;

        bestCombo = Math.max(bestCombo, currentCombo);

        if (rhythmMode) {

            beatAttempts++;

            long errorNanos = Math.abs(
                now - nextExpectedBeat
            );

            long errorMillis = errorNanos / 1_000_000L;

            totalResponseTime += errorMillis;
            responseCount++;

            int interval = getBeatInterval();

            long tolerance = Math.max(
                180,
                interval * 35L / 100L
            );

            if (errorMillis <= tolerance) {

                perfectBeats++;

                score += 2;

                messageLabel.setText(
                    "PERFECT BEAT! +" + 2 + " BONUS POINTS"
                );

            } else if (now < nextExpectedBeat) {

                messageLabel.setText(
                    "CORRECT COLOUR! A little early."
                );

            } else {

                messageLabel.setText(
                    "CORRECT COLOUR! A little late."
                );
            }

            if (errorMillis > interval / 2L) {
                nextExpectedBeat =
                    now + interval * 1_000_000L;
            } else {
                nextExpectedBeat += interval * 1_000_000L;
            }

        } else {

            long responseMillis =
                (now - lastInputTime) / 1_000_000L;

            totalResponseTime += responseMillis;
            responseCount++;

            Toolkit.getDefaultToolkit().beep();
        }

        lastInputTime = now;

        userIndex++;

        updateScore();

        // COMPLETED THE WHOLE SEQUENCE
        if (userIndex == sequence.size()) {

            acceptingInput = false;

            stopBeatTimer();

            score += 10;
            level++;

            updateScore();

            messageLabel.setText(
                "EXCELLENT! ROUND COMPLETED! +10 POINTS"
            );

            addRandomColor();

            nextRoundTimer = new Timer(1200, e -> {

                ((Timer) e.getSource()).stop();
                playSequence();

            });

            nextRoundTimer.setRepeats(false);
            nextRoundTimer.start();
        }
    }

    // UPDATE SCORE AND HIGH SCORE
    private void updateScore() {

        scoreLabel.setText("Score: " + score);
        levelLabel.setText("Level: " + level);

        if (score > highScore) {

            highScore = score;

            preferences.putInt("highScore", highScore);
        }

        highScoreLabel.setText(
            "High Score: " + highScore
        );
    }

    // PERFORMANCE ANALYZER
    private void showPerformanceReport() {

        int totalPresses = correctPresses + wrongPresses;

        double accuracy = totalPresses == 0
            ? 0
            : (correctPresses * 100.0) / totalPresses;

        double beatAccuracy = beatAttempts == 0
            ? 0
            : (perfectBeats * 100.0) / beatAttempts;

        double averageResponse = responseCount == 0
            ? 0
            : totalResponseTime / (double) responseCount;

        long duration = gameStartTime == 0
            ? 0
            : (System.nanoTime() - gameStartTime) / 1_000_000_000L;

        String mode = rhythmMode
            ? "Rhythm & Beat Sync"
            : "Classic Memory";

        String feedback;

        if (totalPresses == 0) {
            feedback = "Start playing to generate your report!";
        } else if (accuracy >= 90 && (!rhythmMode || beatAccuracy >= 75)) {
            feedback = "Excellent performance! Keep challenging yourself!";
        } else if (accuracy >= 70) {
            feedback = "Good effort! Practise to improve your performance.";
        } else {
            feedback = "Keep practising. Every round is a chance to improve!";
        }

        String report =
            "       MEMORY PERFORMANCE REPORT\n\n" +
            "Game Mode: " + mode + "\n" +
            "Final Score: " + score + "\n" +
            "Highest Level Reached: " + Math.max(1, level - 1) + "\n\n" +

            "PLAYER STATISTICS\n" +
            "Correct Presses: " + correctPresses + "\n" +
            "Wrong Presses: " + wrongPresses + "\n" +
            "Colour Accuracy: " + String.format("%.1f", accuracy) + "%\n" +
            "Average Response / Timing Error: " +
                String.format("%.0f", averageResponse) + " ms\n" +
            "Longest Sequence: " + longestSequence + "\n" +
            "Best Combo: " + bestCombo + "\n" +
            "Playing Time: " + duration + " seconds\n\n" +

            (rhythmMode
                ? "RHYTHM STATISTICS\n" +
                  "Perfect Beats: " + perfectBeats + "\n" +
                  "Beat Accuracy: " +
                  String.format("%.1f", beatAccuracy) + "%\n\n"
                : "") +

            "PERSONAL FEEDBACK\n" + feedback;

        JOptionPane.showMessageDialog(
            this,
            report,
            "Memory Performance Analyzer",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    // GAME OVER
    private void gameOver() {

        acceptingInput = false;

        stopTimers();
        resetButtons();

        Toolkit.getDefaultToolkit().beep();

        messageLabel.setText(
            "GAME OVER! Final Score: " + score +
            " | Press VIEW PERFORMANCE REPORT!"
        );

        startButton.setText("PLAY AGAIN");
        startButton.setEnabled(true);

        modeSelector.setEnabled(true);
    }

    // RESET BUTTON COLOURS
    private void resetButtons() {

        for (int i = 0; i < 4; i++) {

            buttons[i].setBackground(colors[i]);
            buttons[i].setForeground(Color.WHITE);
        }
    }

    // STOP BEAT TIMER
    private void stopBeatTimer() {

        if (beatTimer != null) {
            beatTimer.stop();
        }
    }

    // STOP ALL TIMERS
    private void stopTimers() {

        if (sequenceTimer != null) {
            sequenceTimer.stop();
        }

        if (flashTimer != null) {
            flashTimer.stop();
        }

        if (nextRoundTimer != null) {
            nextRoundTimer.stop();
        }

        stopBeatTimer();
    }

    // MAIN METHOD
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            MemoryLightsGame game = new MemoryLightsGame();
            game.setVisible(true);

        });
    }
}
