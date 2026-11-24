package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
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
    private String lastFitSignature = "";
    private JTextArea gameResultArea;
    private JTextArea gameCodeArea;
    private JTextField gameInputField;
    private JButton gameSubmitButton;
    private JButton gameCompileButton;
    private JButton gameNextButton;
    private JLabel gameMessageLabel;
    private JProgressBar myHpBar, bossHpBar;
    private JLabel myHpLabel, bossHpLabel, myBubble, bossBubble;
    private CharacterView bossView;
    private boolean bossHurt;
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
        addGameHeader();
        setBorder(Theme.padding(10, 34, 14, 34));

        add(battleBand());
        add(Box.createVerticalStrut(8));

        // 중앙: 문제 | 코드 입력 (2열)
        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);
        columns.setAlignmentX(Component.LEFT_ALIGNMENT);
        columns.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        // 스크롤 없이 한 화면에 들어오도록 기본 높이는 작게 두고, 남는 높이를 이 칸이 모두 가져간다.
        columns.setPreferredSize(new Dimension(100, 240));
        columns.setMinimumSize(new Dimension(100, 160));

        gameProblemArea = glassTextArea(false, false);
        columns.add(sectionCard("📌 문제", gameProblemArea));
        gameProblemArea.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                fitProblemFont();
            }
        });

        gameCodeArea = flexibleCodeArea("", true);
        gameCodeArea.setLineWrap(true);
        gameCodeArea.setColumns(1);
        gameInputField = new JTextField();
        styleInputField(gameInputField);
        JPanel codeBody = new JPanel(new BorderLayout(0, 10));
        codeBody.setOpaque(false);
        codeBody.add(gameCodeArea, BorderLayout.CENTER);
        codeBody.add(inputRow(), BorderLayout.SOUTH);
        columns.add(sectionCard("💻 코드 입력", codeBody));

        add(columns);
        add(Box.createVerticalStrut(8));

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
        gameMessageLabel.setFont(new Font("Dialog", Font.BOLD, 18));
        gameMessageLabel.setForeground(skin.ink());
        buttons.add(gameCompileButton);
        buttons.add(gameSubmitButton);
        buttons.add(gameNextButton);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(gameMessageLabel);
        add(buttons);
        add(Box.createVerticalStrut(8));

        // 실행 결과
        gameResultArea = glassTextArea(false, true);
        JPanel resultCard = sectionCard("🖨 실행 결과", gameResultArea);
        resultCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        resultCard.setPreferredSize(new Dimension(100, 96));
        resultCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        add(resultCard);

        // 머리글·띠는 가운데 정렬, 나머지는 왼쪽 정렬이라 BoxLayout이 본문을 오른쪽으로 밀어 왼쪽이 비었다. 모두 왼쪽으로 맞춘다.
        for (Component part : getComponents()) {
            if (part instanceof javax.swing.JComponent component) component.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        gameCompileButton.addActionListener(e -> compileButtonClicked());
        gameSubmitButton.addActionListener(e -> submitButtonClicked());
        gameNextButton.addActionListener(e -> nextButtonClicked());
    }

    private static final Color PLAYER_HP = new Color(90, 160, 240);
    private static final Color BOSS_HP = new Color(255, 122, 168);

    /** 대결 밴드: 기룡이(나) vs 태닝기룡이(보스). HP는 게이지를 거울로 쓴다(내 HP + 태닝 HP = 100). */
    private JPanel battleBand() {
        JPanel band = new JPanel(new GridLayout(1, 3, 10, 0));
        band.setOpaque(false);
        band.setAlignmentX(Component.LEFT_ALIGNMENT);
        band.setPreferredSize(new Dimension(100, 176));
        band.setMaximumSize(new Dimension(Integer.MAX_VALUE, 176));

        // 왼쪽: 기룡이(나) — 챕터 캐릭터
        myBubble = bubble("내가 이긴다! 💪", true);
        CharacterView playerView = new CharacterView(true);
        myHpBar = hpBar(PLAYER_HP);
        myHpLabel = hpLabel();
        band.add(fighter(myBubble, playerView, "기룡이 (나)", PLAYER_HP, myHpBar, myHpLabel, false));

        // 가운데: VS
        JPanel vs = new JPanel();
        vs.setOpaque(false);
        vs.setLayout(new BoxLayout(vs, BoxLayout.Y_AXIS));
        JLabel badge = new JLabel("VS", SwingConstants.CENTER);
        badge.setFont(new Font("Dialog", Font.BOLD, 30));
        badge.setForeground(Color.WHITE);
        badge.setAlignmentX(Component.CENTER_ALIGNMENT);
        vs.add(Box.createVerticalGlue());
        vs.add(badge);
        vs.add(Box.createVerticalGlue());
        band.add(vs);

        // 오른쪽: 태닝기룡이(보스)
        bossBubble = bubble("큭… 덤벼 봐! 😏", false);
        bossView = new CharacterView(false);
        bossHpBar = hpBar(BOSS_HP);
        bossHpLabel = hpLabel();
        band.add(fighter(bossBubble, bossView, "태닝기룡이 (보스)", BOSS_HP, bossHpBar, bossHpLabel, true));
        return band;
    }

    /** 말풍선·캐릭터·이름·HP바를 세로로 쌓은 한 명. */
    private JPanel fighter(JLabel bubble, CharacterView view, String name, Color hpColor, JProgressBar bar, JLabel hpLabel, boolean boss) {
        JPanel col = new JPanel(new BorderLayout(0, 4));
        col.setOpaque(false);
        col.add(new BattleBubble(bubble), BorderLayout.NORTH);
        col.add(view, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(0, 3));
        bottom.setOpaque(false);
        JLabel nameLabel = new JLabel(name, SwingConstants.CENTER);
        nameLabel.setFont(new Font("Dialog", Font.BOLD, 13));
        nameLabel.setForeground(hpColor);
        JPanel barRow = new JPanel(new BorderLayout(6, 0));
        barRow.setOpaque(false);
        barRow.add(bar, BorderLayout.CENTER);
        barRow.add(hpLabel, BorderLayout.EAST);
        bottom.add(nameLabel, BorderLayout.NORTH);
        bottom.add(barRow, BorderLayout.SOUTH);
        col.add(bottom, BorderLayout.SOUTH);
        return col;
    }

    private JProgressBar hpBar(Color color) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(50);
        bar.setBorderPainted(false);
        bar.setForeground(color);
        bar.setBackground(new Color(255, 255, 255, 30));
        bar.setUI(new BasicProgressBarUI());
        bar.setPreferredSize(new Dimension(120, 12));
        return bar;
    }

    private JLabel hpLabel() {
        JLabel label = new JLabel("50");
        label.setFont(new Font("Dialog", Font.BOLD, 12));
        label.setForeground(skin.ink());
        return label;
    }

    private JLabel bubble(String text, boolean me) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("Dialog", Font.BOLD, 13));
        label.setForeground(skin.ink());
        return label;
    }

    /** 캐릭터 한 명을 그리는 칸. 나=챕터 기룡이, 보스=태닝(피격 시 울상). */
    private final class CharacterView extends JPanel {
        private final boolean player;

        CharacterView(boolean player) {
            this.player = player;
            setOpaque(false);
            setPreferredSize(new Dimension(150, 70));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (player) {
                Theme.drawCharacter((java.awt.Graphics2D) graphics, mission.chapterNumber(), 0, 0, getWidth(), getHeight());
            } else {
                int ch = mission.chapterNumber();
                String base = (ch >= 1 && ch <= 4) ? "tanning-ch" + ch : "tanning";
                Theme.drawMascot((Graphics2D) graphics, base + (bossHurt ? "-hurt" : "") + ".png",
                        0, 0, getWidth(), getHeight());
            }
        }
    }

    /** 다크 말풍선 (game2와 같은 모양: 어두운 유리 + 포인트 테두리 + 꼬리). */
    private final class BattleBubble extends JPanel {
        private static final int TAIL = 18;

        BattleBubble(JLabel text) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(Theme.padding(9, 12, 9 + TAIL, 12));
            text.setHorizontalAlignment(SwingConstants.CENTER);
            add(text, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float bw = getWidth() - 3f, bh = getHeight() - TAIL - 2f;
            Area shape = new Area(new RoundRectangle2D.Float(1, 1, bw, bh, 20, 20));
            float baseRight = getWidth() - 44f, baseLeft = baseRight - 24, tipX = baseLeft - 16, bottom = bh + TAIL;
            Path2D.Float tail = new Path2D.Float();
            tail.moveTo(baseLeft, bh - 1);
            tail.curveTo(baseLeft - 2, bh + TAIL * 0.45f, tipX + 6, bottom - 8, tipX, bottom);
            tail.curveTo(tipX + 14, bottom - 2, baseRight, bh + TAIL * 0.5f, baseRight, bh - 1);
            tail.closePath();
            shape.add(new Area(tail));
            Color base = skin.codeBackground(), accent = skin.accent();
            g.setColor(new Color((base.getRed() * 82 + accent.getRed() * 18) / 100,
                    (base.getGreen() * 82 + accent.getGreen() * 18) / 100,
                    (base.getBlue() * 82 + accent.getBlue() * 18) / 100, 240));
            g.fill(shape);
            g.setColor(accent);
            g.setStroke(new BasicStroke(1.6f));
            g.draw(shape);
            g.dispose();
            super.paintComponent(graphics);
        }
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

    /** 문제 글이 칸 높이 안에 다 들어가는 가장 큰 글씨(20~12)로 맞춘다. 스크롤이 없으므로 넘치지 않게 한다. */
    private void fitProblemFont() {
        java.awt.Container card = gameProblemArea.getParent();
        if (card == null || gameProblemArea.getWidth() <= 0 || card.getHeight() <= 0) return;
        int available = card.getHeight() - 70;   // 카드 제목 줄과 안쪽 여백
        String signature = gameProblemArea.getWidth() + "x" + available + ":" + gameProblemArea.getText();
        if (signature.equals(lastFitSignature)) return;
        lastFitSignature = signature;
        // 실제 상자의 크기·글꼴을 바꾸면 resize 이벤트가 다시 생겨 끝없이 도므로, 화면 밖의 측정용 상자로 잰다.
        JTextArea probe = new JTextArea(gameProblemArea.getText());
        probe.setLineWrap(true);
        probe.setWrapStyleWord(true);
        float chosen = 12f;
        for (float size = 20f; size >= 12f; size -= 1f) {
            probe.setFont(gameProblemArea.getFont().deriveFont(size));
            probe.setSize(gameProblemArea.getWidth(), Short.MAX_VALUE);
            if (probe.getPreferredSize().height <= available) {
                chosen = size;
                break;
            }
        }
        if (gameProblemArea.getFont().getSize2D() != chosen)
            gameProblemArea.setFont(gameProblemArea.getFont().deriveFont(chosen));
    }

    /** 글래스 위에 올리는 투명 텍스트 영역(문제·결과용). */
    private JTextArea glassTextArea(boolean editable, boolean mono) {
        // 줄바꿈하는 JTextArea는 지금 폭을 그대로 선호 폭으로 돌려줘서, 창이 줄어도 함께 줄지 못하고 화면이 옆으로 넘친다.
        // 폭은 배치가 정하게 하고 높이만 내용에 맞춘다.
        JTextArea area = new JTextArea() {
            @Override
            public java.awt.Dimension getPreferredSize() {
                java.awt.Dimension size = super.getPreferredSize();
                size.width = Math.min(size.width, 240);
                return size;
            }
        };
        area.setEditable(editable);
        area.setOpaque(false);
        area.setForeground(mono ? skin.codeInk() : skin.ink());
        area.setFont(mono
                ? new Font(Font.MONOSPACED, Font.PLAIN, 20)
                : new Font("Dialog", Font.PLAIN, 20));
        area.setLineWrap(true);
        area.setWrapStyleWord(!mono);
        area.setColumns(1);   // 글자가 커져도 내용 길이가 칸의 최소 폭을 밀어내 화면이 옆으로 넘치지 않게 한다.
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
        field.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 20));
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
                    bossHurt = isCorrect;   // 정답이면 태닝기룡이 울상

                    if (isCorrect) {
                        gameMessageLabel.setText("⚔ 정답! 태닝기룡이에게 공격 (+20)");
                        gameMessageLabel.setForeground(skin.success());
                        myBubble.setText("받아라! ⚔");
                        bossBubble.setText("크윽…! 😣");
                        gameNextButton.setText("다음 ▶");
                        gameNextButton.setEnabled(true);
                        gameSubmitButton.setEnabled(false);
                    } else {
                        gameMessageLabel.setText("💥 오답! 태닝기룡이의 반격 (-10)");
                        gameMessageLabel.setForeground(skin.danger());
                        myBubble.setText("윽…! 😵");
                        bossBubble.setText("하하, 약한데? 😏");
                        gameNextButton.setText("⏭ 건너뛰기");
                        gameNextButton.setEnabled(true);
                        gameSubmitButton.setEnabled(true);
                    }

                    updateGameScreen();
                    bossView.repaint();

                    int myHp = ((HandCodingGameService) gameService).getSessionGauge(currentGameId);
                    if (myHp <= 0) {   // 내 HP 0 → 즉시 패배
                        finishBattle(false);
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
            if (!lastAnswerCorrect) {   // 건너뛰기 = 반격당함
                ((HandCodingGameService) gameService).applySkipPenalty(currentGameId);
                updateGameScreen();
                if (((HandCodingGameService) gameService).getSessionGauge(currentGameId) <= 0) {
                    finishBattle(false);
                    return;
                }
            }

            Question nextQuestion = gameService.nextQuestion(currentGameId);
            if (nextQuestion == null) {   // 문제 다 풀었으면 HP 비교 (동점=50이면 내 승리)
                int myHp = ((HandCodingGameService) gameService).getSessionGauge(currentGameId);
                finishBattle(myHp >= 50);
            } else {
                currentQuestion = nextQuestion;
                updateGameScreen();
                gameCodeArea.setText("");
                gameInputField.setText("");
                gameMessageLabel.setText("");
                myBubble.setText("가자! 💪");
                bossBubble.setText("이번엔 못 맞힐 걸? 😏");
                bossHurt = false;
                bossView.repaint();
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
            javax.swing.SwingUtilities.invokeLater(this::fitProblemFont);
        }

        try {
            int myHp = gameService.getGame(currentGameId).currentScore();
            int bossHp = 100 - myHp;
            myHpBar.setValue(myHp);
            bossHpBar.setValue(bossHp);
            myHpLabel.setText(String.valueOf(myHp));
            bossHpLabel.setText(String.valueOf(bossHp));
        } catch (Exception e) {
            System.err.println("HP 업데이트 실패: " + e.getMessage());
        }
    }

    /** 대결 종료: 내 HP가 태닝보다 높으면(또는 같으면) 승리. */
    private void finishBattle(boolean win) {
        JOptionPane.showMessageDialog(this,
                win ? "🎉 승리! 태닝기룡이를 물리쳤어요!" : "😢 패배… 태닝기룡이에게 졌어요.",
                win ? "승리" : "패배", JOptionPane.INFORMATION_MESSAGE);
        complete(win ? 1000 : 100, win ? 3 : 1);
    }
}
