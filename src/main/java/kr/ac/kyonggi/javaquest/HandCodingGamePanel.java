package kr.ac.kyonggi.javaquest;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicProgressBarUI;
import teamapi.v1.*;

final class HandCodingGamePanel extends GamePanelBase {
    private GameService gameService;
    private String currentGameId;
    private Question currentQuestion;

    private JTextArea gameProblemArea;
    private JTextArea gameResultArea;
    private JTextArea gameCodeArea;
    private JTextField gameInputField;
    private JButton gameSubmitButton;
    private JButton gameCompileButton;
    private JButton gameNextButton;
    private JLabel gameMessageLabel;
    private JLabel gameGaugeLabel;
    private JProgressBar gameGaugeBar;
    private boolean lastAnswerCorrect;

    HandCodingGamePanel(JavaQuestFrame frame, LearningService service, Mission mission) {
        super(frame, service, mission);
        try {
            List<Question> questions = loadQuestions();
            gameService = new HandCodingGameService(questions);
            setupGameUI();
            startGame();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "게임 로드 실패: " + e.getMessage());
        }
    }

    private List<Question> loadQuestions() throws IOException {
        List<Question> questions = new ArrayList<>();
        Path path = Paths.get("data/questions.txt");

        if (!Files.exists(path)) {
            throw new FileNotFoundException("data/questions.txt를 찾을 수 없습니다");
        }

        BufferedReader reader = Files.newBufferedReader(path);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;

            String[] parts = line.split("\\|");
            if (parts.length < 4) continue;

            String questionId = parts[0].trim();
            QuestionType type = QuestionType.valueOf(parts[1].trim());
            String prompt = parts[2].trim().replace("\\n", "\n");
            String code = parts[3].trim();

            Question question = new Question(questionId, type, prompt, code, Collections.emptyList());
            questions.add(question);
        }
        reader.close();
        return questions;
    }

    private void setupGameUI() {
        // 공용 게임 헤더(← 월드맵 · STAGE · 제목 · 설명). 배경은 skin.paintBackground가 그린다.
        addGameHeader("Java 코드를 직접 작성하여 문제를 풀어요.");
        // game2처럼 내용은 왼쪽에 붙이고 오른쪽 250px은 행성 풍경이 보이도록 비워 둔다.
        setBorder(Theme.padding(24, 34, 30, 34 + 250));

        add(gaugeRow());
        add(Box.createVerticalStrut(14));

        // 중앙: 문제 | 코드 입력 (2열)
        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);
        columns.setAlignmentX(Component.LEFT_ALIGNMENT);
        columns.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        gameProblemArea = glassTextArea(false, false);
        columns.add(sectionCard("📌 문제", gameProblemArea));

        gameCodeArea = codeArea("", true);
        gameCodeArea.setLineWrap(true);
        gameInputField = new JTextField();
        styleInputField(gameInputField);
        JPanel codeBody = new JPanel(new BorderLayout(0, 10));
        codeBody.setOpaque(false);
        codeBody.add(new JScrollPane(gameCodeArea), BorderLayout.CENTER);
        codeBody.add(inputRow(), BorderLayout.SOUTH);
        columns.add(sectionCard("💻 코드 입력", codeBody));

        add(columns);
        add(Box.createVerticalStrut(14));

        // 버튼 줄
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        gameCompileButton = skin.ghostButton("🔨 컴파일");
        gameSubmitButton = filledButton("✓ 정답 확인", true);
        gameNextButton = filledButton("다음 ▶", false);
        gameNextButton.setEnabled(false);
        gameMessageLabel = new JLabel("");
        gameMessageLabel.setFont(new Font("Dialog", Font.BOLD, 13));
        gameMessageLabel.setForeground(skin.ink());
        buttons.add(gameCompileButton);
        buttons.add(gameSubmitButton);
        buttons.add(gameNextButton);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(gameMessageLabel);
        add(buttons);
        add(Box.createVerticalStrut(12));

        // 실행 결과
        gameResultArea = glassTextArea(false, true);
        JPanel resultCard = sectionCard("🖨 실행 결과", gameResultArea);
        resultCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        add(resultCard);

        gameCompileButton.addActionListener(e -> compileButtonClicked());
        gameSubmitButton.addActionListener(e -> submitButtonClicked());
        gameNextButton.addActionListener(e -> nextButtonClicked());
    }

    /** 게이지 바 줄. */
    private JPanel gaugeRow() {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel title = new JLabel("게이지");
        title.setFont(new Font("Dialog", Font.BOLD, 12));
        title.setForeground(skin.accent());
        gameGaugeBar = new JProgressBar(0, 100);
        gameGaugeBar.setValue(50);
        gameGaugeBar.setBorderPainted(false);
        gameGaugeBar.setForeground(skin.accent());
        gameGaugeBar.setBackground(skin.codeBackground());
        gameGaugeBar.setUI(new BasicProgressBarUI());
        gameGaugeLabel = new JLabel("50 / 100");
        gameGaugeLabel.setFont(new Font("Dialog", Font.BOLD, 13));
        gameGaugeLabel.setForeground(skin.ink());
        row.add(title, BorderLayout.WEST);
        row.add(gameGaugeBar, BorderLayout.CENTER);
        row.add(gameGaugeLabel, BorderLayout.EAST);
        return row;
    }

    /** 입력값 한 줄. */
    private JPanel inputRow() {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel label = new JLabel("⌨ 입력값");
        label.setFont(new Font("Dialog", Font.BOLD, 13));
        label.setForeground(skin.accent());
        row.add(label, BorderLayout.WEST);
        row.add(gameInputField, BorderLayout.CENTER);
        return row;
    }

    /** 제목 + 본문을 담는 글래스 카드(skin.card()). */
    private JPanel sectionCard(String title, Component body) {
        JPanel card = panelCard();
        card.setLayout(new BorderLayout(0, 10));
        JLabel label = new JLabel(title);
        label.setFont(new Font("Dialog", Font.BOLD, 14));
        label.setForeground(skin.ink());
        card.add(label, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** 글래스 위에 올리는 투명 텍스트 영역(문제·결과용). */
    private JTextArea glassTextArea(boolean editable, boolean mono) {
        JTextArea area = new JTextArea();
        area.setEditable(editable);
        area.setOpaque(false);
        area.setForeground(mono ? skin.codeInk() : skin.ink());
        area.setFont(mono
                ? new Font(Font.MONOSPACED, Font.PLAIN, 13)
                : new Font("Dialog", Font.PLAIN, 13));
        area.setLineWrap(true);
        area.setWrapStyleWord(!mono);
        return area;
    }

    /** 채워진 버튼. Theme.button(BasicButtonUI) 기반이라 모든 OS/챕터에서 배경·글자색이 칠해진다. */
    private JButton filledButton(String text, boolean primary) {
        JButton button = Theme.button(text);
        button.setBackground(skin.cardBack());
        button.setForeground(skin.cardBackInk());
        // 비활성일 때 Swing 기본은 배경색 기준으로 어둡게 칠하므로, 밝은 글자색을 직접 지정
        button.setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String txt) {
                g.setColor(b.getModel().isEnabled() ? b.getForeground() : skin.cardBackInk());
                g.setFont(b.getFont());
                FontMetrics fm = g.getFontMetrics();
                g.drawString(txt, textRect.x, textRect.y + fm.getAscent());
            }
        });
        if (primary) {
            button.setBorderPainted(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(skin.accent(), 2),
                    BorderFactory.createEmptyBorder(9, 18, 9, 18)));
        } else {
            button.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 18));
        }
        return button;
    }

    private void styleInputField(JTextField field) {
        field.setBackground(skin.codeBackground());
        field.setForeground(skin.codeInk());
        field.setCaretColor(skin.codeInk());
        field.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(skin.line()),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    }

    private void startGame() {
        try {
            Game game = gameService.startGame("player", 1);
            currentGameId = game.gameId();
            currentQuestion = gameService.getCurrentQuestion(currentGameId);
            updateGameScreen();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "게임 시작 오류: " + e.getMessage());
        }
    }

    private boolean codeNeedsInput(String code) {
        return code.contains("Scanner") || code.contains("nextLine") || code.contains("nextInt");
    }

    private void compileButtonClicked() {
        String code = gameCodeArea.getText();
        if (code.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "코드를 입력하세요!");
            return;
        }

        String userInput = gameInputField.getText().trim();
        // 입력 필요한 코드인데 입력칸이 비면 정답확인과 동일하게 안내 (멈춤 방지)
        if (userInput.isEmpty() && codeNeedsInput(code)) {
            JOptionPane.showMessageDialog(this,
                "이 문제는 입력이 필요해요.\n가운데 입력칸에 입력값을 넣고 다시 눌러주세요.");
            return;
        }

        gameCompileButton.setEnabled(false);
        gameCompileButton.setText("⏳ 실행 중...");
        gameResultArea.setText("");
        SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                if (!userInput.isEmpty()) {
                    return ((HandCodingGameService) gameService).compileAndExecute(code, userInput);
                } else {
                    return ((HandCodingGameService) gameService).compileAndExecute(code);
                }
            }

            @Override
            protected void done() {
                try {
                    String result = get();
                    gameResultArea.setText(result);
                    gameMessageLabel.setText("✅ 실행 성공");
                    gameMessageLabel.setForeground(skin.success());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(HandCodingGamePanel.this,
                        ex.getMessage(), "컴파일 오류", JOptionPane.ERROR_MESSAGE);
                    gameResultArea.setText("");
                    gameMessageLabel.setText("❌ 컴파일 오류");
                    gameMessageLabel.setForeground(skin.danger());
                } finally {
                    gameCompileButton.setEnabled(true);
                    gameCompileButton.setText("🔨 컴파일");
                }
            }
        };
        worker.execute();
    }

    private void submitButtonClicked() {
        String code = gameCodeArea.getText();
        if (code.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "코드를 입력하세요!");
            return;
        }

        gameSubmitButton.setEnabled(false);

        String userInput = gameInputField.getText().trim();
        SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return ((HandCodingGameService) gameService).submitAnswer(
                    currentGameId,
                    currentQuestion.questionId(),
                    code,
                    userInput
                );
            }

            @Override
            protected void done() {
                try {
                    boolean isCorrect = get();
                    String explanation = gameService.getExplanation(currentGameId);

                    lastAnswerCorrect = isCorrect;

                    if (isCorrect) {
                        gameMessageLabel.setText("✅ 정답입니다! (+10점) - 다음으로 넘어가세요");
                        gameMessageLabel.setForeground(skin.success());
                        gameNextButton.setText("다음 ▶");
                        gameNextButton.setEnabled(true);
                        gameSubmitButton.setEnabled(false);
                    } else {
                        gameMessageLabel.setText("❌ 오답입니다 (-10점) - 건너뛰거나 다시 시도하세요");
                        gameMessageLabel.setForeground(skin.danger());
                        gameNextButton.setText("⏭ 건너뛰기");
                        gameNextButton.setEnabled(true);
                        gameSubmitButton.setEnabled(true);
                    }

                    updateGameScreen();

                    int currentGauge = ((HandCodingGameService) gameService).getSessionGauge(currentGameId);
                    if (currentGauge <= 0) {
                        JOptionPane.showMessageDialog(HandCodingGamePanel.this,
                            "게이지가 0이 되면 게임을 종료합니다.",
                            "게임 종료", JOptionPane.INFORMATION_MESSAGE);
                        try {
                            gameService.endGame(currentGameId);
                            complete(1000, 3);
                        } catch (IOException ex) {
                            ex.printStackTrace();
                        }
                        return;
                    }

                    JOptionPane.showMessageDialog(HandCodingGamePanel.this,
                        explanation, "채점 결과", JOptionPane.INFORMATION_MESSAGE);

                } catch (Exception ex) {
                    gameMessageLabel.setText("❌ 오류: " + ex.getMessage());
                    gameMessageLabel.setForeground(skin.danger());
                    gameSubmitButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void nextButtonClicked() {
        try {
            if (!lastAnswerCorrect) {
                ((HandCodingGameService) gameService).applySkipPenalty(currentGameId);
                int currentGauge = ((HandCodingGameService) gameService).getSessionGauge(currentGameId);
                if (currentGauge <= 0) {
                    JOptionPane.showMessageDialog(this,
                        "게이지가 0이 되면 게임을 종료합니다.",
                        "게임 종료", JOptionPane.INFORMATION_MESSAGE);
                    gameService.endGame(currentGameId);
                    complete(100, 1);
                    return;
                }
            }

            Question nextQuestion = gameService.nextQuestion(currentGameId);
            if (nextQuestion == null) {
                complete(1000, 3);
            } else {
                currentQuestion = nextQuestion;
                updateGameScreen();
                gameCodeArea.setText("");
                gameInputField.setText("");
                gameMessageLabel.setText("");
                gameSubmitButton.setEnabled(true);
                gameNextButton.setEnabled(false);
                gameResultArea.setText("");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "오류: " + ex.getMessage());
        }
    }

    private void updateGameScreen() {
        if (currentQuestion != null) {
            gameProblemArea.setText(currentQuestion.prompt());
        }

        try {
            Game game = gameService.getGame(currentGameId);
            int gauge = game.currentScore();
            gameGaugeBar.setValue(gauge);
            gameGaugeBar.setString(gauge + "/100");
            gameGaugeLabel.setText(gauge + "/100");
        } catch (Exception e) {
            System.err.println("게이지 업데이트 실패: " + e.getMessage());
        }
    }
}
