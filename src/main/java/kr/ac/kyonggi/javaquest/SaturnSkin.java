package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 토성(챕터 3) 옷. 월드맵의 토성 월드와 같은 색과 그림체를 쓴다. */
final class SaturnSkin extends PlanetSkin {
    static final SaturnSkin INSTANCE = new SaturnSkin();

    private static final Color SKY_TOP = new Color(15, 18, 39);
    private static final Color SKY_BOTTOM = new Color(48, 32, 62);
    private static final Color INK = new Color(250, 247, 255);
    private static final Color MUTED = new Color(196, 190, 214);
    private static final Color GOLD = new Color(255, 204, 147);
    private static final Color GOLD_TEXT = new Color(255, 218, 166);
    private static final Color AMBER = new Color(232, 180, 126);
    private static final Color LINE = new Color(231, 224, 248, 70);
    private static final Color GLASS = new Color(13, 18, 36, 190);
    private static final Color NIGHT = new Color(24, 26, 50);
    private static final Color PLUM = new Color(88, 66, 91);
    private static final Color CREAM = new Color(247, 238, 226);
    private static final Color CREAM_INK = new Color(44, 34, 56);

    private SaturnSkin() {
    }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return GOLD; }
    @Override Color accentText() { return GOLD_TEXT; }
    @Override Color success() { return new Color(126, 220, 166); }
    @Override Color danger() { return new Color(255, 128, 128); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(22, 24, 46); }
    @Override Color codeInk() { return new Color(240, 236, 250); }

    @Override Color chipSelected() { return new Color(79, 59, 98); }
    @Override Color chipSelectedBorder() { return AMBER; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return PLUM; }
    @Override Color cardBackBorder() { return AMBER; }
    @Override Color cardBackInk() { return GOLD_TEXT; }
    @Override Color cardFace() { return CREAM; }
    @Override Color cardFaceInk() { return CREAM_INK; }
    @Override Color cardMatched() { return new Color(74, 140, 108); }

    @Override Color arenaSky() { return new Color(20, 21, 44); }
    @Override Color arenaGround() { return new Color(91, 70, 98); }
    @Override Color arenaBorder() { return AMBER; }
    @Override Color wordFill() { return new Color(247, 238, 226, 245); }
    @Override Color wordBorder() { return AMBER; }
    @Override Color wordInk() { return CREAM_INK; }
    @Override Color wordBorderWrong() { return new Color(196, 120, 130); }
    @Override Color arenaCloud() { return new Color(236, 181, 129, 38); }
    @Override Color panelFill() { return new Color(13, 18, 36, 215); }
    @Override Color panelBorder() { return new Color(232, 180, 126, 150); }

    @Override
    JPanel card() {
        return new GlassCard();
    }

    @Override
    JButton ghostButton(String text) {
        JButton button = Theme.ghostButton(text);
        button.setForeground(INK);
        button.setBackground(NIGHT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(9, 15, 9, 15)));
        return button;
    }

    @Override
    void paintBackground(Graphics2D g, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, height, SKY_BOTTOM));
        g.fillRect(0, 0, width, height);
        paintStars(g, width, height);

        int planetSize = Math.max(170, Math.min(width, height) * 34 / 100);
        int centerX = width * 74 / 100;
        int centerY = Math.max(planetSize * 45 / 100, height * 19 / 100);
        paintRings(g, centerX, centerY, planetSize, false);
        paintPlanet(g, centerX - planetSize / 2, centerY - planetSize / 2, planetSize);
        paintRings(g, centerX, centerY, planetSize, true);
        paintCloudDeck(g, width, height);
    }

    private void paintStars(Graphics2D g, int width, int height) {
        Random random = new Random(20251112L);
        int count = Math.max(40, width * height / 9000);
        for (int index = 0; index < count; index++) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            int size = 1 + random.nextInt(3);
            int alpha = 70 + random.nextInt(150);
            g.setColor(random.nextInt(4) == 0 ? new Color(247, 215, 175, alpha) : new Color(225, 228, 255, alpha));
            g.fillOval(x, y, size, size);
        }
    }

    private void paintRings(Graphics2D g, int centerX, int centerY, int planetSize, boolean front) {
        double scale = planetSize / 260.0;
        int ringWidth = (int) (planetSize * 3.4);
        int ringHeight = (int) (planetSize * 0.9);
        int x = centerX - ringWidth / 2;
        int y = centerY - ringHeight / 2;
        AffineTransform before = g.getTransform();
        g.rotate(-.115, centerX, centerY);
        if (!front) {
            g.setColor(new Color(79, 59, 98, 115));
            g.setStroke(stroke(56 * scale));
            g.drawOval(x, y, ringWidth, ringHeight);
            g.setColor(new Color(157, 111, 94, 155));
            g.setStroke(stroke(30 * scale));
            g.drawOval(x, y, ringWidth, ringHeight);
            g.setColor(new Color(246, 207, 154, 220));
            g.setStroke(stroke(5 * scale));
            g.drawOval(x, y, ringWidth, ringHeight);
            int insetX = ringWidth * 46 / 1000;
            int insetY = ringHeight * 85 / 1000;
            g.setColor(new Color(103, 80, 120, 170));
            g.setStroke(stroke(14 * scale));
            g.drawOval(x + insetX, y + insetY, ringWidth - 2 * insetX, ringHeight - 2 * insetY);
            insetX = ringWidth * 76 / 1000;
            insetY = ringHeight * 165 / 1000;
            g.setColor(new Color(222, 181, 135, 125));
            g.setStroke(stroke(4 * scale));
            g.drawOval(x + insetX, y + insetY, ringWidth - 2 * insetX, ringHeight - 2 * insetY);
        } else {
            g.setColor(new Color(232, 180, 126, 225));
            g.setStroke(stroke(23 * scale));
            g.drawArc(x, y, ringWidth, ringHeight, 180, 180);
            g.setColor(new Color(255, 228, 184, 240));
            g.setStroke(stroke(4 * scale));
            g.drawArc(x, y, ringWidth, ringHeight, 180, 180);
        }
        g.setTransform(before);
    }

    private void paintPlanet(Graphics2D graphics, int x, int y, int size) {
        Ellipse2D disk = new Ellipse2D.Double(x, y, size, size);
        double scale = size / 260.0;
        Graphics2D g = (Graphics2D) graphics.create();
        g.clip(disk);
        g.setPaint(new GradientPaint(x, y, new Color(246, 211, 158), x + size, y + size, new Color(139, 91, 82)));
        g.fill(disk);
        for (int band = 0; band < 9; band++) {
            int bandY = y + (int) ((35 + band * 31) * scale);
            int alpha = band % 2 == 0 ? 78 : 42;
            boolean dark = band % 3 == 0;
            g.setColor(new Color(dark ? 105 : 255, dark ? 72 : 226, dark ? 82 : 176, alpha));
            g.fillOval(x - (int) (22 * scale), bandY, size + (int) (44 * scale), (int) ((17 + band % 3 * 5) * scale));
        }
        g.setColor(new Color(115, 70, 74, 145));
        g.fillOval(x + (int) (86 * scale), y + (int) (142 * scale), (int) (67 * scale), (int) (24 * scale));
        g.setColor(new Color(255, 237, 202, 100));
        g.fillOval(x + (int) (66 * scale), y + (int) (41 * scale), (int) (95 * scale), (int) (19 * scale));
        g.dispose();
        graphics.setColor(new Color(255, 231, 185, 120));
        graphics.setStroke(stroke(2));
        graphics.draw(disk);
        graphics.setColor(new Color(21, 20, 40, 55));
        graphics.fillArc(x, y, size, size, 255, 175);
    }

    private void paintCloudDeck(Graphics2D g, int width, int height) {
        int top = height - Math.max(72, height * 12 / 100);
        GeneralPath edge = new GeneralPath();
        edge.moveTo(0, top + 10);
        edge.curveTo(width * .14, top - 9, width * .30, top + 16, width * .46, top + 3);
        edge.curveTo(width * .62, top - 10, width * .80, top + 14, width, top - 5);
        GeneralPath deck = new GeneralPath(edge);
        deck.lineTo(width, height);
        deck.lineTo(0, height);
        deck.closePath();
        g.setPaint(new GradientPaint(0, top, new Color(91, 70, 98), 0, height, new Color(29, 27, 45)));
        g.fill(deck);
        g.setColor(new Color(236, 181, 129, 60));
        g.setStroke(stroke(3));
        g.draw(edge);
        for (int row = 0; row < 3; row++) {
            int y = top + 22 + row * 18;
            g.setColor(new Color(218, 166, 142, 26 + row * 4));
            g.setStroke(stroke(6 - row));
            g.drawArc(-80 + row * 90, y, width / 2, 40, 12, 156);
            g.drawArc(width / 2 - 40 + row * 60, y - 8, width / 2 + 120, 50, 198, 146);
        }
        paintStorm(g, width * 22 / 100, top + 38, 96, 26);
        paintStorm(g, width * 71 / 100, top + 52, 128, 32);
    }

    private void paintStorm(Graphics2D g, int centerX, int centerY, int width, int height) {
        g.setColor(new Color(23, 23, 41, 120));
        g.fillOval(centerX - width / 2, centerY - height / 2, width, height);
        g.setColor(new Color(236, 196, 150, 70));
        g.setStroke(stroke(2));
        g.drawArc(centerX - width / 2 + 8, centerY - height / 2 + 5, width - 16, height - 10, 20, 200);
    }

    private static BasicStroke stroke(double width) {
        return new BasicStroke((float) Math.max(1, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /** 반투명한 어두운 유리판. 월드맵의 스테이지 이름 상자와 같은 느낌이다. */
    private static final class GlassCard extends JPanel {
        GlassCard() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(GLASS);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.setColor(LINE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.dispose();
        }
    }
}
