package kr.ac.kyonggi.javaquest;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class HomePanel extends JPanel {
    private static final Color NAVY = new Color(20, 35, 75);
    private static final Color MUTED = new Color(95, 112, 145);
    private static final Color PURPLE = new Color(105, 83, 220);
    private static final Color GREEN = new Color(35, 160, 115);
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

        add(createGreeting(), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);
        add(createStats(), BorderLayout.SOUTH);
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
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));
        cards.setOpaque(false);
        cards.add(createLearningCard());
        cards.add(createGoalCard());

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);
        panel.add(createHeroPanel(), BorderLayout.CENTER);
        panel.add(cards, BorderLayout.SOUTH);
        return panel;
    }

    // 우주선과 시작 버튼
    private JPanel createHeroPanel() {
        HeroPanel hero = new HeroPanel();

        JButton startButton = Theme.button("모험 시작하기  →");
        startButton.setPreferredSize(new Dimension(190, 46));
        startButton.addActionListener(e -> {
            startButton.setEnabled(false);
            frame.showTravel();
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(new EmptyBorder(0, 24, 22, 0));
        buttonPanel.add(startButton);

        hero.add(buttonPanel, BorderLayout.SOUTH);
        return hero;
    }

    // 현재 학습 카드
    private JPanel createLearningCard() {
        JPanel card = createInfoCard();
        card.add(Theme.label("CURRENT LEARNING", 12, GREEN));
        card.add(Box.createVerticalStrut(8));

        String chapterName = service.currentChapter()
                .map(chapter -> "Chapter %02d. %s".formatted(chapter.number(), chapter.title()))
                .orElse("모든 미션 완료!");
        card.add(Theme.heading(chapterName));
        card.add(Box.createVerticalStrut(5));
        card.add(Theme.label(completed + " / " + TOTAL_STAGES + "개 단계 완료", 13, MUTED));
        card.add(Box.createVerticalStrut(12));

        int percent = Math.round(completed * 100f / TOTAL_STAGES);
        JProgressBar progress = new JProgressBar(0, 100);
        progress.setValue(percent);
        progress.setStringPainted(true);
        progress.setString("학습 진행률  " + percent + "%");
        progress.setForeground(new Color(75, 135, 245));
        progress.setBackground(new Color(220, 229, 243));
        progress.setBorderPainted(false);
        progress.setFont(progress.getFont().deriveFont(Font.BOLD, 12f));
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 19));
        card.add(progress);
        return card;
    }

    // 전체 학습 현황 카드
    private JPanel createGoalCard() {
        JPanel card = createInfoCard();
        card.add(Theme.label("TODAY'S MISSION", 12, PURPLE));
        card.add(Box.createVerticalStrut(8));
        card.add(Theme.heading("전체 학습 현황"));
        card.add(Box.createVerticalStrut(8));
        card.add(Theme.label("행성 단계 " + completed + " / " + TOTAL_STAGES + "개 완료", 14, NAVY));
        card.add(Box.createVerticalStrut(4));
        card.add(Theme.label("남은 단계 " + (TOTAL_STAGES - completed) + "개", 14, NAVY));
        return card;
    }

    // 공통 정보 카드
    private JPanel createInfoCard() {
        JPanel card = new GlassPanel(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(19, 22, 19, 22));
        return card;
    }

    // 학습 통계
    private JPanel createStats() {
        JPanel panel = new GlassPanel(18);
        panel.setLayout(new GridLayout(1, 3, 10, 0));
        panel.setBorder(new EmptyBorder(12, 20, 12, 20));
        panel.add(createStat("완료 단계", completed + "개"));
        panel.add(createStat("획득 별", service.totalStars() + "개"));
        panel.add(createStat("연속 학습", service.user().streakDays() + "일"));
        return panel;
    }

    // 통계 항목
    private JPanel createStat(String title, String value) {
        JLabel name = Theme.label(title, 13, MUTED);
        JLabel result = Theme.heading(value);
        result.setForeground(NAVY);
        name.setHorizontalAlignment(SwingConstants.CENTER);
        result.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 3));
        panel.setOpaque(false);
        panel.add(name);
        panel.add(result);
        return panel;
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
            g2.setColor(new Color(242, 247, 255, 238));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            // 얇고 은은한 테두리
            g2.setColor(new Color(255, 255, 255, 190));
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