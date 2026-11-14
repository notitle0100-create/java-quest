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

/** 달(챕터 2) 옷. 월드맵의 달 월드와 같은 밤하늘·크레이터 색감을 쓴다. */
final class MoonSkin extends PlanetSkin {
    static final MoonSkin INSTANCE = new MoonSkin();

    private static final Color SKY_TOP = new Color(20, 22, 46);
    private static final Color SKY_BOTTOM = new Color(38, 42, 68);
    private static final Color INK = new Color(242, 244, 251);
    private static final Color MUTED = new Color(185, 191, 212);
    private static final Color SILVER = new Color(174, 194, 230);
    private static final Color SILVER_BRIGHT = new Color(214, 226, 246);
    private static final Color LINE = new Color(214, 226, 246, 70);
    private static final Color GLASS = new Color(13, 17, 34, 209);
    private static final Color NIGHT = new Color(24, 27, 50);
    private static final Color SLATE = new Color(74, 78, 116);
    private static final Color ICE_FACE = new Color(237, 241, 250);
    private static final Color FACE_INK = new Color(42, 46, 66);

    private MoonSkin() {
    }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return SILVER; }
    @Override Color accentText() { return SILVER_BRIGHT; }
    @Override Color success() { return new Color(138, 214, 170); }
    @Override Color danger() { return new Color(240, 138, 138); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(24, 27, 50); }
    @Override Color codeInk() { return new Color(240, 236, 250); }

    @Override Color chipSelected() { return new Color(79, 75, 98); }
    @Override Color chipSelectedBorder() { return SILVER; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return SLATE; }
    @Override Color cardBackBorder() { return SILVER; }
    @Override Color cardBackInk() { return SILVER_BRIGHT; }
    @Override Color cardFace() { return ICE_FACE; }
    @Override Color cardFaceInk() { return FACE_INK; }
    @Override Color cardMatched() { return new Color(74, 140, 108); }

    @Override Color arenaSky() { return new Color(26, 28, 48); }
    @Override Color arenaGround() { return new Color(58, 62, 86); }
    @Override Color arenaBorder() { return SILVER; }
    @Override Color wordFill() { return new Color(237, 241, 250, 245); }
    @Override Color wordBorder() { return SILVER; }
    @Override Color wordInk() { return FACE_INK; }
    @Override Color wordBorderWrong() { return new Color(196, 130, 140); }
    @Override Color arenaCloud() { return new Color(174, 194, 230, 34); }
    @Override Color panelFill() { return new Color(13, 17, 34, 215); }
    @Override Color panelBorder() { return new Color(174, 194, 230, 150); }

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

        int radius = Math.max(90, Math.min(width, height) * 30 / 100);
        int centerX = width * 78 / 100;
        int centerY = Math.max(radius * 55 / 100, height * 22 / 100);
        paintMoon(g, centerX, centerY, radius);
        paintGround(g, width, height);
    }

    private void paintStars(Graphics2D g, int width, int height) {
        Random random = new Random(20251114L);
        int count = Math.max(45, width * height / 9000);
        for (int index = 0; index < count; index++) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            int size = 1 + random.nextInt(2);
            int alpha = 80 + random.nextInt(140);
            g.setColor(random.nextInt(4) == 0 ? new Color(214, 226, 246, alpha) : new Color(226, 230, 255, alpha));
            g.fillOval(x, y, size, size);
        }
    }

    private void paintMoon(Graphics2D graphics, int centerX, int centerY, int radius) {
        Ellipse2D disk = new Ellipse2D.Double(centerX - radius, centerY - radius, radius * 2.0, radius * 2.0);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.clip(disk);
        g.setPaint(new RadialGradientPaint(
                centerX - radius * 0.3f, centerY - radius * 0.3f, radius * 1.3f,
                new float[] {0f, 0.7f, 1f},
                new Color[] {new Color(231, 234, 243), new Color(194, 199, 216), new Color(154, 160, 184)}));
        g.fill(disk);

        double[][] craters = {
            {0.20, 0.10, 0.14}, {-0.25, 0.28, 0.10}, {0.30, 0.42, 0.09},
            {-0.05, -0.30, 0.08}, {0.05, 0.22, 0.12}, {-0.40, -0.05, 0.07}, {0.42, -0.10, 0.06}
        };
        for (double[] c : craters) {
            double cx = centerX + c[0] * radius;
            double cy = centerY + c[1] * radius;
            double cr = c[2] * radius;
            g.setColor(new Color(120, 126, 150, 115));
            g.fill(new Ellipse2D.Double(cx - cr, cy - cr, cr * 2, cr * 2));
            g.setColor(new Color(255, 255, 255, 90));
            double hr = cr * 0.7;
            g.fill(new Ellipse2D.Double(cx - cr * 0.25 - hr, cy - cr * 0.25 - hr, hr * 2, hr * 2));
            g.setColor(new Color(120, 126, 150, 100));
            double ir = cr * 0.55;
            g.fill(new Ellipse2D.Double(cx - ir, cy - ir, ir * 2, ir * 2));
        }
        // 초승 느낌 그림자
        g.setColor(new Color(20, 22, 46, 100));
        g.fill(new Ellipse2D.Double(centerX + radius * 0.55 - radius, centerY - radius, radius * 2.0, radius * 2.0));
        g.dispose();

        graphics.setColor(new Color(214, 226, 246, 80));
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
        g.setPaint(new GradientPaint(0, top, new Color(58, 62, 86), 0, height, new Color(29, 31, 45)));
        g.fill(deck);
        g.setColor(new Color(174, 194, 230, 56));
        g.setStroke(stroke(2));
        g.draw(edge);
        for (int i = 0; i < 5; i++) {
            int gx = (int) ((0.12 + i * 0.19) * width);
            int gy = top + 34 + (i % 2) * 16;
            int gw = 34 - i * 2;
            g.setColor(new Color(16, 17, 30, 140));
            g.fillOval(gx - gw, gy - (int) (gw * 0.42), gw * 2, (int) (gw * 0.84));
            g.setColor(new Color(174, 194, 230, 36));
            g.setStroke(stroke(1.5));
            g.drawArc(gx - gw, gy - 2 - (int) (gw * 0.42), gw * 2, (int) (gw * 0.84), 180, 180);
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
