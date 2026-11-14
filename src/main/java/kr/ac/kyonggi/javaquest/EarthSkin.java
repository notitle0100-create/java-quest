package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;

/** 지구(챕터 1) 옷. 월드맵의 지구 월드(맑은 하늘, 해, 산, 초록 언덕, 강)와 같은 색과 그림체를 쓴다. */
final class EarthSkin extends PlanetSkin {
    static final EarthSkin INSTANCE = new EarthSkin();

    // JourneyMapPanel의 지구 PlanetTheme 값과 같다.
    private static final Color SKY_TOP = new Color(244, 250, 255);
    private static final Color SKY_BOTTOM = new Color(232, 246, 255);
    private static final Color MOUNTAIN = new Color(215, 230, 249);
    private static final Color GROUND_TOP = new Color(155, 220, 151);
    private static final Color GROUND_BOTTOM = new Color(98, 185, 128);
    private static final Color RIVER = new Color(115, 210, 225);
    private static final Color PATH = new Color(188, 151, 103);
    private static final Color SUN = new Color(255, 231, 165);

    // 월드맵 지구 스테이지 글자색.
    private static final Color INK = new Color(35, 50, 82);
    private static final Color MUTED = new Color(83, 99, 125);
    private static final Color FOREST = new Color(58, 140, 92);
    private static final Color FOREST_DARK = new Color(40, 112, 72);

    private EarthSkin() {
    }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return FOREST; }
    @Override Color accentText() { return FOREST_DARK; }

    @Override Color codeBackground() { return new Color(246, 251, 247); }
    @Override Color codeInk() { return INK; }

    @Override Color chipSelected() { return new Color(229, 246, 232); }
    @Override Color chipSelectedBorder() { return GROUND_TOP; }

    @Override Color cardBack() { return GROUND_BOTTOM; }
    @Override Color cardBackBorder() { return FOREST_DARK; }
    @Override Color cardFaceInk() { return INK; }
    @Override Color cardMatched() { return new Color(44, 166, 107); }

    @Override Color arenaSky() { return new Color(225, 245, 255); }
    @Override Color arenaGround() { return GROUND_TOP; }
    @Override Color arenaBorder() { return GROUND_BOTTOM; }
    @Override Color wordBorder() { return PATH; }
    @Override Color wordInk() { return INK; }
    @Override Color panelBorder() { return new Color(155, 200, 160); }

    @Override
    void paintBackground(Graphics2D g, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, height, SKY_BOTTOM));
        g.fillRect(0, 0, width, height);

        int sun = Math.max(70, Math.min(width, height) / 8);
        int sunX = width * 82 / 100;
        int sunY = height * 6 / 100;
        g.setColor(new Color(255, 231, 165, 62));
        g.fillOval(sunX - 24, sunY - 24, sun + 48, sun + 48);
        g.setColor(SUN);
        g.fillOval(sunX, sunY, sun, sun);

        int top = height - Math.max(110, height * 22 / 100);
        int mountainHeight = Math.max(120, height * 30 / 100);
        drawMountain(g, width * 4 / 100, top - mountainHeight * 7 / 10, width * 22 / 100, mountainHeight, MOUNTAIN);
        drawMountain(g, width * 36 / 100, top - mountainHeight * 8 / 10, width * 28 / 100, mountainHeight, blend(MOUNTAIN, .14f));
        drawMountain(g, width * 72 / 100, top - mountainHeight * 6 / 10, width * 22 / 100, mountainHeight, blend(MOUNTAIN, .36f));
        paintClouds(g, width, height);
        paintHills(g, width, height, top);
    }

    private void paintClouds(Graphics2D g, int width, int height) {
        g.setColor(new Color(255, 255, 255, 165));
        int y = height * 14 / 100;
        for (int x : new int[]{width * 15 / 100, width * 45 / 100, width * 72 / 100}) {
            g.fillOval(x, y + 16, 82, 25);
            g.fillOval(x + 28, y, 72, 41);
            g.fillOval(x + 63, y + 18, 70, 23);
        }
    }

    private void paintHills(Graphics2D g, int width, int height, int top) {
        GeneralPath hill = new GeneralPath();
        hill.moveTo(0, top + 20);
        hill.curveTo(width * .18, top - 30, width * .26, top + 50, width * .45, top + 20);
        hill.curveTo(width * .61, top - 15, width * .75, top + 40, width, top - 5);
        hill.lineTo(width, height);
        hill.lineTo(0, height);
        hill.closePath();
        g.setPaint(new GradientPaint(0, top, GROUND_TOP, 0, height, GROUND_BOTTOM));
        g.fill(hill);

        int riverTop = height - Math.max(36, height * 8 / 100);
        GeneralPath river = new GeneralPath();
        river.moveTo(0, riverTop + 8);
        river.curveTo(width * .17, riverTop - 10, width * .26, riverTop + 22, width * .42, riverTop + 6);
        river.curveTo(width * .60, riverTop - 14, width * .72, riverTop + 18, width, riverTop);
        river.lineTo(width, height);
        river.lineTo(0, height);
        river.closePath();
        g.setColor(new Color(RIVER.getRed(), RIVER.getGreen(), RIVER.getBlue(), 205));
        g.fill(river);
        g.setColor(new Color(255, 255, 255, 90));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(width * 20 / 100, riverTop + 14, width * 26 / 100, riverTop + 14);
        g.drawLine(width * 64 / 100, riverTop + 8, width * 71 / 100, riverTop + 8);
    }

    private static void drawMountain(Graphics2D g, int x, int y, int width, int height, Color color) {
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

    /** 흰색 쪽으로 섞는다. 먼 산일수록 옅게 보이게 한다. */
    private static Color blend(Color color, float amount) {
        return new Color(
                Math.round(color.getRed() + (255 - color.getRed()) * amount),
                Math.round(color.getGreen() + (255 - color.getGreen()) * amount),
                Math.round(color.getBlue() + (255 - color.getBlue()) * amount));
    }
}
