package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Side-scrolling chapter map for the desktop Swing application.
 */
final class JourneyMapPanel extends JPanel {
    private static final int MAP_WIDTH = 1640;
    private static final int MAP_HEIGHT = 520;
    private static final int NODE_SIZE = 96;

    private final LearningService service;
    private final IntConsumer openChapter;
    private final List<NodeButton> nodes = new ArrayList<>();
    private final List<JLabel> chapterLabels = new ArrayList<>();
    private final MascotMarker mascot = new MascotMarker();
    private final JLabel chapterLabel = new JLabel();

    JourneyMapPanel(LearningService service, IntConsumer openChapter) {
        this.service = service;
        this.openChapter = openChapter;
        setLayout(null);
        setOpaque(true);
        setBackground(new Color(248, 251, 255));
        setPreferredSize(new Dimension(MAP_WIDTH, MAP_HEIGHT));
        setMaximumSize(new Dimension(MAP_WIDTH, MAP_HEIGHT));
        setBorder(BorderFactory.createLineBorder(new Color(225, 235, 245)));

        buildHeader();
        buildNodes();
        add(mascot);
        chapterLabel.setHorizontalAlignment(SwingConstants.CENTER);
        chapterLabel.setFont(new Font("Malgun Gothic", Font.BOLD, 14));
        chapterLabel.setForeground(Theme.PURPLE_DARK);
        service.currentChapter().ifPresent(chapter -> chapterLabel.setText(
                "현재 여정 · CHAPTER %02d  %s".formatted(chapter.number(), chapter.title())));
        add(chapterLabel);
    }

    @Override
    public void doLayout() {
        super.doLayout();
        int[] xs = {150, 415, 680, 945, 1210, 1475};
        int[] ys = {300, 205, 300, 205, 300, 205};
        for (int index = 0; index < nodes.size(); index++) {
            nodes.get(index).setBounds(xs[index] - NODE_SIZE / 2, ys[index] - NODE_SIZE / 2, NODE_SIZE, NODE_SIZE);
            chapterLabels.get(index).setBounds(xs[index] - 100, ys[index] + 54, 200, 36);
        }
        int currentIndex = currentChapterIndex();
        NodeButton current = nodes.get(currentIndex);
        mascot.setBounds(current.getX() + 55, current.getY() - 55, 66, 66);
        chapterLabel.setBounds(30, 112, 700, 28);
    }

    private void buildHeader() {
        JLabel brand = new JLabel("JAVA QUEST");
        brand.setFont(new Font("Malgun Gothic", Font.BOLD, 23));
        brand.setForeground(Theme.INK);
        add(brand);
        brand.setBounds(30, 24, 220, 34);

        JLabel world = new JLabel("자바 숲을 가로지르는 학습 여정");
        world.setFont(new Font("Malgun Gothic", Font.BOLD, 18));
        world.setForeground(Theme.PURPLE_DARK);
        world.setHorizontalAlignment(SwingConstants.CENTER);
        add(world);
        world.setHorizontalAlignment(SwingConstants.LEFT);
        world.setBounds(30, 67, 500, 30);

        JLabel status = new JLabel("연속 학습 " + service.user().streakDays() + "일     획득 별 " + service.totalStars());
        status.setFont(new Font("Malgun Gothic", Font.BOLD, 15));
        status.setForeground(Theme.INK);
        status.setHorizontalAlignment(SwingConstants.RIGHT);
        add(status);
        status.setBounds(1160, 28, 430, 30);
    }

    private void buildNodes() {
        for (Chapter chapter : service.chapters()) {
            boolean unlocked = service.isChapterUnlocked(chapter);
            boolean completed = service.isChapterComplete(chapter);
            NodeButton node = new NodeButton(
                    chapter.number(), chapter.title(), unlocked, completed,
                    chapter.number() - 1 == currentChapterIndex());
            node.addActionListener(event -> {
                if (unlocked) {
                    openChapter.accept(chapter.number());
                }
            });
            nodes.add(node);
            add(node);
            JLabel label = new JLabel("<html><center>CHAPTER %02d<br>%s</center></html>".formatted(chapter.number(), chapter.title()), SwingConstants.CENTER);
            label.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
            label.setForeground(unlocked ? Theme.INK : Theme.MUTED);
            chapterLabels.add(label);
            add(label);
        }
    }

    private int currentChapterIndex() {
        return service.currentChapter().map(chapter -> chapter.number() - 1).orElse(0);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new java.awt.GradientPaint(0, 0, new Color(238, 249, 255), 0, MAP_HEIGHT, new Color(245, 250, 242)));
        g.fillRect(0, 0, MAP_WIDTH, MAP_HEIGHT);
        paintSkyDecorations(g, 0);
        paintTrail(g, 0);
        paintGroundDecorations(g, 0);
        g.dispose();
    }

    private void paintSkyDecorations(Graphics2D g, int x) {
        g.setColor(new Color(255, 226, 147));
        g.fillOval(x + 1370, 68, 76, 76);
        g.setColor(new Color(255, 239, 188, 110));
        g.fillOval(x + 1354, 52, 108, 108);
        g.setColor(new Color(228, 239, 255));
        for (int cloudX : new int[]{250, 735, 1260}) {
            g.fillOval(cloudX, 137, 76, 26);
            g.fillOval(cloudX + 30, 124, 70, 42);
            g.fillOval(cloudX + 67, 140, 66, 23);
        }
        g.setColor(new Color(228, 244, 255));
        g.fillRoundRect(24, 120, 705, 42, 20, 20);
        g.setColor(new Color(65, 150, 190));
        g.setFont(new Font("Malgun Gothic", Font.BOLD, 14));
        g.drawString("방향키 또는 스크롤로 챕터를 살펴보세요. 열린 챕터를 누르면 네 가지 미션이 시작돼요.", 44, 146);
    }

    private void paintTrail(Graphics2D g, int x) {
        int[] xs = {150, 415, 680, 945, 1210, 1475};
        int[] ys = {300, 205, 300, 205, 300, 205};
        GeneralPath path = new GeneralPath();
        path.moveTo(x + xs[0], ys[0]);
        for (int index = 1; index < xs.length; index++) {
            int previousX = x + xs[index - 1];
            int previousY = ys[index - 1];
            int nextX = x + xs[index];
            int nextY = ys[index];
            path.curveTo(previousX, previousY + 66, nextX, nextY - 66, nextX, nextY);
        }
        g.setStroke(new BasicStroke(28, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(215, 234, 247));
        g.draw(path);
        g.setStroke(new BasicStroke(13, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        g.draw(path);
    }

    private void paintGroundDecorations(Graphics2D g, int x) {
        g.setColor(new Color(204, 239, 198));
        g.fillOval(x + 30, 418, 380, 115);
        g.fillOval(x + 430, 433, 420, 105);
        g.fillOval(x + 885, 414, 430, 125);
        g.fillOval(x + 1260, 432, 350, 105);
        g.setColor(new Color(99, 185, 102));
        drawTree(g, x + 330, 408);
        drawTree(g, x + 790, 431);
        drawTree(g, x + 1330, 411);
        g.setColor(new Color(255, 207, 73));
        g.fillOval(x + 535, 366, 18, 18);
        g.fillOval(x + 550, 358, 18, 18);
        g.fillOval(x + 1100, 361, 20, 20);
    }

    private void drawTree(Graphics2D g, int x, int y) {
        g.setColor(new Color(122, 82, 48));
        g.fillRoundRect(x + 19, y + 33, 11, 25, 6, 6);
        g.setColor(new Color(80, 174, 101));
        g.fillOval(x, y, 50, 52);
        g.setColor(new Color(117, 203, 120));
        g.fillOval(x + 9, y + 6, 20, 22);
    }

    private static final class NodeButton extends JButton {
        private final int chapterNumber;
        private final String chapterTitle;
        private final boolean unlocked;
        private final boolean completed;
        private final boolean current;

        NodeButton(int chapterNumber, String chapterTitle, boolean unlocked, boolean completed, boolean current) {
            this.chapterNumber = chapterNumber;
            this.chapterTitle = chapterTitle;
            this.unlocked = unlocked;
            this.completed = completed;
            this.current = current;
            setToolTipText("Chapter %02d. %s".formatted(chapterNumber, chapterTitle));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - 8;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            Color fill = !unlocked ? new Color(204, 211, 218) : completed ? Theme.GREEN : Theme.PURPLE;
            Color shadow = !unlocked ? new Color(172, 181, 191) : completed ? new Color(27, 135, 80) : Theme.PURPLE_DARK;
            if (current) {
                g.setColor(new Color(255, 206, 56));
                g.fillOval(x - 7, y - 7, size + 14, size + 14);
            }
            g.setColor(shadow);
            g.fillOval(x, y + 6, size, size);
            g.setColor(fill);
            g.fillOval(x, y, size, size);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Malgun Gothic", Font.BOLD, 22));
            String text = unlocked ? (completed ? "★" : String.valueOf(chapterNumber)) : "🔒";
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, getWidth() / 2 - textWidth / 2, getHeight() / 2 + 8);
            g.dispose();
        }
    }

    private static final class MascotMarker extends JPanel {
        MascotMarker() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillOval(2, 5, 62, 62);
            Theme.drawGiryong(g, 3, 0, 60, 70);
            g.dispose();
        }
    }
}
