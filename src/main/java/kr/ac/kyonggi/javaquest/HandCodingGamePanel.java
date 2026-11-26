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
    /** 전체 코드 작성용 기본 틀. 학생은 main 안과 클래스들을 채운다. */
    private static final String MAIN_TEMPLATE =
            "public class Main {\n"
            + "    public static void main(String[] args) {\n"
            + "        \n"
            + "    }\n"
            + "}\n";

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
        // 공용 게임 헤더(← 월드맵 · 행성 배지). 통합 후 모든 게임이 같은 헤더를 쓴다.
        addGameHeader();
        setBorder(Theme.padding(12, 34, 20, 34));

        // 형제 게임들과 같은 "하나의 SKY 테두리 카드" 안에 보스전을 담는다.
        JPanel arena = arenaCard();

        arena.add(battleBand());
        arena.add(Box.createVerticalStrut(14));

        // 중앙: 문제 | 코드 입력 (2열)
        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);
        columns.setAlignmentX(Component.CENTER_ALIGNMENT);
        columns.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        gameProblemArea = glassTextArea(false, false);
        columns.add(sectionCard("📌 문제", gameProblemArea, skin.accentText()));

        gameCodeArea = codeArea(MAIN_TEMPLATE, true);
        gameCodeArea.setLineWrap(true);
        gameInputField = new JTextField();
        styleInputField(gameInputField);
        JPanel codeBody = new JPanel(new BorderLayout(0, 10));
        codeBody.setOpaque(false);
        codeBody.add(new JScrollPane(gameCodeArea), BorderLayout.CENTER);
        codeBody.add(inputRow(), BorderLayout.SOUTH);
        columns.add(sectionCard("💻 코드 입력", codeBody, skin.success()));

        arena.add(columns);
        arena.add(Box.createVerticalStrut(14));

        // 버튼 줄
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        // 세 버튼 모두 스킨 색을 따르는 같은 filled 스타일. 정답 확인만 accent 테두리로 강조.
        gameCompileButton = filledButton("🔨 컴파일", false);
        gameSubmitButton = filledButton("✓ 정답 확인", true);
        gameNextButton = filledButton("다음 ▶", false);
        gameNextButton.setEnabled(false);
        gameMessageLabel = new JLabel("");
        gameMessageLabel.setFont(new Font("Dialog", Font.BOLD, 16));
        gameMessageLabel.setForeground(skin.ink());
        buttons.add(gameCompileButton);
        buttons.add(gameSubmitButton);
        buttons.add(gameNextButton);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(gameMessageLabel);
        arena.add(buttons);
        arena.add(Box.createVerticalStrut(12));

        // 실행 결과
        gameResultArea = glassTextArea(false, true);
        JPanel resultCard = sectionCard("🖨 실행 결과", gameResultArea, skin.ink());
        resultCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        resultCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        arena.add(resultCard);

        add(arena);

        gameCompileButton.addActionListener(e -> compileButtonClicked());
        gameSubmitButton.addActionListener(e -> submitButtonClicked());
        gameNextButton.addActionListener(e -> nextButtonClicked());
    }

    /** 형제 게임(ErrorGame 등)과 동일한 큰 카드: 어두운 유리 바탕 + SKY 테두리. */
    private JPanel arenaCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(9, 14, 36));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g.setColor(skin.accent());
                g.setStroke(new BasicStroke(3f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 24, 24);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(Theme.padding(18, 22, 20, 22));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);
        return card;
    }

    private static final Color PLAYER_HP = new Color(111, 212, 154);
    private static final Color BOSS_HP = new Color(214, 40, 56);

    /** 대결 밴드: 기룡이(나) vs 태닝기룡이(보스). HP는 게이지를 거울로 쓴다(내 HP + 태닝 HP = 100). */
    private JPanel battleBand() {
        JPanel band = new JPanel(new GridLayout(1, 3, 10, 0));
        band.setOpaque(false);
        band.setAlignmentX(Component.CENTER_ALIGNMENT);
        band.setMaximumSize(new Dimension(Integer.MAX_VALUE, 196));

        // 왼쪽: 기룡이(나) — 챕터 캐릭터
        myBubble = bubble("내가 이긴다! 💪", true);
        CharacterView playerView = new CharacterView(true);
        myHpBar = hpBar(PLAYER_HP);
        myHpLabel = hpLabel();
        band.add(fighter(myBubble, playerView, "기룡이 (나)", PLAYER_HP, myHpBar, myHpLabel, false));

        // 가운데: VS 원형 배지 (SKY 테두리)
        band.add(vsBadge());

        // 오른쪽: 태닝기룡이(보스)
        bossBubble = bubble("큭… 덤벼 봐! 😏", false);
        bossView = new CharacterView(false);
        bossHpBar = hpBar(BOSS_HP);
        bossHpLabel = hpLabel();
        band.add(fighter(bossBubble, bossView, "태닝기룡이 (보스)", BOSS_HP, bossHpBar, bossHpLabel, true));
        return band;
    }

    /** 가운데 VS 원형 배지: 어두운 원 + SKY 테두리 + sky-bright 글자. */
    private JPanel vsBadge() {
        JPanel wrap = new JPanel(new java.awt.GridBagLayout());
        wrap.setOpaque(false);
        JPanel badge = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int d = Math.min(getWidth(), getHeight()) - 2;
                int x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;
                g.setColor(new Color(20, 30, 60));
                g.fillOval(x, y, d, d);
                g.setColor(skin.accent());
                g.setStroke(new BasicStroke(2.4f));
                g.drawOval(x + 1, y + 1, d - 2, d - 2);
                g.setColor(skin.accentText());
                g.setFont(new Font("Dialog", Font.BOLD, 24));
                FontMetrics fm = g.getFontMetrics();
                g.drawString("VS", (getWidth() - fm.stringWidth("VS")) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g.dispose();
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(70, 70));
        wrap.add(badge);
        return wrap;
    }

    /** 말풍선·캐릭터·이름·HP바를 세로로 쌓은 한 명. */
    private JPanel fighter(JLabel bubble, CharacterView view, String name, Color hpColor, JProgressBar bar, JLabel hpLabel, boolean boss) {
        JPanel col = new JPanel(new BorderLayout(0, 4));
        col.setOpaque(false);
        col.add(new BattleBubble(bubble), BorderLayout.NORTH);
        col.add(view, BorderLayout.CENTER);
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        JLabel nameLabel = new JLabel(name, SwingConstants.CENTER);
        nameLabel.setFont(new Font("Dialog", Font.BOLD, 16));
        nameLabel.setForeground(hpColor);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        bar.setAlignmentX(Component.CENTER_ALIGNMENT);
        hpLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        bottom.add(nameLabel);
        bottom.add(Box.createVerticalStrut(6));
        bottom.add(bar);
        bottom.add(Box.createVerticalStrut(4));
        bottom.add(hpLabel);
        col.add(bottom, BorderLayout.SOUTH);
        return col;
    }

    private JProgressBar hpBar(Color color) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(50);
        bar.setBorderPainted(false);
        bar.setForeground(color);
        bar.setOpaque(false);
        bar.setUI(new HpBarUI());
        bar.setPreferredSize(new Dimension(200, 18));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));   // 칸 폭 전체로 길게
        return bar;
    }

    /** 둥근 알약 HP바: 어두운 트랙 + 둥근 그라데이션 채움. */
    private final class HpBarUI extends BasicProgressBarUI {
        @Override
        protected void paintDeterminate(Graphics graphics, JComponent c) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = progressBar.getWidth(), h = progressBar.getHeight(), arc = h;
            // 트랙
            g.setColor(new Color(26, 36, 64));
            g.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g.setColor(new Color(120, 140, 185, 110));
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            // 채움
            int fill = (int) Math.round((w - 2) * progressBar.getPercentComplete());
            if (fill > 2) {
                Color base = progressBar.getForeground();
                g.setPaint(new java.awt.GradientPaint(0, 1, base.brighter(), 0, h, base));
                g.fillRoundRect(1, 1, fill, h - 2, arc, arc);
            }
            g.dispose();
        }
    }

    private JLabel hpLabel() {
        JLabel label = new JLabel("HP 50 / 100", SwingConstants.CENTER);
        label.setFont(new Font("Dialog", Font.BOLD, 15));
        label.setForeground(skin.muted());
        return label;
    }

    private JLabel bubble(String text, boolean me) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("Dialog", Font.BOLD, 16));
        label.setForeground(skin.ink());
        return label;
    }

    /** 캐릭터 한 명을 그리는 칸. 나=챕터 기룡이, 보스=태닝(피격 시 울상). */
    private final class CharacterView extends JPanel {
        private final boolean player;

        CharacterView(boolean player) {
            this.player = player;
            setOpaque(false);
            setPreferredSize(new Dimension(150, 130));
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
        label.setFont(new Font("Dialog", Font.BOLD, 16));
        label.setForeground(skin.accent());
        row.add(label, BorderLayout.WEST);
        row.add(gameInputField, BorderLayout.CENTER);
        return row;
    }

    /** 큰 카드 안의 소제목 섹션: 가는 SKY line 테두리 + 색 지정 라벨. */
    private JPanel sectionCard(String title, Component body, Color titleColor) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setOpaque(false);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(skin.line()),
                Theme.padding(12, 14, 12, 14)));
        JLabel label = new JLabel(title);
        label.setFont(new Font("Dialog", Font.BOLD, 17));
        label.setForeground(titleColor);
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
                ? new Font(Font.MONOSPACED, Font.PLAIN, 15)
                : new Font("Dialog", Font.PLAIN, 16));
        area.setLineWrap(true);
        area.setWrapStyleWord(!mono);
        return area;
    }

    /** 채워진 버튼. Theme.button(BasicButtonUI) 기반이라 모든 OS/챕터에서 배경·글자색이 칠해진다. */
    private JButton filledButton(String text, boolean primary) {
        JButton button = Theme.button(text);
        button.setBackground(skin.accent());                 // 밝은 accent 바탕(챕터별 밝은 색)
        button.setForeground(new Color(12, 22, 48));          // 어두운 글자로 또렷하게
        // 비활성일 때만 글자를 살짝 흐리게. 활성은 어두운 글자로 밝은 바탕 위에서 선명.
        button.setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String txt) {
                g.setColor(b.getModel().isEnabled() ? b.getForeground() : new Color(12, 22, 48, 110));
                g.setFont(b.getFont());
                FontMetrics fm = g.getFontMetrics();
                g.drawString(txt, textRect.x, textRect.y + fm.getAscent());
            }
        });
        if (primary) {
            button.setBorderPainted(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(skin.ink(), 2),   // 흰빛 테두리로 강조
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
        field.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(skin.line()),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    }

    private void startGame() {
        try {
            Game game = gameService.startGame("player", mission.chapterNumber());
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
                        gameMessageLabel.setText("⚔ 정답! 태닝기룡이에게 공격 (+25)");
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
                        gameNextButton.setText("⏭ 건너뛰기 (-15)");
                        gameNextButton.setEnabled(true);
                        gameSubmitButton.setEnabled(true);
                    }

                    updateGameScreen();
                    bossView.repaint();

                    int myHp = ((HandCodingGameService) gameService).getSessionGauge(currentGameId);
                    if (myHp <= 0) {     // 내 HP 0 → 즉시 패배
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
            if (nextQuestion == null) {   // 문제를 다 풀면 내 HP가 보스 HP 이상(동점 포함)이면 승리
                HandCodingGameService svc = (HandCodingGameService) gameService;
                finishBattle(svc.getSessionGauge(currentGameId) >= svc.getSessionBossGauge(currentGameId));
            } else {
                currentQuestion = nextQuestion;
                updateGameScreen();
                gameCodeArea.setText(MAIN_TEMPLATE);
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
        }

        try {
            int myHp = ((HandCodingGameService) gameService).getSessionGauge(currentGameId);
            int bossHp = ((HandCodingGameService) gameService).getSessionBossGauge(currentGameId);
            myHpBar.setValue(myHp);
            bossHpBar.setValue(bossHp);
            myHpLabel.setText("HP " + myHp + " / 100");
            bossHpLabel.setText("HP " + bossHp + " / 100");
        } catch (Exception e) {
            System.err.println("HP 업데이트 실패: " + e.getMessage());
        }
    }

    /** 대결 종료: 내 HP가 태닝보다 높으면(또는 같으면) 승리. 승패 메시지만 띄우고 점수 팝업은 생략. */
    private void finishBattle(boolean win) {
        JOptionPane.showMessageDialog(this,
                win ? "🎉 승리! 태닝기룡이를 물리쳤어요!" : "😢 패배… 태닝기룡이에게 졌어요.",
                win ? "승리" : "패배", JOptionPane.INFORMATION_MESSAGE);
        // 승리만 클리어로 기록(별 3). 패배는 기록하지 않아 해당 스테이지가 열리지 않는다.
        if (win) {
            completeSilently(1000, 3);
        } else {
            exitWithoutRecording();
        }
    }
}
