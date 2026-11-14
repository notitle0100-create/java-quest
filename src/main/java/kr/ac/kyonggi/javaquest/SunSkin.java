package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 태양(챕터 4) 옷. 월드맵의 태양 월드와 같은 어두운 자주빛 밤하늘 + 주황 태양을 쓴다. */
final class SunSkin extends PlanetSkin {
    static final SunSkin INSTANCE = new SunSkin();

    private static final Color SKY_TOP = new Color(20, 16, 40);
    private static final Color SKY_BOTTOM = new Color(74, 24, 36);
    private static final Color INK = new Color(253, 244, 238);
    private static final Color MUTED = new Color(214, 185, 172);
    private static final Color ORANGE = new Color(255, 138, 75);
    private static final Color ORANGE_BRIGHT = new Color(255, 183, 107);
    private static final Color LINE = new Color(255, 200, 160, 70);
    private static final Color GLASS = new Color(30, 14, 22, 207);
    private static final Color NIGHT = new Color(40, 20, 30);
    private static final Color EMBER = new Color(116, 50, 54);
    private static final Color CREAM = new Color(247, 238, 226);
    private static final Color CREAM_INK = new Color(56, 32, 30);

    private SunSkin() {
    }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return ORANGE; }
    @Override Color accentText() { return ORANGE_BRIGHT; }
    @Override Color success() { return new Color(136, 204, 150); }
    @Override Color danger() { return new Color(255, 128, 118); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(34, 18, 26); }
    @Override Color codeInk() { return new Color(250, 238, 230); }

    @Override Color chipSelected() { return new Color(96, 44, 48); }
    @Override Color chipSelectedBorder() { return ORANGE; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return EMBER; }
    @Override Color cardBackBorder() { return ORANGE; }
    @Override Color cardBackInk() { return ORANGE_BRIGHT; }
    @Override Color cardFace() { return CREAM; }
    @Override Color cardFaceInk() { return CREAM_INK; }
    @Override Color cardMatched() { return new Color(74, 140, 108); }

    @Override Color arenaSky() { return new Color(30, 18, 30); }
    @Override Color arenaGround() { return new Color(96, 44, 48); }
    @Override Color arenaBorder() { return ORANGE; }
    @Override Color wordFill() { return new Color(247, 238, 226, 245); }
    @Override Color wordBorder() { return ORANGE; }
    @Override Color wordInk() { return CREAM_INK; }
    @Override Color wordBorderWrong() { return new Color(196, 120, 110); }
    @Override Color arenaCloud() { return new Color(255, 160, 100, 36); }
    @Override Color panelFill() { return new Color(30, 14, 22, 215); }
    @Override Color panelBorder() { return new Color(255, 160, 100, 150); }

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

        int radius = Math.max(120, Math.min(width, height) * 38 / 100);
        int centerX = width * 74 / 100;
        int centerY = Math.max(radius * 40 / 100, height * 16 / 100);
        paintSun(g, centerX, centerY, radius);
        paintGround(g, width, height);
    }

    private void paintStars(Graphics2D g, int width, int height) {
        Random random = new Random(20251114L);
        int count = Math.max(40, width * height / 10000);
        for (int index = 0; index < count; index++) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            int size = 1 + random.nextInt(2);
            int alpha = 70 + random.nextInt(130);
            g.setColor(random.nextInt(3) == 0 ? new Color(255, 206, 150, alpha) : new Color(236, 224, 240, alpha));
            g.fillOval(x, y, size, size);
        }
    }

    private void paintSun(Graphics2D graphics, int centerX, int centerY, int radius) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 바깥 글로우
        int glow = (int) (radius * 1.9);
        g.setPaint(new RadialGradientPaint(
                centerX, centerY, glow,
                new float[] {0f, 0.45f, 1f},
                new Color[] {new Color(255, 140, 70, 120), new Color(255, 110, 60, 45), new Color(255, 110, 60, 0)}));
        g.fillOval(centerX - glow, centerY - glow, glow * 2, glow * 2);
        // 태양 본체
        Ellipse2D disk = new Ellipse2D.Double(centerX - radius, centerY - radius, radius * 2.0, radius * 2.0);
        g.setPaint(new RadialGradientPaint(
                centerX - radius * 0.2f, centerY - radius * 0.2f, radius * 1.15f,
                new float[] {0f, 0.55f, 1f},
                new Color[] {new Color(255, 236, 198), new Color(255, 150, 78), new Color(197, 86, 56)}));
        g.fill(disk);
        // 표면 밴드(살짝)
        g.setColor(new Color(255, 196, 140, 55));
        g.fill(new Ellipse2D.Double(centerX - radius * 0.7, centerY - radius * 0.35, radius * 1.4, radius * 0.22));
        g.setColor(new Color(190, 80, 55, 60));
        g.fill(new Ellipse2D.Double(centerX - radius * 0.6, centerY + radius * 0.25, radius * 1.2, radius * 0.2));
        g.dispose();

        graphics.setColor(new Color(255, 214, 160, 120));
        graphics.setStroke(stroke(1.5));
        graphics.draw(disk);
    }

    private void paintGround(Graphics2D g, int width, int height) {
        int top = height - Math.max(70, height * 14 / 100);
        GeneralPath edge = new GeneralPath();
        edge.moveTo(0, top + 8);
        edge.curveTo(width * .2, top - 10, width * .4, top + 14, width * .6, top + 2);
        edge.curveTo(width * .8, top - 10, width * .92, top + 12, width, top - 2);
        GeneralPath deck = new GeneralPath(edge);
        deck.lineTo(width, height);
        deck.lineTo(0, height);
        deck.closePath();
        g.setPaint(new GradientPaint(0, top, new Color(116, 50, 54), 0, height, new Color(48, 18, 28)));
        g.fill(deck);
        g.setColor(new Color(255, 160, 100, 60));
        g.setStroke(stroke(3));
        g.draw(edge);
        for (int row = 0; row < 3; row++) {
            int y = top + 22 + row * 16;
            g.setColor(new Color(255, 150, 110, 24 + row * 4));
            g.setStroke(stroke(5 - row));
            g.drawArc(-60 + row * 80, y, width / 2, 40, 12, 156);
            g.drawArc(width / 2 - 40 + row * 60, y - 8, width / 2 + 120, 50, 198, 146);
        }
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
