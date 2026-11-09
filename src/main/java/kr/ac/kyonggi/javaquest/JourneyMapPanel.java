package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Web-demo-inspired side-scrolling adventure map for the Swing app. */
final class JourneyMapPanel extends JPanel {
    private static final int WORLD_WIDTH = 1840;
    private static final int WORLD_HEIGHT = 520;
    private static final int[] NODE_X = {248, 680, 1120, 1570};
    private static final int[] NODE_Y = {355, 205, 340, 205};
    private static final String[] TITLES = {"개념 카드", "오류 수정", "정답 수집", "코딩 보스"};
    private static final String[] SUBTITLES = {"용어 짝 맞추기", "코드 고치기", "기룡이를 좌우로 이동", "조건을 만족하는 코드"};
    private static final String[] ICONS = {"1", "2", "3", "4"};

    private final LearningService service;
    private final IntConsumer openStage;
    private final JScrollPane mapScroll;
    private final MapWorld world;
    private final JLabel worldProgress = new JLabel();
    private int selectedStage = 1;
    private Timer scrollTimer;

    JourneyMapPanel(LearningService service, IntConsumer openStage) {
        this.service = service;
        this.openStage = openStage;
        setLayout(new BorderLayout(0, 0));
        setFocusable(true);
        setBackground(new Color(246, 249, 255));
        setBorder(BorderFactory.createEmptyBorder());
        add(buildHeading(), BorderLayout.NORTH);

        world = new MapWorld();
        mapScroll = new JScrollPane(world, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        mapScroll.setBorder(BorderFactory.createEmptyBorder());
        mapScroll.getViewport().setBackground(new Color(238, 247, 255));
        mapScroll.getHorizontalScrollBar().setUnitIncrement(100);
        add(mapScroll, BorderLayout.CENTER);
        installKeyboardNavigation();
        updateProgress();
    }

    private JPanel buildHeading() {
        JPanel heading = new JPanel(new BorderLayout(20, 0));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(20, 38, 15, 38));
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel eyebrow = Theme.label("JAVA QUEST · ADVENTURE MAP", 10, new Color(83, 162, 190));
        eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD, 10f));
        titleBlock.add(eyebrow);
        titleBlock.add(javax.swing.Box.createVerticalStrut(4));
        JLabel title = Theme.title("기룡이와 떠나는 자바 숲");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        titleBlock.add(title);
        titleBlock.add(javax.swing.Box.createVerticalStrut(2));
        titleBlock.add(Theme.label("스테이지를 클리어하며 다음 구역을 열어 보세요.", 12, Theme.MUTED));
        heading.add(titleBlock, BorderLayout.WEST);

        JPanel progressCard = new JPanel(new BorderLayout(0, 7));
        progressCard.setBackground(new Color(255, 255, 255, 235));
        progressCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 242)),
                BorderFactory.createEmptyBorder(10, 13, 10, 13)));
        worldProgress.setFont(new Font("Malgun Gothic", Font.BOLD, 11));
        worldProgress.setForeground(new Color(92, 106, 132));
        progressCard.add(worldProgress, BorderLayout.NORTH);
        javax.swing.JProgressBar bar = new javax.swing.JProgressBar(0, 4);
        bar.setName("world-progress-bar");
        bar.setPreferredSize(new Dimension(205, 8));
        bar.setBorderPainted(false);
        bar.setForeground(new Color(83, 190, 153));
        bar.setBackground(new Color(231, 235, 243));
        progressCard.add(bar, BorderLayout.CENTER);
        progressCard.putClientProperty("progressBar", bar);
        heading.add(progressCard, BorderLayout.EAST);
        return heading;
    }

    private void installKeyboardNavigation() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("RIGHT"), "nextStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("DOWN"), "nextStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("LEFT"), "previousStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("UP"), "previousStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ENTER"), "openStage");
        getActionMap().put("nextStage", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { selectStage(selectedStage + 1); }
        });
        getActionMap().put("previousStage", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { selectStage(selectedStage - 1); }
        });
        getActionMap().put("openStage", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { openStage.accept(selectedStage); }
        });
    }

    private void selectStage(int number) {
        selectedStage = Math.max(1, Math.min(4, number));
        world.animateToSelection();
        world.repaint();
        int target = Math.max(0, NODE_X[selectedStage - 1] - mapScroll.getViewport().getWidth() / 2);
        target = Math.min(target, Math.max(0, WORLD_WIDTH - mapScroll.getViewport().getWidth()));
        animateScroll(target);
    }

    private void animateScroll(int targetX) {
        if (scrollTimer != null) scrollTimer.stop();
        int startX = mapScroll.getViewport().getViewPosition().x;
        long startedAt = System.currentTimeMillis();
        scrollTimer = new Timer(16, event -> {
            double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / 360d);
            double eased = 1 - Math.pow(1 - progress, 3);
            int nextX = (int) Math.round(startX + (targetX - startX) * eased);
            mapScroll.getViewport().setViewPosition(new Point(nextX, 0));
            if (progress >= 1d) scrollTimer.stop();
        });
        scrollTimer.start();
    }

    private void updateProgress() {
        int done = (service.stars(firstMission()) > 0 ? 1 : 0)
                + (service.stars(thirdMission()) > 0 ? 1 : 0);
        worldProgress.setText("이번 월드 진행     " + done + " / 4");
        Object bar = ((JPanel) worldProgress.getParent()).getClientProperty("progressBar");
        if (bar instanceof javax.swing.JProgressBar progressBar) {
            progressBar.setValue(done);
        }
    }

    private Mission firstMission() {
        return service.chapters().get(0).missions().get(0);
    }

    private Mission thirdMission() {
        return service.chapters().get(0).missions().get(2);
    }

    private final class MapWorld extends JPanel {
        private final List<StageNode> nodes = new ArrayList<>();
        private final MascotMarker mascot = new MascotMarker();
        private final JLabel speech = new JLabel("개념 카드를 선택 · Enter로 입장", SwingConstants.CENTER);
        private Timer mascotTimer;

        MapWorld() {
            setLayout(null);
            setPreferredSize(new Dimension(WORLD_WIDTH, WORLD_HEIGHT));
            setMinimumSize(new Dimension(WORLD_WIDTH, WORLD_HEIGHT));
            setOpaque(true);
            setFocusable(true);
            add(mascot);
            speech.setOpaque(true);
            speech.setBackground(Color.WHITE);
            speech.setForeground(new Color(71, 83, 109));
            speech.setFont(new Font("Malgun Gothic", Font.BOLD, 11));
            speech.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(229, 233, 241)),
                    BorderFactory.createEmptyBorder(7, 10, 7, 10)));
            add(speech);
            setMascotPosition(NODE_X[0] + 63, NODE_Y[0] - 116);
            for (int stage = 1; stage <= 4; stage++) {
                StageNode node = new StageNode(stage);
                final int number = stage;
                node.addActionListener(event -> {
                    selectStage(number);
                    openStage.accept(number);
                });
                nodes.add(node);
                add(node);
                JLabel tag = new JLabel("STAGE %02d%s".formatted(stage, stage == 4 ? " · BOSS" : ""), SwingConstants.CENTER);
                tag.setFont(new Font("Malgun Gothic", Font.BOLD, 9));
                tag.setForeground(new Color(116, 128, 151));
                add(tag);
                JLabel title = new JLabel(TITLES[stage - 1], SwingConstants.CENTER);
                title.setFont(new Font("Malgun Gothic", Font.BOLD, 13));
                title.setForeground(new Color(35, 50, 82));
                add(title);
                JLabel subtitle = new JLabel(SUBTITLES[stage - 1], SwingConstants.CENTER);
                subtitle.setFont(new Font("Malgun Gothic", Font.PLAIN, 10));
                subtitle.setForeground(new Color(95, 109, 135));
                add(subtitle);
            }
        }

        void updateSelection() {
            speech.setText(TITLES[selectedStage - 1] + " 선택 · Enter로 입장");
            repaint();
        }

        void animateToSelection() {
            updateSelection();
            if (mascotTimer != null) mascotTimer.stop();
            int startX = mascot.getX();
            int startY = mascot.getY();
            int targetX = selectedStage == 4 ? NODE_X[3] - 145 : NODE_X[selectedStage - 1] + 63;
            int targetY = NODE_Y[selectedStage - 1] - 116;
            long startedAt = System.currentTimeMillis();
            mascotTimer = new Timer(16, event -> {
                double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / 420d);
                double eased = 1 - Math.pow(1 - progress, 3);
                int x = (int) Math.round(startX + (targetX - startX) * eased);
                int y = (int) Math.round(startY + (targetY - startY) * eased);
                setMascotPosition(x, y);
                if (progress >= 1d) mascotTimer.stop();
            });
            mascotTimer.start();
        }

        private void setMascotPosition(int x, int y) {
            mascot.setBounds(x, y, 76, 125);
            speech.setBounds(x - 98, y - 29, 190, 31);
        }

        @Override
        public void doLayout() {
            for (int index = 0; index < nodes.size(); index++) {
                int x = NODE_X[index];
                int y = NODE_Y[index];
                nodes.get(index).setBounds(x - 44, y - 44, 88, 88);
                getComponent(3 + index * 4).setBounds(x - 92, y + 50, 184, 18);
                getComponent(4 + index * 4).setBounds(x - 92, y + 67, 184, 22);
                getComponent(5 + index * 4).setBounds(x - 108, y + 87, 216, 20);
            }
            if (mascotTimer == null || !mascotTimer.isRunning()) {
                int mascotX = selectedStage == 4 ? NODE_X[3] - 145 : NODE_X[selectedStage - 1] + 63;
                int mascotY = NODE_Y[selectedStage - 1] - 116;
                setMascotPosition(mascotX, mascotY);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new java.awt.GradientPaint(0, 0, new Color(244, 250, 255), 0, WORLD_HEIGHT, new Color(232, 246, 255)));
            g.fillRect(0, 0, WORLD_WIDTH, WORLD_HEIGHT);
            paintHorizon(g);
            paintTrail(g);
            paintLandscape(g);
            g.setColor(new Color(255, 255, 255, 225));
            g.fillRoundRect(660, WORLD_HEIGHT - 43, 520, 27, 13, 13);
            g.setColor(new Color(82, 98, 124));
            g.setFont(new Font("Malgun Gothic", Font.BOLD, 10));
            g.drawString("스테이지 선택    ←  →    선택 후 입장    ENTER", 805, WORLD_HEIGHT - 25);
            g.dispose();
        }

        private void paintHorizon(Graphics2D g) {
            g.setColor(new Color(255, 231, 165));
            g.fillOval(1070, 35, 102, 102);
            g.setColor(new Color(255, 231, 165, 62));
            g.fillOval(1048, 13, 146, 146);
            drawMountain(g, 80, 120, 410, 300, new Color(217, 230, 249));
            drawMountain(g, 670, 105, 510, 320, new Color(211, 224, 247));
            drawMountain(g, 1330, 126, 400, 280, new Color(224, 232, 250));
            g.setColor(new Color(255, 255, 255, 165));
            for (int x : new int[]{270, 825, 1430}) {
                g.fillOval(x, 94, 82, 25);
                g.fillOval(x + 28, 78, 72, 41);
                g.fillOval(x + 63, 96, 70, 23);
            }
        }

        private void drawMountain(Graphics2D g, int x, int y, int width, int height, Color color) {
            GeneralPath mountain = new GeneralPath();
            mountain.moveTo(x, y + height);
            mountain.lineTo(x + width * .1, y + height * .48);
            mountain.lineTo(x + width * .27, y + height * .67);
            mountain.lineTo(x + width * .49, y);
            mountain.lineTo(x + width * .67, y + height * .58);
            mountain.lineTo(x + width * .79, y + height * .4);
            mountain.lineTo(x + width, y + height);
            mountain.closePath();
            g.setColor(color);
            g.fill(mountain);
        }

        private void paintTrail(Graphics2D g) {
            GeneralPath path = new GeneralPath();
            path.moveTo(NODE_X[0], NODE_Y[0]);
            path.curveTo(400, 350, 450, 215, NODE_X[1], NODE_Y[1]);
            path.curveTo(860, 190, 940, 210, NODE_X[2], NODE_Y[2]);
            path.curveTo(1320, 395, 1395, 205, NODE_X[3], NODE_Y[3]);
            g.setStroke(new BasicStroke(24, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[]{3, 2}, 0));
            g.setColor(new Color(103, 189, 126, 130));
            g.draw(path);
            g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[]{2, 3}, 0));
            g.setColor(new Color(255, 255, 255, 225));
            g.draw(path);
        }

        private void paintLandscape(Graphics2D g) {
            GeneralPath hill = new GeneralPath();
            hill.moveTo(0, 366);
            hill.curveTo(340, 275, 480, 441, 825, 366);
            hill.curveTo(1120, 295, 1380, 425, 1840, 335);
            hill.lineTo(1840, WORLD_HEIGHT);
            hill.lineTo(0, WORLD_HEIGHT);
            hill.closePath();
            g.setPaint(new java.awt.GradientPaint(0, 360, new Color(155, 220, 151), 0, WORLD_HEIGHT, new Color(98, 185, 128)));
            g.fill(hill);
            g.setColor(new Color(255, 255, 255, 48));
            g.setStroke(new BasicStroke(4));
            g.drawArc(30, 360, 1780, 180, 0, 180);
            g.setColor(new Color(115, 210, 225, 205));
            GeneralPath river = new GeneralPath();
            river.moveTo(0, 465);
            river.curveTo(320, 430, 470, 502, 770, 463);
            river.curveTo(1110, 420, 1330, 494, 1840, 450);
            river.lineTo(1840, 520);
            river.lineTo(0, 520);
            river.closePath();
            g.fill(river);
        }
    }

    private final class StageNode extends JButton {
        private final int number;

        StageNode(int number) {
            this.number = number;
            setToolTipText(TITLES[number - 1] + " · " + SUBTITLES[number - 1]);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent event) { animateHover(true); }
                @Override public void mouseExited(MouseEvent event) { animateHover(false); }
            });
        }

        private float hoverAmount;
        private Timer hoverTimer;

        private void animateHover(boolean hovering) {
            if (hoverTimer != null) hoverTimer.stop();
            float start = hoverAmount;
            float end = hovering ? 1f : 0f;
            long startedAt = System.currentTimeMillis();
            hoverTimer = new Timer(16, event -> {
                double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / 150d);
                double eased = 1 - Math.pow(1 - progress, 3);
                hoverAmount = (float) (start + (end - start) * eased);
                repaint();
                if (progress >= 1d) hoverTimer.stop();
            });
            hoverTimer.start();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(0, -5 * hoverAmount);
            int stars = number == 1 ? service.stars(firstMission()) : number == 3 ? service.stars(thirdMission()) : 0;
            boolean locked = number == 2 || number == 4;
            boolean demo = number == 3;
            boolean selected = number == selectedStage;
            Color face = locked ? new Color(218, 224, 234) : stars > 0 ? new Color(66, 190, 131)
                    : demo ? new Color(48, 180, 217) : new Color(112, 86, 217);
            Color shade = locked ? new Color(183, 191, 204) : stars > 0 ? new Color(37, 136, 91)
                    : demo ? new Color(22, 130, 167) : new Color(79, 64, 167);
            if (selected) {
                g.setColor(new Color(255, 211, 107, 110));
                g.fillRoundRect(1, 1, 86, 86, 33, 33);
            }
            g.setColor(shade);
            g.fillRoundRect(7, 9, 74, 74, 28, 28);
            g.setColor(face);
            g.fillRoundRect(7, 3, 74, 74, 28, 28);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(5));
            g.drawRoundRect(8, 4, 72, 72, 27, 27);
            if (locked) {
                g.setColor(new Color(153, 163, 178));
                g.setStroke(new BasicStroke(5));
                g.drawRoundRect(33, 31, 23, 19, 7, 7);
                g.drawArc(37, 20, 16, 23, 0, 180);
            } else {
                g.setFont(new Font("Malgun Gothic", Font.BOLD, 29));
                String icon = stars > 0 ? "✓" : ICONS[number - 1];
                int width = g.getFontMetrics().stringWidth(icon);
                g.drawString(icon, 44 - width / 2, 52);
            }
            if (stars > 0) {
                g.setColor(new Color(255, 211, 107));
                g.fillRoundRect(56, -1, 36, 20, 11, 11);
                g.setColor(new Color(127, 82, 20));
                g.setFont(new Font("Malgun Gothic", Font.BOLD, 10));
                g.drawString("★".repeat(Math.min(stars, 3)), 61, 13);
            }
            g.dispose();
        }
    }

    private static final class MascotMarker extends JPanel {
        MascotMarker() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            Theme.drawGiryong(g, 0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }
}
