package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import teamapi.v1.Choice;
import teamapi.v1.GameResult;
import teamapi.v1.Question;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicButtonUI;

/** Memory-card game that pairs Java code with the concept it represents. */
final class MatchingGamePanel extends GamePanelBase {
    private final boolean challenge;
    private final List<Card> deck = new ArrayList<>();
    private final List<JButton> buttons = new ArrayList<>();
    private final JLabel feedback = Theme.label("카드를 두 장씩 뒤집어 Java 개념의 짝을 찾아보세요.", 14, skin.muted());
    private final JLabel progress = Theme.label("찾은 짝 0 / 2", 14, skin.accentText());
    private Card firstCard;
    private JButton firstButton;
    private boolean locked;
    private int matched;
    private Timer mismatchTimer;
    private final JLabel hintLabel;
    private MatchingGameService games;
    private String gameId;
    private String questionId;
    private boolean ended;

    MatchingGamePanel(JavaQuestFrame frame, LearningService service, Mission mission, boolean challenge) {
        super(frame, service, mission);
        this.challenge = challenge;
        String startError = null;
        try {
            games = frame.matchingGames();
            gameId = games.startGame(service.user().nickname(), mission.chapterNumber(), challenge).gameId();
            Question question = games.getCurrentQuestion(gameId);
            questionId = question.questionId();
            for (Choice choice : question.choices()) {
                deck.add(new Card(choice.id(), choice.text(), choice.id().startsWith("code-")));
            }
        } catch (IOException | RuntimeException exception) {
            gameId = null;
            startError = "카드 데이터를 불러오지 못했어요: " + exception.getMessage();
        }
        progress.setText("찾은 짝 0 / " + (deck.size() / 2));
        if (startError != null) {
            feedback.setText(startError);
            feedback.setForeground(skin.danger());
        }
        hintLabel = Theme.label("🐉 기룡이의 힌트  " + (gameId == null ? mission.hint() : games.getHint(gameId)),
                14, skin.accentText());

        addGameHeader("Java 코드와 개념 카드를 기억해 짝을 맞추세요.");
        // game2처럼 내용은 왼쪽에 붙이고 오른쪽 250px은 행성 풍경이 보이도록 비워 둔다.
        setBorder(Theme.padding(24, 34, 30, 34 + 250));
        JPanel title = panelCard();
        title.setLayout(new BorderLayout(12, 0));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        JPanel titleWords = new JPanel();
        titleWords.setOpaque(false);
        titleWords.setLayout(new BoxLayout(titleWords, BoxLayout.Y_AXIS));
        JLabel heading = Theme.heading("개념 카드 짝 맞추기");
        heading.setForeground(skin.ink());
        titleWords.add(heading);
        titleWords.add(Box.createVerticalStrut(4));
        titleWords.add(Theme.label("카드 두 장을 뒤집어 Java 개념의 짝을 찾아보세요.", 12, skin.muted()));
        title.add(titleWords, BorderLayout.CENTER);
        JPanel difficultyPicker = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        difficultyPicker.setOpaque(false);
        JButton easyButton = difficultyButton("쉬움 · 2×2", !challenge);
        JButton challengeButton = difficultyButton("도전 · 4×4", challenge);
        easyButton.addActionListener(event -> {
            if (challenge) frame.showGame(mission, false);
        });
        challengeButton.addActionListener(event -> {
            if (!challenge) frame.showGame(mission, true);
        });
        difficultyPicker.add(easyButton);
        difficultyPicker.add(challengeButton);
        title.add(difficultyPicker, BorderLayout.NORTH);
        JPanel titleFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titleFooter.setOpaque(false);
        titleFooter.add(progress);
        title.add(titleFooter, BorderLayout.SOUTH);
        add(title);
        add(Box.createVerticalStrut(12));

        int columns = deck.size() == 16 ? 4 : 2;
        int rows = (deck.size() + columns - 1) / columns;
        JPanel grid = new JPanel(new GridLayout(rows, columns, 12, 12));
        grid.setOpaque(false);
        grid.setPreferredSize(new Dimension(900, challenge ? 390 : 340));
        grid.setMinimumSize(new Dimension(720, challenge ? 360 : 320));
        grid.setMaximumSize(new Dimension(1100, challenge ? 430 : 370));
        for (Card card : deck) {
            MemoryCardButton button = new MemoryCardButton();
            button.setText("?");
            button.setUI(new BasicButtonUI());
            button.setFont(new Font("Malgun Gothic", Font.BOLD, 29));
            button.setForeground(skin.cardBackInk());
            button.setBackground(skin.cardBack());
            button.setOpaque(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(skin.cardBackBorder(), 2),
                    BorderFactory.createEmptyBorder(12, 10, 12, 10)));
            button.setFocusPainted(false);
            button.setToolTipText("뒤집어서 카드 내용을 확인하세요.");
            button.addActionListener(event -> reveal(card, button));
            buttons.add(button);
            grid.add(button);
        }
        JPanel center = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        center.setOpaque(false);
        center.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.setMaximumSize(new Dimension(Integer.MAX_VALUE, challenge ? 410 : 360));
        center.add(grid);
        add(center);
        add(Box.createVerticalStrut(12));
        feedback.setAlignmentX(LEFT_ALIGNMENT);
        add(feedback);
        add(Box.createVerticalStrut(10));
        JPanel hint = panelCard();
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        hint.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        hint.add(hintLabel);
        add(hint);
    }

    private JButton difficultyButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setOpaque(true);
        button.setBackground(selected ? skin.chipSelected() : skin.chipIdle());
        button.setForeground(selected ? skin.accentText() : skin.muted());
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 10));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(selected ? skin.chipSelectedBorder() : skin.line()),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        button.setFocusPainted(false);
        return button;
    }

    private void reveal(Card card, JButton button) {
        if (locked || !button.isEnabled() || card == firstCard) {
            return;
        }
        if (firstCard == null) {
            firstCard = card;
            firstButton = button;
            flipCard(card, button, null);
            return;
        }
        locked = true;
        flipCard(card, button, () -> resolvePair(card, button));
    }

    private void resolvePair(Card second, JButton secondButton) {
        boolean correct;
        try {
            correct = games.submitAnswer(gameId, questionId, firstCard.id + "," + second.id);
        } catch (RuntimeException exception) {
            // 오래된 화면의 제출 등 백엔드가 거부한 선택은 오답처럼 다시 덮는다.
            correct = false;
        }
        if (correct) {
            firstButton.setBackground(skin.cardMatched());
            secondButton.setBackground(skin.cardMatched());
            firstButton.setEnabled(false);
            secondButton.setEnabled(false);
            matched++;
            progress.setText("찾은 짝 " + matched + " / " + (deck.size() / 2));
            feedback.setText("짝을 찾았어요! " + games.getExplanation(gameId));
            feedback.setForeground(skin.success());
            locked = false;
            clearFirst();
            Question next = games.nextQuestion(gameId);
            hintLabel.setText("🐉 기룡이의 힌트  " + games.getHint(gameId));
            if (next != null) {
                questionId = next.questionId();
            } else {
                finishGame();
            }
        } else {
            feedback.setText("아직 짝이 아니에요. 카드를 기억해 두세요!");
            feedback.setForeground(skin.danger());
            mismatchTimer = new Timer(850, event -> {
                int[] pending = {2};
                Runnable oneHidden = () -> {
                    pending[0]--;
                    if (pending[0] == 0) {
                        clearFirst();
                        locked = false;
                    }
                };
                flipCard(firstCard, firstButton, oneHidden,
                        () -> hideFace(firstCard, firstButton));
                flipCard(second, secondButton, oneHidden,
                        () -> hideFace(second, secondButton));
                mismatchTimer.stop();
            });
            mismatchTimer.setRepeats(false);
            mismatchTimer.start();
        }
    }

    private void flipCard(Card card, JButton button, Runnable finished) {
        flipCard(card, button, finished, () -> showFace(card, button));
    }

    private void flipCard(Card card, JButton button, Runnable finished, Runnable atHalfway) {
        if (button instanceof MemoryCardButton memoryCard) {
            memoryCard.flip(atHalfway, finished);
        } else {
            atHalfway.run();
            if (finished != null) finished.run();
        }
    }

    private void showFace(Card card, JButton button) {
        String prefix = card.isCode ? "<b>코드</b><br>" : "<b>뜻</b><br>";
        button.setText("<html><center>" + prefix + escape(card.text) + "</center></html>");
        button.setFont(new Font(card.isCode ? Font.MONOSPACED : "Malgun Gothic", Font.PLAIN, 14));
        button.setForeground(skin.cardFaceInk());
        button.setBackground(skin.cardFace());
        button.setToolTipText(card.text);
    }

    private void hideFace(Card card, JButton button) {
        if (card == null || button == null || !button.isEnabled()) {
            return;
        }
        button.setText("?");
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 29));
        button.setForeground(skin.cardBackInk());
        button.setBackground(skin.cardBack());
        button.setToolTipText("뒤집어서 카드 내용을 확인하세요.");
    }

    private void clearFirst() {
        firstCard = null;
        firstButton = null;
    }

    /** 결과 저장 실패 시 같은 gameId로 재시도한다 (interface-v1 오류 규칙). */
    private void finishGame() {
        while (true) {
            try {
                GameResult result = games.endGame(gameId);
                ended = true;
                completeWithChallenge(result.finalScore(), result.stars(), challenge);
                return;
            } catch (IOException exception) {
                int retry = JOptionPane.showConfirmDialog(frame,
                        "결과를 저장하지 못했어요: " + exception.getMessage() + "\n다시 시도할까요?",
                        "저장 실패", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
                if (retry != JOptionPane.YES_OPTION) return;
            }
        }
    }

    @Override
    void stopGame() {
        if (gameId != null && !ended) {
            ended = true;
            try {
                games.abortGame(gameId);
            } catch (IOException | IllegalStateException exception) {
                System.err.println("카드 게임 중단 기록을 저장하지 못했습니다: " + exception.getMessage());
            }
        }
        if (mismatchTimer != null) {
            mismatchTimer.stop();
        }
        for (JButton button : buttons) {
            if (button instanceof MemoryCardButton memoryCard) memoryCard.stopFlip();
        }
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class MemoryCardButton extends JButton {
        private double scaleX = 1d;
        private Timer flipTimer;

        void flip(Runnable swapFace, Runnable finished) {
            stopFlip();
            final long startedAt = System.currentTimeMillis();
            final boolean[] swapped = {false};
            flipTimer = new Timer(16, event -> {
                double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / 300d);
                scaleX = Math.max(.06d, Math.abs(1d - 2d * progress));
                if (!swapped[0] && progress >= .5d) {
                    swapped[0] = true;
                    swapFace.run();
                }
                repaint();
                if (progress >= 1d) {
                    scaleX = 1d;
                    flipTimer.stop();
                    repaint();
                    if (finished != null) finished.run();
                }
            });
            flipTimer.start();
        }

        void stopFlip() {
            if (flipTimer != null) {
                flipTimer.stop();
                flipTimer = null;
                scaleX = 1d;
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(getWidth() / 2d, 0);
            g.scale(scaleX, 1d);
            g.translate(-getWidth() / 2d, 0);
            super.paintComponent(g);
            g.dispose();
        }
    }

    /** id는 백엔드 카드 ID. 짝 정보는 백엔드만 안다. */
    private record Card(String id, String text, boolean isCode) { }
}
