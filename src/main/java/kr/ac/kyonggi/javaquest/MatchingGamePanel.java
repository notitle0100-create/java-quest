package kr.ac.kyonggi.javaquest;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicButtonUI;
import teamapi.v1.Choice;
import teamapi.v1.GameResult;
import teamapi.v1.Question;

/** Memory-card game that pairs Java code with the concept it represents. */
final class MatchingGamePanel extends GamePanelBase {
    private static final int PREVIEW_MS = 10_000;
    private static final int MISMATCH_SHOW_MS = 3_000;
    private static final int FLIP_MS = 180;
    private static final int MIN_FACE_SIZE = 12;
    private static final String TITLE = "코드와 개념의 짝을 맞춰라!";
    /** 오른쪽 열 폭. game2(ErrorGamePanel)의 오른쪽 열과 맞춘다. 기룡이는 열에 남는 칸만큼 커진다. */
    private static final int SIDE_WIDTH = 290;

    private final boolean challenge;
    private final GiryongPanel mascot;
    private final List<Card> deck = new ArrayList<>();
    private final List<JButton> buttons = new ArrayList<>();
    private final Set<JButton> matchedButtons = new HashSet<>();
    private final JLabel feedback;
    private final JLabel progress;
    private final JLabel hintLabel;
    private Card firstCard;
    private JButton firstButton;
    private boolean locked;
    private int matched;
    private Timer mismatchTimer;
    private Timer previewTimer;
    private MatchingGameService games;
    private String gameId;
    private String questionId;
    private boolean ended;

    MatchingGamePanel(JavaQuestFrame frame, LearningService service, Mission mission, boolean challenge) {
        super(frame, service, mission);
        this.challenge = challenge;
        mascot = new GiryongPanel(mission, GiryongPanel.FIT);
        feedback = wrappedLabel("카드를 두 장씩 뒤집어 Java 개념의 짝을 찾아보세요.", skin.muted());
        progress = Theme.label("찾은 짝 0 / 2", 16, skin.accentText());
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
        hintLabel = wrappedLabel("🐉 기룡이의 힌트\n" + (gameId == null ? mission.hint() : games.getHint(gameId)),
                skin.success());

        addGameHeader("Java 코드와 개념 카드를 기억해 짝을 맞추세요.");

        // 제목 줄: 왼쪽 제목, 오른쪽 난이도 + 진행도.
        JPanel headerTools = new JPanel();
        headerTools.setOpaque(false);
        headerTools.setLayout(new BoxLayout(headerTools, BoxLayout.Y_AXIS));
        JPanel difficultyPicker = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        difficultyPicker.setOpaque(false);
        difficultyPicker.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JButton easyButton = difficultyButton("쉬움 · 2×2", !challenge);
        JButton challengeButton = difficultyButton("도전 · 2×4", challenge);
        easyButton.addActionListener(event -> {
            if (challenge)
                frame.showGame(mission, false);
        });
        challengeButton.addActionListener(event -> {
            if (!challenge)
                frame.showGame(mission, true);
        });
        difficultyPicker.add(easyButton);
        difficultyPicker.add(challengeButton);
        progress.setAlignmentX(Component.RIGHT_ALIGNMENT);
        headerTools.add(difficultyPicker);
        headerTools.add(Box.createVerticalStrut(8));
        headerTools.add(progress);
        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        JLabel heading = Theme.title(TITLE);
        heading.setForeground(skin.ink());
        titleRow.add(heading, BorderLayout.WEST);
        titleRow.add(headerTools, BorderLayout.EAST);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, titleRow.getPreferredSize().height));
        add(titleRow);
        add(Box.createVerticalStrut(14));

        int columns = deck.size() > 4 ? 4 : 2;
        int rows = (deck.size() + columns - 1) / columns;
        JPanel grid = new JPanel(new GridLayout(rows, columns, 14, 14));
        grid.setOpaque(false);
        grid.setPreferredSize(new Dimension(600, 420));
        for (Card card : deck) {
            MemoryCardButton button = new MemoryCardButton();
            button.setUI(new BasicButtonUI());
            button.setOpaque(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(skin.cardBackBorder(), 2),
                    BorderFactory.createEmptyBorder(12, 10, 12, 10)));
            button.setFocusPainted(false);
            hideFace(card, button);
            button.addActionListener(event -> reveal(card, button));
            buttons.add(button);
            grid.add(button);
        }
        JPanel board = panelCard();
        board.setLayout(new BorderLayout());
        board.add(grid, BorderLayout.CENTER);

        // 왼쪽: 카드판, 오른쪽: 기룡이(남는 높이를 모두 사용) + 멘트 + 힌트 (game2와 같은 배치).
        JPanel messages = new JPanel();
        messages.setOpaque(false);
        messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
        messages.add(messageCard(feedback));
        messages.add(Box.createVerticalStrut(10));
        messages.add(messageCard(hintLabel));
        JPanel side = new JPanel(new BorderLayout(0, 12));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(SIDE_WIDTH, 0));
        side.add(mascot, BorderLayout.CENTER);
        side.add(messages, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(24, 0));
        body.setOpaque(false);
        body.add(side, BorderLayout.EAST);
        body.add(board, BorderLayout.CENTER);
        add(body);

        if (gameId != null)
            startPreview();
    }

    private JPanel messageCard(JLabel label) {
        JPanel card = panelCard();
        card.setLayout(new BorderLayout());
        card.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(label, BorderLayout.CENTER);
        return card;
    }

    private JButton difficultyButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setOpaque(true);
        button.setBackground(selected ? skin.chipSelected() : skin.chipIdle());
        button.setForeground(selected ? skin.accentText() : skin.muted());
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 11));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(selected ? skin.chipSelectedBorder() : skin.line()),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        button.setFocusPainted(false);
        return button;
    }

    /** 시작 시 모든 카드를 PREVIEW_MS 동안 보여 준 뒤 뒤집는다. 그동안 클릭은 막는다. */
    private void startPreview() {
        locked = true;
        for (int i = 0; i < deck.size(); i++)
            showFace(deck.get(i), buttons.get(i));
        if (!buttons.isEmpty()) {
            // 생성 시점엔 카드 폭이 0이라 글자 맞춤이 안 되므로, 실제 크기가 정해지면 다시 그린다.
            buttons.get(0).addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent event) {
                    if (previewTimer == null || !previewTimer.isRunning())
                        return;
                    for (int i = 0; i < deck.size(); i++)
                        showFace(deck.get(i), buttons.get(i));
                }
            });
        }
        int[] secondsLeft = { PREVIEW_MS / 1000 };
        feedback.setText("카드를 기억하세요!  남은 시간 " + secondsLeft[0] + "초");
        feedback.setForeground(skin.accentText());
        previewTimer = new Timer(1000, event -> {
            if (--secondsLeft[0] > 0) {
                feedback.setText("카드를 기억하세요!  남은 시간 " + secondsLeft[0] + "초");
                return;
            }
            previewTimer.stop();
            feedback.setForeground(skin.muted());
            int[] pending = { deck.size() };
            for (int i = 0; i < deck.size(); i++) {
                Card card = deck.get(i);
                JButton button = buttons.get(i);
                flipCard(button, () -> {
                    if (--pending[0] == 0) {
                        feedback.setText("카드를 두 장씩 뒤집어 Java 개념의 짝을 찾아보세요.");
                        locked = false;
                    }
                }, () -> hideFace(card, button));
            }
        });
        previewTimer.start();
    }

    private void reveal(Card card, JButton button) {
        if (locked || matchedButtons.contains(button) || card == firstCard) {
            return;
        }
        if (firstCard == null) {
            firstCard = card;
            firstButton = button;
            flipCard(button, null, () -> showFace(card, button));
            return;
        }
        locked = true;
        flipCard(button, () -> resolvePair(card, button), () -> showFace(card, button));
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
            mascot.showHappy();
            // setEnabled(false)는 글자를 회색으로 흐리게 하므로, 활성 상태로 두고 집합으로 잠근다.
            for (JButton done : List.of(firstButton, secondButton)) {
                matchedButtons.add(done);
                done.setBackground(skin.cardMatched());
                done.setForeground(Color.WHITE);
                done.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(skin.success(), 3),
                        BorderFactory.createEmptyBorder(11, 9, 11, 9)));
            }
            matched++;
            progress.setText("찾은 짝 " + matched + " / " + (deck.size() / 2));
            feedback.setText("짝을 찾았어요! " + games.getExplanation(gameId));
            feedback.setForeground(skin.success());
            locked = false;
            clearFirst();
            Question next = games.nextQuestion(gameId);
            hintLabel.setText("🐉 기룡이의 힌트\n" + games.getHint(gameId));
            if (next != null) {
                questionId = next.questionId();
            } else {
                finishGame();
            }
        } else {
            mascot.showCry();
            feedback.setText("아직 짝이 아니에요. 카드를 기억해 두세요!");
            feedback.setForeground(skin.danger());
            mismatchTimer = new Timer(MISMATCH_SHOW_MS, event -> {
                int[] pending = { 2 };
                Runnable oneHidden = () -> {
                    if (--pending[0] == 0) {
                        clearFirst();
                        locked = false;
                    }
                };
                Card first = firstCard;
                JButton firstBtn = firstButton;
                flipCard(firstBtn, oneHidden, () -> hideFace(first, firstBtn));
                flipCard(secondButton, oneHidden, () -> hideFace(second, secondButton));
            });
            mismatchTimer.setRepeats(false);
            mismatchTimer.start();
        }
    }

    private void flipCard(JButton button, Runnable finished, Runnable atHalfway) {
        if (button instanceof MemoryCardButton memoryCard) {
            memoryCard.flip(atHalfway, finished);
        } else {
            atHalfway.run();
            if (finished != null)
                finished.run();
        }
    }

    private void showFace(Card card, JButton button) {
        String tag = card.isCode ? "CODE" : "개념";
        String tagColor = hex(card.isCode ? skin.accent() : skin.success());
        String prefix = "<span style='font-size:11px;color:" + tagColor + "'><b>" + tag + "</b></span><br>";
        String family = card.isCode ? Font.MONOSPACED : "Malgun Gothic";
        int baseSize = challenge ? 17 : 20;
        Font font = fitFont(button, family, baseSize, card.text);
        String text = card.text;
        if (longestWordWidth(button, font, text) > innerWidth(button)) {
            // 최소 크기로도 넘치면 . ( , 뒤에 보이지 않는 줄바꿈 자리(U+200B)를 넣고 다시 맞춘다.
            text = text.replace(".", ".​").replace("(", "(​").replace(",", ",​");
            font = fitFont(button, family, baseSize, text);
        }
        button.setText("<html><center>" + prefix + escape(text).replace("\n", "<br>") + "</center></html>");
        button.setFont(font);
        button.setForeground(card.isCode ? skin.codeInk() : skin.cardFaceInk());
        button.setBackground(card.isCode ? skin.codeBackground() : skin.cardFace());
        button.setToolTipText(card.text);
    }

    private void hideFace(Card card, JButton button) {
        if (card == null || button == null || matchedButtons.contains(button)) {
            return;
        }
        button.setText("?");
        button.setFont(new Font("Dialog", Font.BOLD, 36));
        button.setForeground(skin.cardBackInk());
        button.setBackground(skin.cardBack());
        button.setToolTipText("뒤집어서 카드 내용을 확인하세요.");
    }

    /** 공백 없이 가장 긴 덩어리가 카드 안쪽 폭에 들어갈 때까지 글자를 줄인다(최소 MIN_FACE_SIZE). */
    private static Font fitFont(JButton button, String family, int size, String text) {
        Font font = new Font(family, Font.BOLD, size);
        while (font.getSize() > MIN_FACE_SIZE && longestWordWidth(button, font, text) > innerWidth(button)) {
            font = new Font(family, Font.BOLD, font.getSize() - 1);
        }
        return font;
    }

    private static int longestWordWidth(JButton button, Font font, String text) {
        java.awt.FontMetrics metrics = button.getFontMetrics(font);
        int widest = 0;
        for (String word : text.split("[\\s​]+"))
            widest = Math.max(widest, metrics.stringWidth(word));
        return widest;
    }

    /** 카드 안쪽 폭. 아직 배치 전(폭 0)이면 줄이지 않도록 아주 큰 값을 돌려준다. */
    private static int innerWidth(JButton button) {
        if (button.getWidth() == 0)
            return Integer.MAX_VALUE;
        java.awt.Insets insets = button.getInsets();
        return button.getWidth() - insets.left - insets.right - 8;
    }

    /** 오른쪽 열 폭 안에서 줄바꿈되는 라벨. setText에 일반 문자열을 넘기면 HTML로 감싼다. */
    private static JLabel wrappedLabel(String text, Color color) {
        JLabel label = new JLabel() {
            @Override
            public void setText(String plain) {
                // Swing HTML은 CSS px를 4/3배로 그리므로 3/4를 곱해 실제 픽셀 폭에 맞춘다.
                super.setText(plain == null ? null
                        : "<html><body style='width:" + (SIDE_WIDTH - 44) * 3 / 4 + "px'>"
                                + escape(plain).replace("\n", "<br>") + "</body></html>");
            }
        };
        label.setFont(new Font("Malgun Gothic", Font.PLAIN, 16));
        label.setForeground(color);
        label.setText(text);
        return label;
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
                Timer celebration = new Timer(700,
                        event -> completeWithChallenge(result.finalScore(), result.stars(), challenge));
                celebration.setRepeats(false);
                celebration.start();
                return;
            } catch (IOException exception) {
                int retry = JOptionPane.showConfirmDialog(frame,
                        "결과를 저장하지 못했어요: " + exception.getMessage() + "\n다시 시도할까요?",
                        "저장 실패", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
                if (retry != JOptionPane.YES_OPTION)
                    return;
            }
        }
    }

    @Override
    void stopGame() {
        mascot.stop();
        if (gameId != null && !ended) {
            ended = true;
            try {
                games.abortGame(gameId);
            } catch (IOException | IllegalStateException exception) {
                System.err.println("카드 게임 중단 기록을 저장하지 못했습니다: " + exception.getMessage());
            }
        }
        if (mismatchTimer != null)
            mismatchTimer.stop();
        if (previewTimer != null)
            previewTimer.stop();
        for (JButton button : buttons) {
            if (button instanceof MemoryCardButton memoryCard)
                memoryCard.stopFlip();
        }
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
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
            final boolean[] swapped = { false };
            flipTimer = new Timer(16, event -> {
                double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / (double) FLIP_MS);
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
                    if (finished != null)
                        finished.run();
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
    private record Card(String id, String text, boolean isCode) {
    }
}
