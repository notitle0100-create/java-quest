package kr.ac.kyonggi.javaquest;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class HomePanel extends JPanel {
    private static final Color NAVY = new Color(232, 238, 255);
    private static final Color MUTED = new Color(178, 190, 220);
    private static final Color GREEN = new Color(124, 228, 184);
    private static final Color PURPLE = new Color(122, 90, 246);
    private static final Color BLUE = new Color(60, 136, 250);
    private static final int TOTAL_STAGES = 16;
    private static final int GLOW = 12;   // 시작 버튼 빛 번짐 여백

    private final JavaQuestFrame frame;
    private final LearningService service;
    private final BufferedImage background = Images.load("space-background.png");
    private final int completed;

    HomePanel(JavaQuestFrame frame, LearningService service) {
        this.frame = frame;
        this.service = service;
        this.completed = completedWorldStages();

        setLayout(new BorderLayout(0, 16));
        setOpaque(false);
        setBorder(new EmptyBorder(22, 30, 22, 30));

        PillButton logout = new PillButton("로그아웃", 13, 100, 36, 2, false);
        logout.addActionListener(event -> frame.logout());
        JPanel logoutRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        logoutRow.setOpaque(false);
        logoutRow.add(logout);

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.add(createGreeting(), BorderLayout.WEST);
        topRow.add(logoutRow, BorderLayout.EAST);
        add(topRow, BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);
    }

    // 전체 우주 배경
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Images.drawCover(g2, background, getWidth(), getHeight());

        // 배경의 밝기를 조절해 콘텐츠가 잘 보이도록 처리
        g2.setPaint(new GradientPaint(
                0, 0, new Color(8, 17, 48, 125),
                0, getHeight(), new Color(12, 25, 58, 165)));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    // 상단 인사말
    private JPanel createGreeting() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        // 닉네임만 포인트 색으로 강조 (HTML 특수문자는 이스케이프)
        String nickname = service.user().nickname().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        JLabel title = Theme.title("<html>어서오세요! <span style='color:#7CE4B8'>" + nickname + "</span>님</html>");
        title.setForeground(Color.WHITE);

        panel.add(new TagLabel("✦ JAVA QUEST  ·  SPACE ADVENTURE"));
        panel.add(Box.createVerticalStrut(10));
        panel.add(title);
        panel.add(Box.createVerticalStrut(4));
        panel.add(Theme.label("기룡이와 함께 새로운 우주를 탐험해 보세요.", 15, new Color(225, 233, 250)));
        for (Component part : panel.getComponents()) ((JComponent) part).setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    /** 상단 로고 문구: 보라빛 반투명 알약 배지 */
    private static final class TagLabel extends JLabel {
        TagLabel(String text) {
            super(text);
            setOpaque(false);
            setForeground(new Color(215, 205, 255));
            setFont(Theme.font(text, Font.BOLD, 12));
            setBorder(new EmptyBorder(5, 14, 5, 14));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double h = getHeight() - 1.5;
            RoundRectangle2D pill = new RoundRectangle2D.Double(0.75, 0.75, getWidth() - 1.5, h, h, h);
            g.setPaint(new GradientPaint(0, 0, new Color(122, 90, 246, 70), getWidth(), 0, new Color(60, 136, 250, 55)));
            g.fill(pill);
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(new Color(190, 170, 255, 130));
            g.draw(pill);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /**
     * 공용 알약 버튼 (호버 시 빛이 짙어지는 애니메이션).
     * primary=true : 빛 번짐 + 채워진 그라데이션 + 화살표 (모험 시작하기)
     * primary=false: 유리 질감 + 보라~파랑 틴트, 화살표 없음 (로그아웃)
     */
    private static final class PillButton extends JButton {
        private final String label;
        private final int fontSize, pad;
        private final boolean primary;
        private float hover;
        private Timer hoverTimer;

        PillButton(String label, int fontSize, int width, int height, int pad, boolean primary) {
            this.label = label;
            this.fontSize = fontSize;
            this.pad = pad;
            this.primary = primary;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(width + pad * 2, height + pad * 2));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { animate(1f); }
                @Override public void mouseExited(MouseEvent e) { animate(0f); }
            });
        }

        private void animate(float target) {
            if (hoverTimer != null) hoverTimer.stop();
            hoverTimer = new Timer(16, e -> {
                hover += (target - hover) * 0.28f;
                if (Math.abs(target - hover) < 0.02f) {
                    hover = target;
                    hoverTimer.stop();
                }
                repaint();
            });
            hoverTimer.start();
        }

        /** amount > 0이면 흰색 쪽으로 밝게, < 0이면 어둡게 섞는다. */
        private static Color mix(Color base, float amount, int alpha) {
            int target = amount >= 0 ? 255 : 0;
            float t = Math.abs(amount);
            return new Color(Math.round(base.getRed() + (target - base.getRed()) * t),
                    Math.round(base.getGreen() + (target - base.getGreen()) * t),
                    Math.round(base.getBlue() + (target - base.getBlue()) * t), alpha);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (!isEnabled()) g.setComposite(AlphaComposite.SrcOver.derive(0.6f));

            double bw = getWidth() - pad * 2, bh = getHeight() - pad * 2;
            double x = pad, y = pad - (primary ? 2.5 * hover : 0);
            boolean pressed = getModel().isPressed();
            RoundRectangle2D pill = new RoundRectangle2D.Double(x, y, bw, bh, bh, bh);

            if (primary) {
                // 빛 번짐: 바깥으로 갈수록 옅어지는 얇은 테두리를 겹쳐 그린다.
                g.setStroke(new BasicStroke(1.6f));
                for (int i = pad; i >= 1; i--) {
                    double fade = 1 - i / (double) pad;
                    g.setColor(new Color(132, 102, 255, (int) ((34 + 46 * hover) * fade * fade)));
                    g.draw(new RoundRectangle2D.Double(x - i, y - i, bw + 2 * i, bh + 2 * i, bh + 2 * i, bh + 2 * i));
                }
                float lift = 0.10f * hover - (pressed ? 0.14f : 0f);
                g.setPaint(new GradientPaint((float) x, 0, mix(PURPLE, lift, 255), (float) (x + bw), 0, mix(BLUE, lift, 255)));
            } else {
                g.setColor(new Color(12, 20, 48, 150));   // 유리 느낌의 어두운 바탕
                g.fill(pill);
                int tint = (int) Math.max(0, 55 + 110 * hover - (pressed ? 40 : 0));
                g.setPaint(new GradientPaint((float) x, 0, mix(PURPLE, 0, tint), (float) (x + bw), 0, mix(BLUE, 0, tint)));
            }
            g.fill(pill);

            // 윗면의 부드러운 반사광
            Shape oldClip = g.getClip();
            g.clip(pill);
            g.setPaint(new GradientPaint(0, (float) y, new Color(255, 255, 255, primary ? 70 : 45),
                    0, (float) (y + bh * 0.55), new Color(255, 255, 255, 0)));
            g.fillRect((int) x, (int) y, (int) Math.ceil(bw), (int) Math.ceil(bh * 0.55));
            g.setClip(oldClip);

            g.setStroke(new BasicStroke(primary ? 1.4f : 1.3f));
            g.setColor(new Color(255, 255, 255, (int) ((primary ? 120 : 95) + (primary ? 70 : 110) * hover)));
            g.draw(pill);

            // 글자(+화살표)를 한 덩어리로 가운데 정렬
            Font font = Theme.font(label, Font.BOLD, fontSize);
            FontMetrics metrics = g.getFontMetrics(font);
            double gap = 10, arrowWidth = 18;
            double total = metrics.stringWidth(label) + (primary ? gap + arrowWidth : 0);
            double left = x + (bw - total) / 2;
            float baseline = (float) (y + (bh + metrics.getAscent() - metrics.getDescent()) / 2);
            g.setFont(font);
            if (primary) {
                g.setColor(new Color(20, 14, 70, 70));
                g.drawString(label, (float) left, baseline + 1);
            }
            g.setColor(Color.WHITE);
            g.drawString(label, (float) left, baseline);

            if (primary) {
                double ax = left + metrics.stringWidth(label) + gap + 3 * hover, cy = y + bh / 2;
                Path2D.Double arrow = new Path2D.Double();
                arrow.moveTo(ax, cy);
                arrow.lineTo(ax + 15, cy);
                arrow.moveTo(ax + 10, cy - 5.5);
                arrow.lineTo(ax + 15.5, cy);
                arrow.lineTo(ax + 10, cy + 5.5);
                g.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(arrow);
            }
            g.dispose();
        }
    }

    // 메인 영역
    private JPanel createMainContent() {
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));      // 박스 가로 길이는 화면의 절반
        cards.setOpaque(false);
        cards.add(createLearningCard());
        cards.add(createStatusPills());

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);
        panel.add(createHeroPanel(), BorderLayout.CENTER);
        panel.add(cards, BorderLayout.SOUTH);
        return panel;
    }

    // 우주선과 시작 버튼
    private JPanel createHeroPanel() {
        HeroPanel hero = new HeroPanel();

        PillButton startButton = new PillButton("모험 시작하기", 16, 212, 50, GLOW, true);
        startButton.addActionListener(e -> {
            startButton.setEnabled(false);
            frame.showTravel();
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(new EmptyBorder(0, 24 - GLOW, 22 - GLOW, 0));   // 빛 번짐 여백만큼 당겨 알약이 제자리에 오게 한다.
        buttonPanel.add(startButton);

        hero.add(buttonPanel, BorderLayout.SOUTH);
        return hero;
    }

    // 현재 학습 카드: 월드 이름·제목은 월드맵과 같은 것을 쓴다.
    private JPanel createLearningCard() {
        JPanel card = createInfoCard();
        card.add(Theme.label("진행 상황", 12, GREEN));
        card.add(Box.createVerticalStrut(8));

        if (completed >= TOTAL_STAGES) {
            card.add(light(Theme.heading("모든 미션 완료!")));
        } else {
            int world = Math.max(1, Math.min(4, frame.selectedWorld()));
            card.add(light(Theme.heading("WORLD %02d · %s".formatted(world, JourneyMapPanel.WORLD_NAMES[world - 1]))));
            card.add(Box.createVerticalStrut(3));
            card.add(Theme.label(JourneyMapPanel.WORLD_TITLES[world - 1], 14, NAVY));
        }
        card.add(Box.createVerticalStrut(5));
        card.add(Theme.label(TOTAL_STAGES + "단계 중 " + completed + "단계 클리어", 13, MUTED));
        card.add(Box.createVerticalStrut(12));

        int percent = Math.round(completed * 100f / TOTAL_STAGES);
        JProgressBar progress = new JProgressBar(0, 100);
        progress.setValue(percent);
        progress.setUI(new javax.swing.plaf.basic.BasicProgressBarUI() {
            @Override protected Color getSelectionBackground() { return Color.WHITE; }
            @Override protected Color getSelectionForeground() { return Color.WHITE; }
        });
        progress.setStringPainted(true);
        progress.setString("학습 진행률  " + percent + "%");
        progress.setForeground(new Color(75, 135, 245));
        progress.setBackground(new Color(255, 255, 255, 46));
        progress.setBorderPainted(true);
        progress.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 215), 2));      // 패널과 구분되게 흰 테두리
        progress.setOpaque(false);
        progress.setFont(progress.getFont().deriveFont(Font.BOLD, 12f));
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 19));
        card.add(progress);
        // 글과 진행 막대의 왼쪽 시작이 월드마다 달라지지 않도록 모두 왼쪽 줄에 맞춘다.
        for (Component part : card.getComponents()) {
            if (part instanceof JComponent item) item.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        return card;
    }

    private static JLabel light(JLabel label) {
        label.setForeground(Color.WHITE);
        return label;
    }

    // 오른쪽 아래: 연속 학습일수와 성장 포인트
    private JPanel createStatusPills() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        row.setOpaque(false);
        row.add(createPill("♨", new Color(255, 150, 120), service.user().streakDays() + "일", "연속 학습"));
        row.add(createPill("★", new Color(255, 205, 70), service.totalStars() * 25 + "점", "성장 포인트"));
        JPanel host = new JPanel(new BorderLayout());
        host.setOpaque(false);
        host.add(row, BorderLayout.SOUTH);
        return host;
    }

    private JPanel createPill(String icon, Color iconColor, String value, String caption) {
        JPanel pill = new GlassPanel(16);
        pill.setLayout(new BorderLayout(10, 0));
        pill.setBorder(new EmptyBorder(9, 16, 9, 18));
        JLabel number = Theme.label(value, 17, Color.WHITE);
        number.setFont(Theme.font(value, Font.BOLD, 17));
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(number);
        words.add(Theme.label(caption, 12, MUTED));
        pill.add(Theme.label(icon, 24, iconColor), BorderLayout.WEST);
        pill.add(words, BorderLayout.CENTER);
        return pill;
    }

    // 공통 정보 카드
    private JPanel createInfoCard() {
        JPanel card = new GlassPanel(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(19, 22, 19, 22));
        return card;
    }

    // 행성(월드 1~4)의 단계별 완료 수
    private int completedWorldStages() {
        int count = 0;
        int worlds = Math.min(4, service.chapters().size());
        for (int i = 0; i < worlds; i++) {
            Chapter chapter = service.chapters().get(i);
            int stages = Math.min(4, chapter.missions().size());
            for (int j = 0; j < stages; j++) {
                if (service.isCompleted(chapter.missions().get(j))) count++;
            }
        }
        return count;
    }

    // 은은한 반투명 카드
    private static final class GlassPanel extends JPanel {
        private final int radius;

        GlassPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(12, 20, 48, 150));   // 순백색 대신 푸른빛이 도는 반투명 배경
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.setColor(new Color(255, 255, 255, 70)); // 얇고 은은한 테두리
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // 우주선 애니메이션
    private static final class HeroPanel extends JPanel {
        private final BufferedImage spaceship = Images.load("spaceship-giryong.png");
        private final Timer timer;
        private double progress;
        private long arrivalTime;

        HeroPanel() {
            setLayout(new BorderLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(700, 300));

            timer = new Timer(35, e -> {
                if (progress < 1.0) {
                    progress = Math.min(1.0, progress + 0.0035);
                    if (progress >= 1.0) arrivalTime = System.currentTimeMillis();
                }
                repaint();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();

            // 화면이 커져도 우주선이 과도하게 커지지 않도록 제한
            double scale = Math.max(0.7, Math.min(1.2, Math.min(w / 700.0, h / 300.0)));
            double eased = progress * progress * (3 - 2 * progress);

            int shipWidth = (int) ((105 + eased * 130) * scale);
            int shipHeight = (int) (shipWidth * (double) spaceship.getHeight() / spaceship.getWidth());
            int shipX = (int) (w * 0.60 + progress * w * 0.12 - shipWidth / 2.0);
            int shipY = (int) (h * 0.15 + Math.sin(progress * Math.PI) * h * 0.12);

            // 도착 후 부유 효과
            if (progress >= 1.0 && arrivalTime > 0) {
                double elapsed = System.currentTimeMillis() - arrivalTime;
                shipY += (int) (Math.sin(elapsed / 500.0) * 7 * scale);
            }

            g2.drawImage(spaceship, shipX, shipY, shipWidth, shipHeight, null);
            g2.dispose();
        }

        @Override
        public void addNotify() {
            super.addNotify();
            timer.start();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }
    }
}