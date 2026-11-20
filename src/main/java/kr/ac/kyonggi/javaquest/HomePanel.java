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
    private static final int TOTAL_STAGES = 16;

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

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.add(createGreeting(), BorderLayout.WEST);
        JButton logout = Theme.ghostButton("로그아웃");
        logout.setFont(Theme.font("로그아웃", Font.BOLD, 12));
        logout.addActionListener(event -> frame.logout());
        JPanel logoutRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        logoutRow.setOpaque(false);
        logoutRow.add(logout);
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

        JLabel logo = Theme.label("✦ JAVA QUEST  ·  SPACE ADVENTURE", 13, new Color(205, 195, 255));
        JLabel title = Theme.title("반가워요, Java 탐험가!");
        title.setForeground(Color.WHITE);
        JLabel subtitle = Theme.label("기룡이와 함께 새로운 우주를 탐험해 보세요.", 15, new Color(225, 233, 250));

        panel.add(logo);
        panel.add(Box.createVerticalStrut(7));
        panel.add(title);
        panel.add(Box.createVerticalStrut(4));
        panel.add(subtitle);
        return panel;
    }

    // 메인 영역
    private JPanel createMainContent() {
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));      // 박스 가로 길이는 예전과 같이 화면의 절반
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

        JButton startButton = new StartButton();
        startButton.addActionListener(e -> {
            startButton.setEnabled(false);
            frame.showTravel();
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(new EmptyBorder(0, 24 - StartButton.PAD, 22 - StartButton.PAD, 0));   // 빛 번짐 여백만큼 당겨 알약이 제자리에 오게 한다.
        buttonPanel.add(startButton);

        hero.add(buttonPanel, BorderLayout.SOUTH);
        return hero;
    }

    /**
     * 시작 버튼: 우주 배경과 어울리는 보라~파랑 알약 모양에 은은한 빛 번짐을 두른다.
     * 마우스를 올리면 빛이 짙어지며 살짝 떠오르고, 누르면 어두워진다.
     */
    private static final class StartButton extends JButton {
        private static final long serialVersionUID = 1L;
        /** 빛 번짐이 잘리지 않도록 알약 바깥에 두는 여백 */
        static final int PAD = 12;
        private static final String LABEL = "모험 시작하기";
        private float hover;
        private Timer hoverTimer;

        StartButton() {
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(212 + PAD * 2, 50 + PAD * 2));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent event) { animate(1f); }
                @Override public void mouseExited(MouseEvent event) { animate(0f); }
            });
        }

        private void animate(float target) {
            if (hoverTimer != null) hoverTimer.stop();
            hoverTimer = new Timer(16, event -> {
                hover += (target - hover) * 0.28f;
                if (Math.abs(target - hover) < 0.02f) {
                    hover = target;
                    hoverTimer.stop();
                }
                repaint();
            });
            hoverTimer.start();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (!isEnabled()) g.setComposite(AlphaComposite.SrcOver.derive(0.6f));
            final double bw = getWidth() - PAD * 2, bh = getHeight() - PAD * 2;
            final double x = PAD, y = PAD - 2.5 * hover;
            final boolean pressed = getModel().isPressed();

            // 빛 번짐: 알약 바깥으로 갈수록 옅어지는 얇은 테두리를 겹쳐 그린다.
            g.setStroke(new BasicStroke(1.6f));
            for (int i = PAD; i >= 1; i--) {
                final double fade = 1 - i / (double) PAD;
                g.setColor(new Color(132, 102, 255, (int) ((34 + 46 * hover) * fade * fade)));
                g.draw(new RoundRectangle2D.Double(x - i, y - i, bw + 2 * i, bh + 2 * i, bh + 2 * i, bh + 2 * i));
            }

            final RoundRectangle2D pill = new RoundRectangle2D.Double(x, y, bw, bh, bh, bh);
            final float lift = 0.10f * hover - (pressed ? 0.14f : 0f);
            g.setPaint(new GradientPaint((float) x, 0, tone(new Color(122, 90, 246), lift),
                    (float) (x + bw), 0, tone(new Color(60, 136, 250), lift)));
            g.fill(pill);

            // 윗면의 부드러운 반사광
            final Shape oldClip = g.getClip();
            g.clip(pill);
            g.setPaint(new GradientPaint(0, (float) y, new Color(255, 255, 255, 70), 0, (float) (y + bh * 0.55), new Color(255, 255, 255, 0)));
            g.fillRect((int) x, (int) y, (int) Math.ceil(bw), (int) Math.ceil(bh * 0.55));
            g.setClip(oldClip);

            g.setStroke(new BasicStroke(1.4f));
            g.setColor(new Color(255, 255, 255, (int) (120 + 70 * hover)));
            g.draw(pill);

            // 글자와 화살표를 한 덩어리로 가운데에 놓는다.
            final Font font = Theme.font(LABEL, Font.BOLD, 16);
            final FontMetrics metrics = g.getFontMetrics(font);
            final double arrowWidth = 18, gap = 10;
            final double total = metrics.stringWidth(LABEL) + gap + arrowWidth;
            final double left = x + (bw - total) / 2;
            final float baseline = (float) (y + (bh + metrics.getAscent() - metrics.getDescent()) / 2);
            g.setFont(font);
            g.setColor(new Color(20, 14, 70, 70));
            g.drawString(LABEL, (float) left, baseline + 1);
            g.setColor(Color.WHITE);
            g.drawString(LABEL, (float) left, baseline);

            final double ax = left + metrics.stringWidth(LABEL) + gap + 3 * hover, cy = y + bh / 2;
            final Path2D.Double arrow = new Path2D.Double();
            arrow.moveTo(ax, cy);
            arrow.lineTo(ax + 15, cy);
            arrow.moveTo(ax + 10, cy - 5.5);
            arrow.lineTo(ax + 15.5, cy);
            arrow.lineTo(ax + 10, cy + 5.5);
            g.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(arrow);
            g.dispose();
        }

        /** amount > 0이면 흰색 쪽으로 밝게, < 0이면 어둡게 섞는다. */
        private static Color tone(Color base, float amount) {
            final int target = amount >= 0 ? 255 : 0;
            final float t = Math.abs(amount);
            return new Color(Math.round(base.getRed() + (target - base.getRed()) * t),
                    Math.round(base.getGreen() + (target - base.getGreen()) * t),
                    Math.round(base.getBlue() + (target - base.getBlue()) * t));
        }
    }

    // 현재 학습 카드: 월드 이름·제목은 월드맵과 같은 것을 쓴다(상단 안내와 같은 월드).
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
        JLabel mark = Theme.label(icon, 24, iconColor);
        JLabel number = Theme.label(value, 17, Color.WHITE);
        number.setFont(Theme.font(value, Font.BOLD, 17));
        JLabel name = Theme.label(caption, 12, MUTED);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(number);
        words.add(name);
        pill.add(mark, BorderLayout.WEST);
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

            // 순백색 대신 푸른빛이 도는 반투명 배경
            g2.setColor(new Color(12, 20, 48, 150));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            // 얇고 은은한 테두리
            g2.setColor(new Color(255, 255, 255, 70));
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
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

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