package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.FlowLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/** Stage 3: guide Giryong to catch Java code lines in order. */
final class CatchGamePanel extends GamePanelBase {
    private static final int STARTING_HEARTS = 3;
    /** 챕터별 기룡이 스프라이트 배율 (표정이 바뀌어도 크기 고정). */
    private static final double MASCOT_SCALE = 0.17;
    /** 카드가 나오는 시간 간격 배율(기존 대비). */
    private static final double SPAWN_INTERVAL_SCALE = 1.7;
    /** 카드 낙하 속도 배율(기존 대비). */
    private static final double FALL_SPEED_SCALE = 0.8;
    private final boolean challenge;
    private final int arenaWidth;
    private final int arenaHeight;
    private final List<String> answers;
    private final GiryongPanel mascot = new GiryongPanel(mission, MASCOT_SCALE);
    private final CatchArena arena;
    private final JLabel feedbackLabel = Theme.label("← → 방향키로 움직여 정답 코드를 순서대로 담으세요.", 18, skin.muted());
    private final Timer gameTimer;
    private int targetIndex;
    private int hearts = STARTING_HEARTS;
    private int score;
    private boolean over;
    private boolean damageFlash;

    CatchGamePanel(JavaQuestFrame frame, LearningService service, Mission mission, boolean challenge) {
        super(frame, service, mission);
        this.challenge = challenge;
        arenaWidth = Math.max(900, Math.min(1600, frame.getWidth() - 96));
        // 위아래 패널을 숨기고 헤더를 필요한 높이로 줄였으므로, 줄어든 만큼 게임판을 키운다(실측: 헤더 등 고정 영역 약 190px + 창 테두리 약 37px).
        arenaHeight = Math.max(340, frame.getHeight() - 232);
        answers = codeLines(mission.chapterNumber(), challenge);
        arena = new CatchArena();
        addGameHeader();

        JPanel difficulty = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        difficulty.setOpaque(false);
        difficulty.setAlignmentX(CENTER_ALIGNMENT);
        JButton easyButton = difficultyButton("쉬움 · 5줄 · 느린 낙하", !challenge);
        JButton challengeButton = difficultyButton("도전 · 8줄 · 빠른 낙하", challenge);
        easyButton.addActionListener(event -> { if (challenge) frame.showGame(mission, false); });
        challengeButton.addActionListener(event -> { if (!challenge) frame.showGame(mission, true); });
        difficulty.add(easyButton);
        difficulty.add(challengeButton);
        difficulty.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, difficulty.getPreferredSize().height));
        add(difficulty);
        add(Box.createVerticalStrut(6));

        arena.setAlignmentX(CENTER_ALIGNMENT);
        add(arena);
        add(Box.createVerticalStrut(8));
        feedbackLabel.setAlignmentX(CENTER_ALIGNMENT);
        add(feedbackLabel);
        setBorder(Theme.padding(12, 30, 12, 30));

        installKeyboardControls();
        refreshHud();
        gameTimer = new Timer(35, event -> tick());
        gameTimer.start();
    }

    private static List<String> codeLines(int chapter, boolean challenge) {
        String[] lines = switch (chapter) {
            case 2 -> challenge
                    ? new String[]{"int score = 75;", "if (score >= 60) {", "    for (int bonus = 0; bonus < 2; bonus++) {", "        System.out.println(\"PASS\");", "    }", "} else {", "    System.out.println(\"RETRY\");", "}"}
                    : new String[]{"int score = 75;", "if (score >= 60) {", "    System.out.println(\"PASS\");", "} else {", "    System.out.println(\"RETRY\");"};
            case 3 -> challenge
                    ? new String[]{"class Calculator {", "    int sum(int a, int b) {", "        int result = a + b;", "        return result;", "    }", "    void printSum() {", "        System.out.println(sum(3, 5));", "    }"}
                    : new String[]{"int sum(int a, int b) {", "    int result = a + b;", "    return result;", "}", "System.out.println(sum(3, 5));"};
            case 4 -> challenge
                    ? new String[]{"class ScoreBoard {", "    int[] scores = {90, 80, 70};", "    int total = 0;", "    for (int score : scores) {", "        total += score;", "    }", "    System.out.println(scores.length);", "}"}
                    : new String[]{"int[] scores = {90, 80, 70};", "int total = 0;", "for (int score : scores) {", "    total += score;", "}"};
            case 5 -> challenge
                    ? new String[]{"class Hero {", "    private int hp = 100;", "    String name = \"Giryong\";", "    void attack() {", "        hp -= 10;", "        System.out.println(name);", "    }", "}"}
                    : new String[]{"class Hero {", "    String name = \"Giryong\";", "    void attack() {", "        System.out.println(\"Attack!\");", "    }"};
            case 6 -> challenge
                    ? new String[]{"package quest.java;", "import java.util.ArrayList;", "public class Quest {", "    ArrayList<String> quests = new ArrayList<>();", "    void addQuest() {", "        quests.add(\"Java\");", "    }", "}"}
                    : new String[]{"package quest.java;", "import java.util.ArrayList;", "public class Quest {", "    String name = \"Java\";", "}"};
            default -> challenge
                    ? new String[]{"class Hero {", "    private int hp = 100;", "    String name = \"Giryong\";", "    void attack() {", "        hp -= 10;", "        System.out.println(name);", "    }", "}"}
                    : new String[]{"class Hero {", "    void attack() {", "        System.out.println(\"Attack!\");", "    }", "}"};
        };
        return List.of(lines);
    }

    private void installKeyboardControls() {
        InputMap input = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        input.put(KeyStroke.getKeyStroke("LEFT"), "moveLeft");
        input.put(KeyStroke.getKeyStroke("RIGHT"), "moveRight");
        getActionMap().put("moveLeft", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { arena.movePlayer(-1); }
        });
        getActionMap().put("moveRight", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { arena.movePlayer(1); }
        });
    }

    private JButton difficultyButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 14));
        button.setForeground(selected ? skin.accentText() : skin.muted());
        button.setBackground(selected ? skin.chipSelected() : skin.chipIdle());
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(selected ? skin.chipSelectedBorder() : skin.line()),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return button;
    }

    private void tick() {
        if (!over) {
            arena.advance();
        }
    }

    private void caught(FallingCard card) {
        if (card.targetIndex == targetIndex) {
            score += 300;
            mascot.showHappy();
            targetIndex++;
            arena.targetInFlight = false;
            feedbackLabel.setText("정답 코드 줄을 담았어요! 다음 줄을 이어서 찾으세요.");
            feedbackLabel.setForeground(skin.success());
            if (targetIndex == answers.size()) {
                over = true;
                refreshHud();
                int finalScore = score + hearts * 100;
                String summary = "%d점  ·  수집한 정답 %d/%d".formatted(finalScore, targetIndex, answers.size());
                completeWithChallenge(finalScore, challenge ? 2 : 1, challenge, summary);
                return;
            }
        } else {
            loseHeart("오답 코드 줄을 받았어요. 정답을 순서대로 찾아야 해요.");
        }
        refreshHud();
    }

    private void missed(FallingCard card) {
        if (card.targetIndex == targetIndex) {
            arena.targetInFlight = false;
            loseHeart("정답 코드를 놓쳤어요. 같은 줄이 다시 나타납니다.");
        }
    }

    private void loseHeart(String message) {
        if (over) {
            return;
        }
        hearts--;
        if (hearts == 0) {
            over = true;
            fail("수집한 정답 %d/%d".formatted(targetIndex, answers.size()), challenge);
            return;
        }
        mascot.showCry();
        damageFlash = true;
        arena.damageFlash = true;
        frame.flashDamage();
        feedbackLabel.setText(message);
        feedbackLabel.setForeground(skin.danger());
        Timer clearFlash = new Timer(380, event -> {
            damageFlash = false;
            arena.damageFlash = false;
            arena.repaint();
            ((Timer) event.getSource()).stop();
        });
        clearFlash.setRepeats(false);
        clearFlash.start();
        refreshHud();
    }

    /** 코드 줄에서 핵심 키워드를 찾아 한글 설명과 함께 돌려준다. */
    private static String hintFor(String line) {
        String t = line.strip();
        if (t.startsWith("package ")) return "패키지 선언 (package)";
        if (t.startsWith("import ")) return "클래스 가져오기 (import)";
        if (t.contains("class ")) return "클래스 선언 (class)";
        if (t.startsWith("} else")) return "조건이 거짓일 때 (else)";
        if (t.startsWith("if ")) return "조건문 (if)";
        if (t.startsWith("for (") && t.contains(" : ")) return "배열 순회 (향상된 for)";
        if (t.startsWith("for ")) return "반복문 (for)";
        if (t.startsWith("System.out.println")) return "화면에 출력 (println)";
        if (t.startsWith("return")) return "값 돌려주기 (return)";
        if (t.contains(".add(")) return "리스트에 추가 (add)";
        if (t.startsWith("ArrayList<")) return "리스트 생성 (ArrayList)";
        if (t.contains("int[]")) return "배열 선언 (int[])";
        if (t.contains("+=") || t.contains("-=")) return "복합 대입 연산자 (+=, -=)";
        if (t.startsWith("void ")) return "반환값 없는 메서드 (void)";
        if (t.startsWith("int ") && t.contains("(")) return "메서드 선언 (반환형 int)";
        if (t.startsWith("private ")) return "접근 제어자 (private)";
        if (t.startsWith("String ")) return "문자열 변수 (String)";
        if (t.startsWith("int ")) return "정수 변수 (int)";
        if (t.equals("}")) return "블록 닫기 ( } )";
        return "코드 줄의 시작 키워드를 떠올려 보세요";
    }

    private void refreshHud() {
        arena.repaint();
    }

    /** 목숨 표시: 남은 목숨은 하트, 잃은 목숨은 옅은 회색 X. 글꼴에 의존하지 않도록 도형으로 직접 그린다. */
    private void paintLives(Graphics2D g, int panelWidth, double u) {
        final int icon = (int) Math.round(24 * u);
        final int gap = (int) Math.round(8 * u);
        int total = STARTING_HEARTS * icon + (STARTING_HEARTS - 1) * gap;
        int x0 = panelWidth - total - (int) Math.round(20 * u);
        int y = (int) Math.round(16 * u);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        for (int i = 0; i < STARTING_HEARTS; i++) {
            int x = x0 + i * (icon + gap);
            if (i < hearts) {
                drawHeart(g, x, y, icon, skin.danger());
            } else {
                drawCross(g, x, y, icon, new Color(205, 209, 217));
            }
        }
    }

    private static void drawHeart(Graphics2D g, int x, int y, int size, Color color) {
        double s = size;
        java.awt.geom.Path2D.Double heart = new java.awt.geom.Path2D.Double();
        heart.moveTo(x + s * 0.5, y + s * 0.92);
        heart.curveTo(x - s * 0.15, y + s * 0.50, x + s * 0.10, y - s * 0.05, x + s * 0.5, y + s * 0.28);
        heart.curveTo(x + s * 0.90, y - s * 0.05, x + s * 1.15, y + s * 0.50, x + s * 0.5, y + s * 0.92);
        heart.closePath();
        g.setColor(color);
        g.fill(heart);
    }

    private static void drawCross(Graphics2D g, int x, int y, int size, Color color) {
        int pad = size / 5;
        g.setColor(color);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x + pad, y + pad, x + size - pad, y + size - pad);
        g.drawLine(x + size - pad, y + pad, x + pad, y + size - pad);
    }

    @Override
    void stopGame() {
        mascot.stop();
        if (gameTimer != null) {
            gameTimer.stop();
        }
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private final class CatchArena extends JPanel {
        private static final int PLAYER_WIDTH = 82;
        private static final int CARD_HEIGHT = 44;
        /** 낙하 카드 글꼴(굵고 크게)과 좌우 안쪽 여백. 카드 너비는 실제 글자 폭 + 좌우 여백으로 정한다. */
        private static final Font CARD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 16);
        private static final int CARD_PADDING_X = 14;
        /** 기준 게임판(1280x800 창). 창이 더 커지면 이 비율만큼 카드·글자·기룡이도 같이 키운다. */
        private static final double BASE_WIDTH = 1184;
        private static final double BASE_HEIGHT = 568;
        private int arenaWidth = CatchGamePanel.this.arenaWidth;
        private int arenaHeight = CatchGamePanel.this.arenaHeight;
        private double u = 1;
        private final List<FallingCard> cards = new ArrayList<>();
        private final Random random = new Random();
        private int playerX = arenaWidth / 2 - PLAYER_WIDTH / 2;
        private int spawnTicks;
        private boolean targetInFlight;
        private boolean damageFlash;

        CatchArena() {
            setPreferredSize(new java.awt.Dimension(900, 340));
            setMinimumSize(new java.awt.Dimension(900, 340));
            setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            setBackground(skin.arenaSky());
            setBorder(BorderFactory.createLineBorder(skin.arenaBorder(), 2));
            setLayout(null);
            add(mascot);
            placeMascot();
        }

        private int s(double value) {
            return (int) Math.round(value * u);
        }

        private int playerW() { return s(PLAYER_WIDTH); }

        private int cardH() { return s(CARD_HEIGHT); }

        private int plankTop() { return arenaHeight - 22 - s(22); }

        private Font cardFont() { return CARD_FONT.deriveFont((float) (CARD_FONT.getSize2D() * u)); }

        /** 창(게임판) 크기가 바뀌면 배율을 다시 잡고 기룡이를 새 판 위에 세운다. */
        private void syncSize() {
            if (getWidth() <= 0 || getHeight() <= 0) return;
            arenaWidth = getWidth();
            arenaHeight = getHeight();
            double next = Math.max(1, Math.min(2, Math.min(arenaWidth / BASE_WIDTH, arenaHeight / BASE_HEIGHT)));
            if (next != u) {
                u = next;
                mascot.setScale(MASCOT_SCALE * u);
            }
            playerX = Math.max(12, Math.min(arenaWidth - playerW() - 12, playerX));
            placeMascot();
        }

        /** 기룡이를 갈색 판 위에 세운다 (발 기준점이 판 윗면에서 3px 아래). */
        private void placeMascot() {
            int width = mascot.getPreferredSize().width;
            int height = mascot.getPreferredSize().height;
            mascot.setBounds(playerX + playerW() / 2 - width / 2, plankTop() + 3 - height, width, height);
        }

        void movePlayer(int direction) {
            if (over) return;
            playerX = Math.max(12, Math.min(arenaWidth - playerW() - 12, playerX + direction * s(30)));
            placeMascot();
            repaint();
        }

        void advance() {
            syncSize();
            spawnTicks++;
            if (spawnTicks >= Math.round((challenge ? 25 : 34) * SPAWN_INTERVAL_SCALE)) {
                if (spawnCard()) {
                    spawnTicks = 0;
                }
            }
            for (int index = cards.size() - 1; index >= 0; index--) {
                FallingCard card = cards.get(index);
                card.y += FALL_SPEED_SCALE * u * (challenge ? (card.targetIndex == targetIndex ? 4.5 : 4.2) : (card.targetIndex == targetIndex ? 3.4 : 3.1));
                if (card.y >= arenaHeight - s(80) && overlapsPlayer(card)) {
                    cards.remove(index);
                    caught(card);
                    if (over) break;
                } else if (card.y > arenaHeight + cardH()) {
                    cards.remove(index);
                    missed(card);
                }
            }
            repaint();
        }

        /**
         * 새 카드를 만든다. 위쪽에서 같이 내려오는 카드들과 합쳤을 때 기룡이가 피할 빈 공간이 남는
         * 위치만 사용하고, 그런 위치가 없으면 이번에는 만들지 않는다(false) — 다음 틱에 다시 시도한다.
         */
        private boolean spawnCard() {
            if (targetIndex >= answers.size()) return false;
            boolean isTarget = !targetInFlight && random.nextInt(100) < (challenge ? 54 : 48);
            String text = isTarget ? answers.get(targetIndex) : wrongCardText();
            int width = cardWidthFor(text);
            int x = -1;
            for (int attempt = 0; attempt < 16; attempt++) {
                int candidate = 12 + random.nextInt(Math.max(1, arenaWidth - width - 24));
                if (leavesDodgeRoom(candidate, width)) {
                    x = candidate;
                    break;
                }
            }
            if (x < 0) return false;
            if (isTarget) targetInFlight = true;
            cards.add(new FallingCard(text, isTarget ? targetIndex : -1, x, -cardH(), width));
            return true;
        }

        /** 그릴 때와 같은 방식(안티앨리어싱 + 소수점 글자 폭)으로 글자 폭을 재서, 글자가 카드 안에 꽉 차게 너비를 정한다. */
        private int cardWidthFor(String text) {
            java.awt.font.FontRenderContext context = new java.awt.font.FontRenderContext(null, true, true);
            return (int) Math.ceil(cardFont().getStringBounds(text, context).getWidth()) + s(CARD_PADDING_X) * 2;
        }

        /** 새 카드(x, width)를 놓아도 같은 높이대 카드들 사이에 기룡이가 지나갈 틈이 남는지 확인한다. */
        private boolean leavesDodgeRoom(int x, int width) {
            final int required = playerW() + s(60);
            final double nearTop = 240 * u;
            List<int[]> blocked = new ArrayList<>();
            blocked.add(new int[]{x, x + width});
            for (FallingCard card : cards) {
                if (card.y < nearTop) blocked.add(new int[]{card.x, card.x + card.width});
            }
            blocked.sort((first, second) -> Integer.compare(first[0], second[0]));
            int cursor = 12;
            int widestGap = 0;
            for (int[] range : blocked) {
                widestGap = Math.max(widestGap, range[0] - cursor);
                cursor = Math.max(cursor, range[1]);
            }
            widestGap = Math.max(widestGap, arenaWidth - 12 - cursor);
            return widestGap >= required;
        }

        private String wrongCardText() {
            String[] distractors = {
                "return a - b;", "if (ready = true)", "String score = 10;",
                "for (int i = 0; i <= n; i++)", "System.out.printl(\"Java\");",
                "public static void main(String args)", "int[] values = new int[-1];",
                "package = quest.java;", "total = total + score;"
            };
            return distractors[random.nextInt(distractors.length)];
        }

        private boolean overlapsPlayer(FallingCard card) {
            int center = card.x + card.width / 2;
            return card.y + cardH() >= arenaHeight - s(100)
                    && center >= playerX - 8 && center <= playerX + playerW() + 8;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            paintBackdrop(g);
            for (FallingCard card : cards) paintCard(g, card);
            paintHint(g);
            paintPlayer(g);
            paintLives(g, getWidth(), u);
            if (damageFlash) {
                g.setColor(new Color(230, 55, 55, 90));
                g.setStroke(new BasicStroke(9));
                g.drawRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 20, 20);
            }
            g.dispose();
        }

        /** 게임판 안쪽 배경(우주 바탕과 맨 아래 29px 바닥 띠). 크기와 발판 위치는 예전과 같다. */
        private void paintBackdrop(Graphics2D g) {
            skin.paintArenaBackdrop(g, this, getWidth(), getHeight());
        }

        private void paintCard(Graphics2D g, FallingCard card) {
            int y = (int) card.y;
            g.setColor(skin.wordFill());
            int cardW = cardWidthFor(card.text);
            g.fillRoundRect(card.x, y, cardW, cardH(), s(13), s(13));
            g.setColor(skin.wordBorder());
            g.setStroke(new BasicStroke((float) (2 * u)));
            g.drawRoundRect(card.x, y, cardW, cardH(), s(13), s(13));
            g.setColor(skin.wordInk());
            g.setFont(cardFont());
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            java.awt.FontMetrics metrics = g.getFontMetrics();
            int baseline = y + (cardH() + metrics.getAscent() - metrics.getDescent()) / 2;
            g.drawString(card.text, card.x + s(CARD_PADDING_X), baseline);
        }

        /** 지금 받아야 할 줄의 키워드 힌트(정답 줄 자체는 보여주지 않는다). */
        private void paintHint(Graphics2D g) {
            if (targetIndex >= answers.size()) {
                return;
            }
            String text = hintFor(answers.get(targetIndex));
            // 글자 크기·굵기·박스 크기를 기존 대비 1.2배로 키웠다(14pt→16.8pt, 높이 36→43, 여백 16→19).
            Font hintFont = new Font("Malgun Gothic", Font.BOLD, 14).deriveFont((float) (16.8 * u));
            g.setFont(hintFont);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            java.awt.FontMetrics metrics = g.getFontMetrics();
            int boxHeight = s(43);
            int padding = s(19);
            int left = s(16);
            int top = s(15);
            int width = metrics.stringWidth(text) + padding * 2 + 1;
            g.setColor(skin.panelFill());
            g.fillRoundRect(left, top, width, boxHeight, s(22), s(22));
            g.setColor(skin.panelBorder());
            g.setStroke(new BasicStroke((float) (2.4 * u)));
            g.drawRoundRect(left, top, width, boxHeight, s(22), s(22));
            g.setColor(skin.accentText());
            float baseline = top + (boxHeight + metrics.getAscent() - metrics.getDescent()) / 2f;
            // 굵은 글꼴 위에 윤곽선을 덧그려 굵기를 조절한다. 획 두께 약 2.9px의 0.85배(약 2.5px)가 되도록 윤곽선은 0.25px.
            java.awt.Shape outline = hintFont.createGlyphVector(g.getFontRenderContext(), text)
                    .getOutline(left + padding, baseline);
            g.fill(outline);
            g.setStroke(new BasicStroke(0.25f));
            g.draw(outline);
        }

        private void paintPlayer(Graphics2D g) {
            int top = plankTop();
            g.setColor(new Color(155, 98, 42));
            g.fillRoundRect(playerX - 2, top, playerW() + 4, s(22), 8, 8);
            g.setColor(new Color(255, 220, 116));
            g.fillOval(playerX + s(31), top + s(4), s(18), s(13));
        }
    }

    private static final class FallingCard {
        private final String text;
        private final int targetIndex;
        private final int x;
        private final int width;
        private double y;

        FallingCard(String text, int targetIndex, int x, double y, int width) {
            this.text = text;
            this.targetIndex = targetIndex;
            this.x = x;
            this.y = y;
            this.width = width;
        }
    }
}
