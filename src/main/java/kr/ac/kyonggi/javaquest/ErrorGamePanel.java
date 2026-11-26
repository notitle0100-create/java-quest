package kr.ac.kyonggi.javaquest;

import errorgame.controller.ErrorGameManager;
import errorgame.data.QuestionManager;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import teamapi.v1.Game;
import teamapi.v1.GameResult;
import teamapi.v1.GameService;
import teamapi.v1.Question;
import teamapi.v1.QuestionType;

/**
 * 문제 표시와 버튼 처리만 담당하고, 채점과 결과 계산은 GameService에 맡긴다.
 *
 * <p>화면 배치(큰 O/X 버튼, 오른쪽 열의 캐릭터·말풍선·해설 상자)는 팀원의 huon-story-ending 브랜치 것을 바탕으로 했고,
 * 색은 다른 게임과 같이 월드별 화면 옷({@link PlanetSkin})의 어두운 유리 카드·글씨색을 따른다.
 */
final class ErrorGamePanel extends GamePanelBase {
    private final String world;
    private final JTextArea prompt = new JTextArea(2, 20);
    private final JLabel code = codeLabel("", 29f);
    private final JTextArea answer = codeArea("", true);
    private final JScrollPane codeScroll = codeScroll(code);
    private final JTextArea feedback = new JTextArea(4, 22);
    private final CardLayout answerLayout = new CardLayout();
    private final JPanel answers = new JPanel(answerLayout);
    private final JButton yes = skin.ghostButton("O");
    private final JButton no = skin.ghostButton("X");
    private final JButton submit = skin.ghostButton("답안 제출");
    private final JButton next = skin.ghostButton("다음 문제");
    private final JLabel mascotLine = Theme.label("", 18, skin.accentText());
    private final JLabel resultLabel = Theme.label("해설", 21, skin.accentText());
    private GameService game;
    private String gameId;
    private Question question;
    private boolean closed;

    ErrorGamePanel(JavaQuestFrame frame, LearningService service, Mission mission) {
        super(frame, service, mission);
        world = JourneyMapPanel.WORLD_NAMES[mission.chapterNumber() - 1];

        addGameHeader();

        for (JTextArea area : new JTextArea[]{prompt, answer, feedback}) {
            // 왼쪽 문제 상자(문제·코드·답)는 1.2배 키우고 굵게 쓴다. 해설은 그대로.
            area.setFont(area.getFont().deriveFont(area == feedback ? Font.PLAIN : Font.BOLD, area == feedback ? 20f : 29f));
            // 문제 문장과 해설은 위 제목 글씨와 왼쪽 선을 맞추고, 코드 상자는 안쪽 여백을 둔다.
            area.setMargin(area == answer ? new Insets(6, 8, 6, 8) : new Insets(6, 0, 6, 0));
        }
        code.setFont(code.getFont().deriveFont(Font.BOLD));
        accentButton(next, 22f);
        accentButton(submit, 22f);
        accentButton(yes, 46f);
        accentButton(no, 46f);
        // O는 초록, X는 빨강으로 칠해 한눈에 구분되게 한다.
        yes.setBackground(new Color(30, 140, 98));
        no.setBackground(new Color(198, 64, 74));

        // 왼쪽 큰 카드: 진행 · 문제 · 코드 · 답 선택.
        // 문제 상자: 뒤의 행성이 비치지 않도록 불투명한 짙은 남색 바탕에 행성 색 테두리를 둔다.
        Color accent = PlanetBadge.color(mission.chapterNumber());
        Color brightAccent = JourneyMapPanel.ACCENT[Math.max(1, Math.min(JourneyMapPanel.WORLD_NAMES.length, mission.chapterNumber())) - 1];
        JPanel card = new JPanel(new BorderLayout(0, 14)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(9, 14, 36));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g.setColor(accent);
                g.setStroke(new BasicStroke(3f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 24, 24);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(Theme.padding(20, 22, 20, 22));
        prompt.setForeground(Color.WHITE);
        code.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brightAccent, 2), Theme.padding(12, 14, 12, 14)));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        configureText(prompt);
        prompt.setForeground(Color.WHITE);
        JScrollPane promptScroll = new JScrollPane(prompt);
        promptScroll.setOpaque(false);
        promptScroll.getViewport().setOpaque(false);
        promptScroll.setBorder(BorderFactory.createEmptyBorder());
        top.add(promptScroll, BorderLayout.CENTER);
        card.add(top, BorderLayout.NORTH);
        card.add(codeScroll, BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(0, 10));
        controls.setOpaque(false);
        JPanel choices = new JPanel(new GridLayout(1, 2, 16, 0));
        choices.setOpaque(false);
        for (JButton button : new JButton[]{yes, no})
            button.setPreferredSize(new Dimension(140, 96));
        yes.getAccessibleContext().setAccessibleName("O · 맞다");
        no.getAccessibleContext().setAccessibleName("X · 아니다");
        choices.add(yes);
        choices.add(no);
        answers.add(choices, "ox");
        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setOpaque(false);
        answer.setRows(2);
        input.add(framed(answer, 92), BorderLayout.CENTER);
        input.add(submit, BorderLayout.EAST);
        answers.add(input, "text");
        answers.setOpaque(false);
        controls.add(answers, BorderLayout.NORTH);
        card.add(controls, BorderLayout.SOUTH);

        // 오른쪽 열: 위에 말풍선을 단 월드 캐릭터, 그 아래 해설 상자, 맨 아래 다음 문제.
        JPanel companion = new JPanel(new BorderLayout(0, 8));
        companion.setOpaque(false);
        companion.setPreferredSize(new Dimension(290, 430));
        JPanel explanation = panelCard();
        explanation.setLayout(new BorderLayout(0, 6));
        explanation.setBorder(Theme.padding(12, 14, 12, 14));
        resultLabel.setFont(resultLabel.getFont().deriveFont(Font.BOLD, 21f));
        explanation.add(resultLabel, BorderLayout.NORTH);
        configureText(feedback);
        JScrollPane explanationScroll = new JScrollPane(feedback);
        explanationScroll.setOpaque(false);
        explanationScroll.getViewport().setOpaque(false);
        explanationScroll.setBorder(BorderFactory.createEmptyBorder());
        explanation.add(explanationScroll, BorderLayout.CENTER);
        JPanel character = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Theme.drawCharacter((Graphics2D) graphics, mission.chapterNumber(),
                        8, 8, getWidth() - 16, getHeight() - 16);
            }
        };
        character.setOpaque(false);
        mascotLine.setFont(mascotLine.getFont().deriveFont(Font.BOLD, 22f));
        mascotLine.setForeground(BUBBLE_INK);
        JPanel mascot = new JPanel(new BorderLayout());
        mascot.setOpaque(false);
        mascot.add(new SpeechBubble(mascotLine), BorderLayout.NORTH);
        mascot.add(character, BorderLayout.CENTER);
        companion.add(mascot, BorderLayout.CENTER);
        JPanel below = new JPanel(new BorderLayout(0, 8));
        below.setOpaque(false);
        below.add(explanation, BorderLayout.CENTER);
        below.add(next, BorderLayout.SOUTH);
        companion.add(below, BorderLayout.SOUTH);

        JPanel layout = new JPanel(new BorderLayout(14, 0));
        layout.setOpaque(false);
        layout.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        JPanel questionColumn = new JPanel(new BorderLayout());
        questionColumn.setOpaque(false);
        // 창이 커져도 코드와 답안은 머리글 바로 아래에 붙여 둔다.
        questionColumn.add(card, BorderLayout.CENTER);
        layout.add(questionColumn, BorderLayout.CENTER);
        layout.add(companion, BorderLayout.EAST);
        add(layout);
        brightText(yes, no, submit, next);

        yes.addActionListener(event -> submitAnswer("O"));
        no.addActionListener(event -> submitAnswer("X"));
        submit.addActionListener(event -> submitAnswer(answer.getText()));
        next.addActionListener(event -> advance());
        // Enter는 포커스가 있는 입력란이나 버튼에만 적용한다.
        bindEnter(answer, () -> submit.doClick(0));
        bindEnter(yes, () -> yes.doClick(0));
        bindEnter(no, () -> no.doClick(0));
        bindEnter(submit, () -> submit.doClick(0));
        bindEnter(next, () -> next.doClick(0));
        getActionMap().put("answer-o", oxAction("O"));
        getActionMap().put("answer-x", oxAction("X"));
        answer.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"), "insert-break");
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing())
                focusAnswer();
        });
        setAnswerEnabled(false);
        next.setEnabled(false);
        try {
            // 진행도 저장은 기존 LearningService가 맡는다. 별도 결과 파일을 만들지 않는다.
            game = new ErrorGameManager(new QuestionManager(Path.of("data/errorgame/stage2-questions.txt")),
                    (user, chapter) -> {
                        // 스테이지 접근은 월드맵이 이미 통제한다. 챕터 일치만 확인한다.
                        if (chapter != mission.chapterNumber())
                            throw new IllegalStateException("미션 정보가 일치하지 않습니다.");
                    }, result -> {});
            gameId = game.startGame(service.user().nickname(), mission.chapterNumber()).gameId();
            showQuestion(game.getCurrentQuestion(gameId));
        } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
            feedback.setText("게임을 시작할 수 없습니다. 프로젝트 루트와 문제 파일을 확인하세요.\n"
                    + failure.getMessage());
        }
    }

    private static void bindEnter(JComponent component, Runnable action) {
        component.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "game2-enter");
        component.getActionMap().put("game2-enter", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { action.run(); }
        });
    }

    private Action oxAction(String value) {
        return new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (question != null && question.type() == QuestionType.OX && yes.isEnabled())
                    submitAnswer(value);
            }
        };
    }

    private void focusAnswer() {
        if (question != null && yes.isEnabled())
            (question.type() == QuestionType.OX ? yes : answer).requestFocusInWindow();
    }

    private void configureText(JTextArea area) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(skin.ink());
    }

    /**
     * 코드·입력 상자를 월드 옷의 테두리색 선으로 감싼다. 긴 코드 한 줄이 화면 전체를 넓히지 않도록
     * 줄바꿈을 켜고, 상자가 요구하는 크기는 높이만 정해 둔다(가로는 카드가 주는 만큼).
     */
    private JScrollPane framed(JTextArea area, int height) {
        area.setLineWrap(true);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(skin.line()));
        scroll.setPreferredSize(new Dimension(100, height));
        return scroll;
    }

    /** 어두운 유리 버튼 바탕에 월드 포인트색을 섞고 테두리를 포인트색으로 칠한다. */
    private void accentButton(JButton button, float size) {
        Color base = button.getBackground();
        Color accent = skin.accent();
        button.setBackground(new Color(
                (base.getRed() * 65 + accent.getRed() * 35) / 100,
                (base.getGreen() * 65 + accent.getGreen() * 35) / 100,
                (base.getBlue() * 65 + accent.getBlue() * 35) / 100));
        button.setForeground(skin.ink());
        button.setFont(button.getFont().deriveFont(Font.BOLD, size));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent), BorderFactory.createEmptyBorder(9, 15, 9, 15)));
    }

    /** 비활성일 때도 글씨를 밝게 유지한다(기본 Swing은 배경색 기준으로 어둡게 칠함). */
    private void brightText(JButton... buttons) {
        for (JButton button : buttons) {
            button.setUI(new BasicButtonUI() {
                @Override
                protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String txt) {
                    g.setColor(b.getModel().isEnabled() ? b.getForeground() : skin.muted());
                    g.setFont(b.getFont());
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(txt, textRect.x, textRect.y + fm.getAscent());
                }
            });
        }
    }

    private void showQuestion(Question value) {
        mascotLine.setText(switch (mission.chapterNumber()) {
            case 1 -> "여기서 첫발을 떼자!";
            case 2 -> "달에서도 한 줄씩!";
            case 3 -> "배운 걸 연결해 보자!";
            default -> "마지막 대결을 준비하자!";
        });
        question = value;
        prompt.setText(value.prompt());
        prompt.setCaretPosition(0);
        setCodeText(code, value.code());
        int rows = Math.max(2, Math.min(7, value.code().split("\n", -1).length));
        int lineHeight = code.getFontMetrics(code.getFont()).getHeight();
        Insets padding = code.getInsets();
        codeScroll.setPreferredSize(new Dimension(100, rows * lineHeight + padding.top + padding.bottom + 2));
        answer.setText("");
        showResult("해설", skin.accentText(), "답을 제출하면 해설이 표시됩니다.");
        answerLayout.show(answers, value.type() == QuestionType.OX ? "ox" : "text");
        next.setEnabled(false);
        setAnswerEnabled(true);
        focusAnswer();
    }

    private void showResult(String title, Color color, String text) {
        resultLabel.setText(title);
        resultLabel.setForeground(color);
        feedback.setText(text);
        feedback.setCaretPosition(0);
    }

    private void setAnswerEnabled(boolean enabled) {
        boolean ox = enabled && question != null && question.type() == QuestionType.OX;
        InputMap shortcuts = getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        KeyStroke o = KeyStroke.getKeyStroke("pressed O");
        KeyStroke x = KeyStroke.getKeyStroke("pressed X");
        if (ox) {
            shortcuts.put(o, "answer-o");
            shortcuts.put(x, "answer-x");
        } else {
            shortcuts.remove(o);
            shortcuts.remove(x);
        }
        yes.setEnabled(enabled);
        no.setEnabled(enabled);
        submit.setEnabled(enabled);
        answer.setEditable(enabled);
    }

    private void submitAnswer(String value) {
        if (closed || question == null || next.isEnabled()) return;
        if (value.isBlank()) {
            feedback.setText("답을 입력해 주세요.");
            return;
        }
        try {
            boolean correct = game.submitAnswer(gameId, question.questionId(), value);
            mascotLine.setText(correct ? "좋아, 길이 보인다!" : "해설부터 읽어 보자!");
            setAnswerEnabled(false);
            showResult(correct ? "정답 · 해설" : "오답 · 해설", correct ? skin.success() : skin.danger(),
                    game.getExplanation(gameId));
            Game state = game.getGame(gameId);
            next.setText(state.answeredCount() == state.totalQuestionCount() ? "결과 보기" : "다음 문제");
            next.setEnabled(true);
            next.requestFocusInWindow();
        } catch (IllegalArgumentException failure) {
            feedback.setText(failure.getMessage());
        }
    }

    private void advance() {
        if (closed || !next.isEnabled()) return;
        next.setEnabled(false);
        Question following = game.nextQuestion(gameId);
        if (following != null) {
            showQuestion(following);
            return;
        }
        closed = true;
        try {
            GameResult result = game.endGame(gameId);
            if (result.cleared()) {
                complete(result.finalScore(), result.stars());
            } else {
                showResult("미클리어", skin.danger(),
                        "%d점 · 정답 %d / %d\n월드맵에서 다시 도전하세요."
                                .formatted(result.finalScore(), result.correctCount(), result.totalQuestionCount()));
            }
        } catch (IOException failure) {
            feedback.setText("결과를 처리하지 못했습니다.");
        }
    }

    @Override
    void stopGame() {
        if (closed || gameId == null) return;
        closed = true;
        try {
            game.abortGame(gameId);
        } catch (IOException failure) {
            System.err.println("Game 2 중도 종료 처리 실패: " + failure.getMessage());
        }
    }
}
