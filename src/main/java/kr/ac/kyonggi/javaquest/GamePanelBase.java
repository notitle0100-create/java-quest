package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

/** Shared game-screen shell and completion behavior. */
abstract class GamePanelBase extends JPanel {
    protected final JavaQuestFrame frame;
    protected final LearningService service;
    protected final Mission mission;
    /** 챕터(행성)에 따라 고른 화면 옷. 색과 배경만 바꾸고 게임 규칙은 건드리지 않는다. */
    protected final PlanetSkin skin;
    private boolean finished;

    GamePanelBase(JavaQuestFrame frame, LearningService service, Mission mission) {
        this.frame = frame;
        this.service = service;
        this.mission = mission;
        this.skin = PlanetSkin.forChapter(mission.chapterNumber());
        setBackground(Theme.BACKGROUND);
        setBorder(Theme.padding(24, 34, 30, 34));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        skin.paintBackground(g, this, getWidth(), getHeight());
        g.dispose();
    }

    /** 게임 화면 머리글: 왼쪽 "← 월드맵" 상자와 그 오른쪽의 행성 배지만 둔다. 모든 게임이 같은 모양을 쓴다. */
    protected void addGameHeader() {
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        JButton back = skin.ghostButton("← 월드맵");
        back.addActionListener(event -> frame.showMap());
        header.add(back, BorderLayout.WEST);
        JPanel badge = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        badge.setOpaque(false);
        badge.add(new PlanetBadge(mission.chapterNumber()));
        header.add(badge, BorderLayout.CENTER);
        // 세로 BoxLayout에서 남는 높이를 헤더가 가져가 길어지지 않도록 필요한 높이로 제한한다.
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        add(header);
        add(Box.createVerticalStrut(8));
        add(planetStripe());
        add(Box.createVerticalStrut(12));
    }

    /** 머리글 아래의 행성 색 띠: 어느 행성의 게임인지 화면 전체 폭으로 보여 준다. */
    protected JComponent planetStripe() {
        Color color = PlanetBadge.color(mission.chapterNumber());
        JPanel stripe = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setPaint(new java.awt.GradientPaint(0, 0, color, getWidth(), 0, new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g.dispose();
            }
        };
        stripe.setOpaque(false);
        stripe.setPreferredSize(new Dimension(100, 6));
        stripe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        stripe.setAlignmentX(Component.CENTER_ALIGNMENT);
        return stripe;
    }

    /** 말풍선(밝은 바탕) 위에 쓰는 글씨색. */
    protected static final Color BUBBLE_INK = new Color(28, 36, 60);
    protected static final Color BUBBLE_ACCENT = new Color(58, 66, 190);
    protected static final Color BUBBLE_GOOD = new Color(18, 120, 74);
    protected static final Color BUBBLE_BAD = new Color(190, 38, 52);

    protected JPanel panelCard() {
        return skin.card();
    }

    protected JTextArea codeArea(String code, boolean editable) {
        return styleCodeArea(new JTextArea(code), editable);
    }

    /**
     * 줄바꿈하는 JTextArea는 지금 폭을 선호 폭으로 돌려줘서, 글자가 커지면 화면이 옆으로 넘치고 다시 줄지 못한다.
     * 스크롤 상자 없이 쓰는 입력칸은 폭을 배치가 정하게 하고 높이만 내용에 맞춘다.
     */
    protected JTextArea flexibleCodeArea(String code, boolean editable) {
        return styleCodeArea(new JTextArea(code) {
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                size.width = Math.min(size.width, 240);
                return size;
            }
        }, editable);
    }

    private JTextArea styleCodeArea(JTextArea area, boolean editable) {
        area.setEditable(editable);
        area.setLineWrap(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 22));
        area.setForeground(skin.codeInk());
        area.setCaretColor(skin.codeInk());
        area.setBackground(skin.codeBackground());
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(skin.line()), Theme.padding(12, 14, 12, 14)));
        return area;
    }

    /** 읽기 전용 코드는 편집 상자 대신 라벨로 보여 준다. 발표에서 뒷자리까지 보이도록 글씨를 크게 쓴다. */
    protected JLabel codeLabel(String code, float size) {
        JLabel label = new JLabel();
        label.setOpaque(true);
        label.setVerticalAlignment(SwingConstants.TOP);
        label.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 1).deriveFont(size));
        label.setForeground(skin.codeInk());
        label.setBackground(skin.codeBackground());
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(skin.line()), Theme.padding(12, 14, 12, 14)));
        setCodeText(label, code);
        return label;
    }

    protected static void setCodeText(JLabel label, String code) {
        // HTML은 공백·줄바꿈을 접으므로 직접 바꿔 들여쓰기를 지킨다.
        label.setText("<html>" + code.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\r", "").replace("\t", "    ").replace(" ", "&nbsp;").replace("\n", "<br>") + "</html>");
    }

    protected JScrollPane codeScroll(JLabel label) {
        JScrollPane scroll = new JScrollPane(label);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(skin.codeBackground());
        return scroll;
    }

    /** 기룡이가 말하는 것처럼 보이는 말풍선. 오른쪽 아래에서 왼쪽으로 휘어 내려오는 짧은 꼬리가 캐릭터 쪽을 향한다. */
    protected final class SpeechBubble extends JPanel {
        private static final int TAIL = 20;

        private final boolean tail;

        SpeechBubble(JLabel text) {
            this(text, true);
        }

        /** tail이 false이면 꼬리 없이 둥근 상자만 그린다(말풍선 위에 겹쳐 쌓는 보조 문구용). */
        SpeechBubble(JLabel text, boolean tail) {
            this.tail = tail;
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(Theme.padding(11, 12, 11 + (tail ? TAIL : 0), 12));
            text.setHorizontalAlignment(SwingConstants.CENTER);
            add(text, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float bodyWidth = getWidth() - 3f;
            float bodyHeight = getHeight() - (tail ? TAIL : 0) - 7f;
            Area shape = new Area(new RoundRectangle2D.Float(1, 1, bodyWidth, bodyHeight, 22, 22));
            // 꼬리: 풍선 오른쪽 아래에서 시작해 왼쪽으로 휘며 짧게 내려온다.
            float baseRight = getWidth() - 44f;
            float baseLeft = baseRight - 26;
            float tipX = baseLeft - 18;
            float bottom = bodyHeight + TAIL;
            Path2D.Float tail = new Path2D.Float();
            tail.moveTo(baseLeft, bodyHeight - 1);
            tail.curveTo(baseLeft - 2, bodyHeight + TAIL * 0.45f, tipX + 6, bottom - 8, tipX, bottom);
            tail.curveTo(tipX + 14, bottom - 2, baseRight, bodyHeight + TAIL * 0.5f, baseRight, bodyHeight - 1);
            tail.closePath();
            if (this.tail) shape.add(new Area(tail));
            Color accent = skin.accent();
            // 뒤 배경의 행성이 비쳐 글씨가 묻히지 않도록 완전히 불투명하게 칠하고, 그림자와 굵은 테두리로 배경에서 떼어 낸다.
            g.setColor(new Color(0, 0, 0, 110));
            g.fill(java.awt.geom.AffineTransform.getTranslateInstance(0, 4).createTransformedShape(shape));
            // 어두운 우주·행성 배경에서 가장 잘 떨어져 보이도록 밝은 바탕에 어두운 글씨를 쓴다.
            g.setColor(new Color(
                    (250 * 90 + accent.getRed() * 10) / 100,
                    (251 * 90 + accent.getGreen() * 10) / 100,
                    (255 * 90 + accent.getBlue() * 10) / 100));
            g.fill(shape);
            g.setColor(accent);
            g.setStroke(new BasicStroke(2.8f));
            g.draw(shape);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    protected void complete(int score, int stars) {
        if (finished) {
            return;
        }
        finished = true;
        stopGame();
        if (!frame.isDemoMode()) service.complete(mission, score, stars);
        JOptionPane.showMessageDialog(frame,
                "미션 완료!\n점수 " + score + "점을 얻었어요.",
                "기룡이의 축하", JOptionPane.INFORMATION_MESSAGE);
        frame.showChapter(mission.chapterNumber());
    }

    /** 점수 팝업 없이 완료 처리(진행도만 저장). 보스전처럼 자체 승패 화면을 쓰는 게임용. */
    protected void completeSilently(int score, int stars) {
        if (finished) {
            return;
        }
        finished = true;
        stopGame();
        if (!frame.isDemoMode()) service.complete(mission, score, stars);
        if (mission.type() == GameType.HAND_CODING) {
            int world = mission.chapterNumber();
            if (world == 4) {
                EndingCutscene.show(frame);
                EndingCutscene.playEndingAnimation(frame);
            } else {
                EndingCutscene.showStory(frame, world, 5);
            }
        }
        frame.showChapter(mission.chapterNumber());
    }

    /** 진행도 기록 없이(= 해금/별 없이) 챕터 화면으로만 복귀. 보스전 패배처럼 "클리어 아님"에 쓴다. */
    protected void exitWithoutRecording() {
        if (finished) {
            return;
        }
        finished = true;
        stopGame();
        frame.showChapter(mission.chapterNumber());
    }

    protected void completeWithChallenge(int score, int stars, boolean wasChallenge) {
        if (finished) {
            return;
        }
        finished = true;
        stopGame();
        if (!frame.isDemoMode()) service.complete(mission, score, stars);
        String[] options = wasChallenge
                ? new String[]{"홈으로 가기", "도전 다시 하기"}
                : new String[]{"홈으로 가기", "도전 단계 도전하기"};
        int choice = JOptionPane.showOptionDialog(frame,
                "미션 완료!\n점수 " + score + "점을 얻었어요.",
                "기룡이의 축하", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, options, options[0]);
        if (choice == 1) {
            frame.showGame(mission, true);
        } else {
            frame.showMap();
        }
    }

    /** Timer-based games override this to release their timers on navigation. */
    void stopGame() {
    }
}
