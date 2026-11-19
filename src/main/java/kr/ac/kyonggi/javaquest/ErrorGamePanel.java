package kr.ac.kyonggi.javaquest;

import errorgame.controller.ErrorGameManager;
import errorgame.data.QuestionManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import teamapi.v1.Game;
import teamapi.v1.GameResult;
import teamapi.v1.GameService;
import teamapi.v1.Question;
import teamapi.v1.QuestionType;

/** 문제 표시와 버튼 처리만 담당하고, 채점과 결과 계산은 GameService에 맡긴다. */
final class ErrorGamePanel extends GamePanelBase {
    // 월드별 화면 전체와 카드에 서로 다른 팔레트를 적용한다.
    private record Style(String world, Color accent, Color paper) {}
    private static final Style[] STYLES = {
        new Style("지구", new Color(26, 102, 68), new Color(245, 252, 247)),
        new Style("달", new Color(46, 74, 137), new Color(246, 249, 255)),
        new Style("토성", new Color(91, 54, 141), new Color(251, 246, 255)),
        new Style("태양", new Color(145, 65, 24), new Color(255, 249, 235))
    };
    private final Style style;
    private final JLabel progress = Theme.label("", 14, skin.accentText());
    private final JTextArea prompt = new JTextArea(2, 30);
    private final JTextArea code = codeArea("", false);
    private final JTextArea answer = codeArea("", true);
    private final JTextArea feedback = new JTextArea(3, 30);
    private final CardLayout answerLayout = new CardLayout();
    private final JPanel answers = new JPanel(answerLayout);
    private final JButton yes = skin.ghostButton("O · 맞다");
    private final JButton no = skin.ghostButton("X · 아니다");
    private final JButton submit = skin.ghostButton("답안 제출");
    private final JButton next = skin.ghostButton("다음 문제");
    private GameService game;
    private String gameId;
    private Question question;
    private boolean closed;

    ErrorGamePanel(JavaQuestFrame frame, LearningService service, Mission mission) {
        super(frame, service, mission);
        style = STYLES[mission.chapterNumber() - 1];
        addGameHeader("20문제 · O/X 키로 선택 · Enter로 제출 / 다음 · Shift+Enter로 줄바꿈");

        // 헤더는 스킨 배경 위에 그대로 둔다(다른 게임과 동일한 스킨 글씨색).
        JPanel card = panelCard();
        card.setLayout(new BorderLayout(0, 12));
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        JPanel info = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        info.setOpaque(false);
        info.add(Theme.label("WORLD %02d · %s".formatted(mission.chapterNumber(), style.world()), 15, skin.accent()));
        progress.setForeground(skin.accentText());
        info.add(progress);
        top.add(info, BorderLayout.NORTH);
        configureText(prompt);
        top.add(prompt, BorderLayout.CENTER);
        card.add(top, BorderLayout.NORTH);
        code.setRows(6);
        card.add(new JScrollPane(code), BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(0, 10));
        controls.setOpaque(false);
        JPanel choices = new JPanel(new FlowLayout(FlowLayout.LEFT));
        choices.setOpaque(false);
        choices.add(yes);
        choices.add(no);
        answers.add(choices, "ox");
        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setOpaque(false);
        answer.setRows(2);
        input.add(new JScrollPane(answer), BorderLayout.CENTER);
        input.add(submit, BorderLayout.EAST);
        answers.add(input, "text");
        answers.setOpaque(false);
        controls.add(answers, BorderLayout.NORTH);
        configureText(feedback);
        // 해설 칸과 O/X 줄의 바탕이 기본 연회색이라 밝은 글씨가 안 보였다. 투명하게 해 스킨 배경이 비치게 한다(크기는 그대로).
        JScrollPane feedbackScroll = new JScrollPane(feedback);
        feedbackScroll.setOpaque(false);
        feedbackScroll.getViewport().setOpaque(false);
        feedbackScroll.setBorder(javax.swing.BorderFactory.createLineBorder(skin.line()));
        controls.add(feedbackScroll, BorderLayout.CENTER);
        controls.add(next, BorderLayout.SOUTH);
        card.add(controls, BorderLayout.SOUTH);
        // 문제 카드 오른쪽은 월드의 대표 풍경이 보이도록 비워 둔다.
        JPanel layout = new JPanel(new BorderLayout());
        layout.setOpaque(false);
        layout.setBorder(javax.swing.BorderFactory.createEmptyBorder(34, 0, 18, 0));
        layout.add(card, BorderLayout.CENTER);
        layout.add(Box.createHorizontalStrut(250), BorderLayout.EAST);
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
        question = value;
        Game state = game.getGame(gameId);
        progress.setText("문제 %d / %d  ·  정답 %d"
                .formatted(state.currentQuestionIndex() + 1, state.totalQuestionCount(), state.correctCount()));
        prompt.setText(switch (value.type()) {
            case OX -> "OX  |  ";
            case FILL_BLANK -> "빈칸  |  ";
            default -> "코드 수정  |  ";
        } + value.prompt());
        code.setText(value.code());
        code.setCaretPosition(0);
        answer.setText("");
        feedback.setText("답을 제출하면 해설이 표시됩니다.");
        answerLayout.show(answers, value.type() == QuestionType.OX ? "ox" : "text");
        next.setEnabled(false);
        setAnswerEnabled(true);
        focusAnswer();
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
            setAnswerEnabled(false);
            feedback.setText((correct ? "정답!\n" : "오답\n") + game.getExplanation(gameId));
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
                feedback.setText("미션 미완료 · %d점 · 정답 %d / %d\n월드맵으로 돌아가 다시 도전할 수 있어요."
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
