package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.util.function.BiConsumer;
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
import javax.swing.plaf.basic.BasicButtonUI;

/** Web-demo-inspired side-scrolling adventure map for the Swing app. */
final class JourneyMapPanel extends JPanel {
    private static final int WORLD_WIDTH = 1840;
    private static final int WORLD_HEIGHT = 520;
    private static final int[] NODE_X = {248, 680, 1120, 1570};
    private static final int[] NODE_Y = {355, 205, 340, 205};
    private static final String[] TITLES = {"개념 카드", "오류 수정", "정답 수집", "코딩 보스"};
    private static final String[] SUBTITLES = {"용어 짝 맞추기", "코드 고치기", "기룡이를 좌우로 이동", "조건을 만족하는 코드"};
    private static final String[] ICONS = {"1", "2", "3", "4"};
    private static final PlanetTheme[] PLANETS = {
        new PlanetTheme("지구", PlanetKind.EARTH, new Color(244, 250, 255), new Color(232, 246, 255),
                new Color(215, 230, 249), new Color(155, 220, 151), new Color(98, 185, 128),
                new Color(115, 210, 225), new Color(188, 151, 103), new Color(255, 231, 165)),
        new PlanetTheme("달", PlanetKind.MOON, new Color(20, 26, 48), new Color(48, 57, 83),
                new Color(97, 105, 132), new Color(125, 130, 151), new Color(68, 74, 98),
                null, new Color(181, 165, 245), new Color(224, 231, 246)),
        new PlanetTheme("토성", PlanetKind.SATURN, new Color(255, 240, 218), new Color(255, 211, 167),
                new Color(238, 197, 151), new Color(225, 170, 113), new Color(164, 101, 73),
                new Color(226, 181, 105), new Color(169, 112, 66), new Color(255, 229, 166)),
        new PlanetTheme("태양", PlanetKind.SUN, new Color(255, 225, 145), new Color(250, 151, 111),
                new Color(255, 180, 94), new Color(229, 115, 64), new Color(164, 59, 61),
                null, new Color(255, 198, 68), new Color(255, 243, 148))
    };

    private final LearningService service;
    private final BiConsumer<Integer, Integer> openStage;
    private final IntConsumer worldChanged;
    private final JScrollPane mapScroll;
    private final MapWorld world;
    private final JLabel worldProgress = new JLabel();
    private final JLabel worldTitle = Theme.title("");
    private final JLabel worldSubtitle = Theme.label("", 12, Theme.MUTED);
    private final List<JButton> worldButtons = new ArrayList<>();
    private javax.swing.JProgressBar worldProgressBar;
    private int selectedWorld;
    private int selectedStage = 1;
    private Timer scrollTimer;

    JourneyMapPanel(LearningService service, int initialWorld,
                    BiConsumer<Integer, Integer> openStage, IntConsumer worldChanged) {
        this.service = service;
        this.openStage = openStage;
        this.worldChanged = worldChanged;
        selectedWorld = Math.max(1, Math.min(PLANETS.length, initialWorld));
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
        updateWorldHeader();
        updateProgress();
        updateWorldButtons();
    }

    private JPanel buildHeading() {
        JPanel heading = new JPanel(new BorderLayout(20, 0));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(20, 38, 15, 38));
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel eyebrow = Theme.label("JAVA QUEST · PLANET ADVENTURE", 10, new Color(83, 162, 190));
        eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD, 10f));
        titleBlock.add(eyebrow);
        titleBlock.add(javax.swing.Box.createVerticalStrut(4));
        worldTitle.setFont(worldTitle.getFont().deriveFont(Font.BOLD, 27f));
        titleBlock.add(worldTitle);
        titleBlock.add(javax.swing.Box.createVerticalStrut(2));
        titleBlock.add(worldSubtitle);
        titleBlock.add(javax.swing.Box.createVerticalStrut(9));
        JPanel selector = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        selector.setOpaque(false);
        for (int index = 0; index < PLANETS.length; index++) {
            final int worldNumber = index + 1;
            JButton button = new JButton("%02d  %s".formatted(worldNumber, PLANETS[index].name));
            button.setName("world-" + worldNumber);
            button.setUI(new BasicButtonUI());
            button.setFont(new Font("Malgun Gothic", Font.BOLD, 11));
            button.setFocusPainted(false);
            button.setOpaque(true);
            button.setPreferredSize(new Dimension(90, 30));
            button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            button.addActionListener(event -> selectWorld(worldNumber));
            worldButtons.add(button);
            selector.add(button);
        }
        titleBlock.add(selector);
        heading.add(titleBlock, BorderLayout.WEST);

        JPanel progressCard = new JPanel();
        progressCard.setLayout(new javax.swing.BoxLayout(progressCard, javax.swing.BoxLayout.Y_AXIS));
        progressCard.setBackground(new Color(255, 255, 255, 235));
        progressCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 242)),
                BorderFactory.createEmptyBorder(10, 13, 10, 13)));
        worldProgress.setFont(new Font("Malgun Gothic", Font.BOLD, 11));
        worldProgress.setForeground(new Color(92, 106, 132));
        worldProgress.setAlignmentX(Component.LEFT_ALIGNMENT);
        progressCard.add(worldProgress);
        progressCard.add(javax.swing.Box.createVerticalStrut(8));
        worldProgressBar = new javax.swing.JProgressBar(0, 4);
        worldProgressBar.setName("world-progress-bar");
        worldProgressBar.setPreferredSize(new Dimension(205, 8));
        worldProgressBar.setMaximumSize(new Dimension(205, 8));
        worldProgressBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        worldProgressBar.setBorderPainted(false);
        worldProgressBar.setForeground(new Color(83, 190, 153));
        worldProgressBar.setBackground(new Color(231, 235, 243));
        progressCard.add(worldProgressBar);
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
            @Override public void actionPerformed(ActionEvent event) { openStage.accept(selectedWorld, selectedStage); }
        });
    }

    private void selectWorld(int worldNumber) {
        selectedWorld = Math.max(1, Math.min(PLANETS.length, worldNumber));
        selectedStage = 1;
        world.setPlanet(PLANETS[selectedWorld - 1]);
        world.animateToSelection();
        world.repaint();
        updateWorldHeader();
        updateProgress();
        updateWorldButtons();
        animateScroll(0);
        worldChanged.accept(selectedWorld);
    }

    private void updateWorldHeader() {
        PlanetTheme planet = PLANETS[selectedWorld - 1];
        Chapter chapter = currentChapter();
        worldTitle.setText("기룡이와 떠나는 " + planet.name + " 월드");
        worldSubtitle.setText("WORLD %02d · %s  |  네 개의 스테이지를 클리어해 보세요."
                .formatted(selectedWorld, chapter.title()));
    }

    private void updateWorldButtons() {
        for (JButton button : worldButtons) {
            boolean selected = button.getName().equals("world-" + selectedWorld);
            button.setForeground(selected ? Theme.PURPLE_DARK : new Color(105, 117, 139));
            button.setBackground(selected ? new Color(241, 239, 255) : Color.WHITE);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(selected ? new Color(190, 180, 239) : new Color(226, 232, 242)),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        }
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
        int done = service.completedCount(currentChapter());
        worldProgress.setText("이번 월드 진행     " + done + " / 4");
        worldProgressBar.setValue(done);
    }

    private Chapter currentChapter() {
        return service.chapters().get(selectedWorld - 1);
    }

    private Mission missionForStage(int stageNumber) {
        return currentChapter().missions().get(stageNumber - 1);
    }

    private final class MapWorld extends JPanel {
        private final List<StageNode> nodes = new ArrayList<>();
        private final List<JLabel> stageTags = new ArrayList<>();
        private final List<JLabel> stageNames = new ArrayList<>();
        private final List<JLabel> stageDescriptions = new ArrayList<>();
        private final MascotMarker mascot = new MascotMarker();
        private final JLabel speech = new JLabel("개념 카드를 선택 · Enter로 입장", SwingConstants.CENTER);
        private PlanetTheme planet = PLANETS[selectedWorld - 1];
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
                    openStage.accept(selectedWorld, number);
                });
                nodes.add(node);
                add(node);
                JLabel tag = new JLabel("STAGE %02d%s".formatted(stage, stage == 4 ? " · BOSS" : ""), SwingConstants.CENTER);
                tag.setFont(new Font("Malgun Gothic", Font.BOLD, 9));
                tag.setForeground(new Color(116, 128, 151));
                stageTags.add(tag);
                add(tag);
                JLabel title = new JLabel(TITLES[stage - 1], SwingConstants.CENTER);
                title.setFont(new Font("Malgun Gothic", Font.BOLD, 13));
                title.setForeground(new Color(35, 50, 82));
                stageNames.add(title);
                add(title);
                JLabel subtitle = new JLabel(SUBTITLES[stage - 1], SwingConstants.CENTER);
                subtitle.setFont(new Font("Malgun Gothic", Font.PLAIN, 10));
                subtitle.setForeground(new Color(95, 109, 135));
                stageDescriptions.add(subtitle);
                add(subtitle);
            }
        }

        void setPlanet(PlanetTheme nextPlanet) {
            planet = nextPlanet;
            boolean darkSky = planet.kind == PlanetKind.MOON;
            speech.setBackground(darkSky ? new Color(52, 59, 86) : Color.WHITE);
            speech.setForeground(darkSky ? new Color(242, 244, 255) : new Color(71, 83, 109));
            for (JLabel label : stageTags) label.setForeground(darkSky ? new Color(198, 205, 228) : new Color(116, 128, 151));
            for (JLabel label : stageNames) label.setForeground(darkSky ? new Color(246, 247, 255) : new Color(35, 50, 82));
            for (JLabel label : stageDescriptions) label.setForeground(darkSky ? new Color(218, 223, 241) : new Color(95, 109, 135));
            repaint();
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
            g.setPaint(new java.awt.GradientPaint(0, 0, planet.skyTop, 0, WORLD_HEIGHT, planet.skyBottom));
            g.fillRect(0, 0, WORLD_WIDTH, WORLD_HEIGHT);
            paintHorizon(g);
            paintTrail(g);
            paintLandscape(g);
            if (planet.kind == PlanetKind.EARTH) paintEarthAdventureDetails(g);
            g.setColor(planet.kind == PlanetKind.MOON
                    ? new Color(37, 43, 66, 220) : new Color(255, 255, 255, 225));
            g.fillRoundRect(660, WORLD_HEIGHT - 43, 520, 27, 13, 13);
            g.setColor(planet.kind == PlanetKind.MOON ? new Color(231, 234, 247) : new Color(82, 98, 124));
            g.setFont(new Font("Malgun Gothic", Font.BOLD, 10));
            g.drawString("스테이지 선택    ←  →    선택 후 입장    ENTER", 805, WORLD_HEIGHT - 25);
            g.dispose();
        }

        private void paintHorizon(Graphics2D g) {
            switch (planet.kind) {
                case EARTH -> {
                    paintOrb(g, 1070, 35, 102, planet.orb, new Color(255, 231, 165, 62));
                    drawMountain(g, 80, 120, 410, 300, planet.mountain);
                    drawMountain(g, 670, 105, 510, 320, blend(planet.mountain, Color.WHITE, .14f));
                    drawMountain(g, 1330, 126, 400, 280, blend(planet.mountain, Color.WHITE, .36f));
                    paintClouds(g, new Color(255, 255, 255, 165));
                }
                case MOON -> {
                    paintStars(g);
                    paintOrb(g, 1120, 40, 112, planet.orb, new Color(185, 198, 234, 45));
                    g.setColor(new Color(180, 186, 203, 115));
                    g.fillOval(1143, 69, 24, 17);
                    g.fillOval(1190, 93, 15, 11);
                    g.fillOval(1163, 119, 18, 12);
                    drawMountain(g, 80, 130, 410, 290, planet.mountain);
                    drawMountain(g, 670, 110, 510, 315, blend(planet.mountain, Color.WHITE, .08f));
                    drawMountain(g, 1330, 136, 400, 278, blend(planet.mountain, Color.BLACK, .12f));
                }
                case SATURN -> {
                    drawSaturn(g);
                    drawMountain(g, 80, 126, 410, 292, planet.mountain);
                    drawMountain(g, 670, 106, 510, 315, blend(planet.mountain, Color.WHITE, .12f));
                    drawMountain(g, 1330, 132, 400, 280, blend(planet.mountain, Color.BLACK, .08f));
                    paintClouds(g, new Color(255, 255, 255, 100));
                }
                case SUN -> {
                    drawSun(g);
                    drawMountain(g, 80, 145, 410, 275, planet.mountain);
                    drawMountain(g, 670, 118, 510, 305, blend(planet.mountain, Color.WHITE, .1f));
                    drawMountain(g, 1330, 145, 400, 268, blend(planet.mountain, Color.BLACK, .08f));
                }
            }
        }

        private void paintEarthAdventureDetails(Graphics2D g) {
            paintCamp(g, 66, 390);
            paintTrailSign(g, 470, 366);
            paintTrailSign(g, 1365, 368);
            paintFootbridge(g, 883, 447, 142);
        }

        private void paintCamp(Graphics2D g, int x, int baseY) {
            g.setColor(new Color(66, 119, 81, 48));
            g.fillOval(x - 8, baseY - 7, 82, 17);
            g.setColor(new Color(184, 123, 76));
            g.fillPolygon(new int[]{x, x + 31, x + 63}, new int[]{baseY, baseY - 43, baseY}, 3);
            g.setColor(new Color(245, 218, 165));
            g.fillPolygon(new int[]{x + 31, x + 63, x + 63}, new int[]{baseY - 43, baseY, baseY}, 3);
            g.setColor(new Color(105, 76, 57));
            g.fillRoundRect(x + 25, baseY - 21, 13, 21, 5, 5);
            g.setColor(new Color(255, 220, 139));
            g.fillOval(x + 72, baseY - 15, 12, 12);
            g.setColor(new Color(234, 148, 75));
            g.fillOval(x + 75, baseY - 12, 6, 8);
        }

        private void paintTrailSign(Graphics2D g, int centerX, int baseY) {
            g.setColor(new Color(101, 75, 53, 210));
            g.fillRoundRect(centerX - 4, baseY - 52, 8, 54, 4, 4);
            int boardY = baseY - 47;
            g.setColor(new Color(190, 143, 91));
            g.fillRoundRect(centerX - 25, boardY, 48, 17, 5, 5);
            g.fillPolygon(
                    new int[]{centerX + 16, centerX + 31, centerX + 16},
                    new int[]{boardY, boardY + 8, boardY + 17}, 3);
            g.setColor(new Color(255, 236, 194, 220));
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(centerX - 15, boardY + 8, centerX + 15, boardY + 8);
        }

        private void paintFootbridge(Graphics2D g, int x, int y, int width) {
            g.setColor(new Color(55, 104, 119, 72));
            g.fillRoundRect(x - 8, y + 7, width + 16, 22, 8, 8);
            g.setColor(new Color(105, 76, 55));
            g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x + 5, y + 10, x + width - 5, y + 10);
            g.drawLine(x + 5, y + 25, x + width - 5, y + 25);
            g.setColor(new Color(184, 133, 83));
            g.fillRoundRect(x, y + 12, width, 11, 5, 5);
            g.setColor(new Color(235, 194, 132));
            for (int plankX = x + 9; plankX < x + width - 4; plankX += 17) {
                g.drawLine(plankX, y + 13, plankX, y + 21);
            }
        }

        private void paintClouds(Graphics2D g, Color color) {
            g.setColor(color);
            for (int x : new int[]{270, 825, 1430}) {
                g.fillOval(x, 94, 82, 25);
                g.fillOval(x + 28, 78, 72, 41);
                g.fillOval(x + 63, 96, 70, 23);
            }
        }

        private void paintStars(Graphics2D g) {
            g.setColor(new Color(255, 255, 255, 205));
            for (int[] star : new int[][]{
                {150, 58, 3}, {410, 106, 2}, {600, 48, 3}, {870, 72, 2}, {1375, 57, 3},
                {1510, 112, 2}, {1660, 65, 3}, {300, 162, 2}, {940, 145, 2}, {1285, 178, 2}
            }) {
                g.fillOval(star[0], star[1], star[2] * 2, star[2] * 2);
            }
        }

        private void paintOrb(Graphics2D g, int x, int y, int size, Color face, Color halo) {
            g.setColor(halo);
            g.fillOval(x - 24, y - 24, size + 48, size + 48);
            g.setColor(face);
            g.fillOval(x, y, size, size);
        }

        private void drawSaturn(Graphics2D g) {
            int centerX = 1135;
            int centerY = 97;
            java.awt.geom.AffineTransform before = g.getTransform();
            g.rotate(-.16, centerX, centerY);
            g.setColor(new Color(195, 145, 82, 150));
            g.setStroke(new BasicStroke(19));
            g.drawOval(centerX - 92, centerY - 28, 184, 74);
            g.setColor(new Color(255, 227, 170, 230));
            g.setStroke(new BasicStroke(7));
            g.drawOval(centerX - 92, centerY - 28, 184, 74);
            g.setTransform(before);
            paintOrb(g, centerX - 42, centerY - 42, 84, planet.orb, new Color(255, 223, 160, 54));
            g.setColor(new Color(188, 138, 84, 100));
            g.fillOval(centerX - 20, centerY - 16, 17, 11);
            g.fillOval(centerX + 8, centerY + 7, 12, 8);
        }

        private void drawSun(Graphics2D g) {
            int centerX = 1135;
            int centerY = 95;
            g.setColor(new Color(255, 198, 68, 75));
            g.setStroke(new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int angle = 0; angle < 360; angle += 30) {
                double radians = Math.toRadians(angle);
                int innerX = centerX + (int) (67 * Math.cos(radians));
                int innerY = centerY + (int) (67 * Math.sin(radians));
                int outerX = centerX + (int) (91 * Math.cos(radians));
                int outerY = centerY + (int) (91 * Math.sin(radians));
                g.drawLine(innerX, innerY, outerX, outerY);
            }
            paintOrb(g, centerX - 54, centerY - 54, 108, planet.orb, new Color(255, 230, 132, 70));
            g.setColor(new Color(255, 255, 255, 95));
            g.fillOval(centerX - 31, centerY - 32, 23, 12);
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
            g.setColor(withAlpha(planet.path, 145));
            g.draw(path);
            g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[]{2, 3}, 0));
            g.setColor(planet.kind == PlanetKind.MOON ? new Color(235, 231, 255, 220) : new Color(255, 255, 255, 225));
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
            g.setPaint(new java.awt.GradientPaint(0, 360, planet.groundTop, 0, WORLD_HEIGHT, planet.groundBottom));
            g.fill(hill);
            g.setColor(planet.kind == PlanetKind.MOON
                    ? new Color(255, 255, 255, 35) : new Color(255, 255, 255, 48));
            g.setStroke(new BasicStroke(4));
            g.drawArc(30, 360, 1780, 180, 0, 180);
            if (planet.river != null) {
                g.setColor(withAlpha(planet.river, 205));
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
            int stars = number == 1 ? service.stars(missionForStage(1))
                    : number == 3 ? service.stars(missionForStage(3)) : 0;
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

    private static Color withAlpha(Color color, int alpha) {
        if (color == null) return null;
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static Color blend(Color first, Color second, float amount) {
        float ratio = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(first.getRed() + (second.getRed() - first.getRed()) * ratio),
                Math.round(first.getGreen() + (second.getGreen() - first.getGreen()) * ratio),
                Math.round(first.getBlue() + (second.getBlue() - first.getBlue()) * ratio));
    }

    private enum PlanetKind { EARTH, MOON, SATURN, SUN }

    private record PlanetTheme(
            String name,
            PlanetKind kind,
            Color skyTop,
            Color skyBottom,
            Color mountain,
            Color groundTop,
            Color groundBottom,
            Color river,
            Color path,
            Color orb) { }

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
