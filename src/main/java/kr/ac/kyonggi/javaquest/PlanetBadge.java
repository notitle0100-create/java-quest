package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/**
 * 인게임 화면 머리글에 붙는 행성 표지(행성 그림 + "WORLD 01 지구" 알약).
 * 알약 색은 월드맵의 스테이지 카드 색({@link JourneyMapPanel#BOX})과 같아서, 맵에서 누른 행성과 바로 이어져 보인다.
 */
final class PlanetBadge extends JComponent {
    private static final int DISC = 70;
    private final int world;

    PlanetBadge(int chapterNumber) {
        world = Math.max(1, Math.min(JourneyMapPanel.WORLD_NAMES.length, chapterNumber));
        setOpaque(false);
        setPreferredSize(new Dimension(280, 80));
        setMinimumSize(new Dimension(240, 80));
        setMaximumSize(new Dimension(300, 80));
    }

    /** 행성 포인트 색(맵 스테이지 카드 윗면 색). 머리글 아래 띠 등 다른 곳에서도 같은 색을 쓴다. */
    static Color color(int chapterNumber) {
        int index = Math.max(1, Math.min(JourneyMapPanel.WORLD_NAMES.length, chapterNumber)) - 1;
        return JourneyMapPanel.BOX[index][0];
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int height = getHeight();
        Color top = JourneyMapPanel.BOX[world - 1][0];
        Color shade = JourneyMapPanel.BOX[world - 1][1];

        // 알약: 행성 색 바탕에 흰 테두리. 왼쪽 끝은 행성 그림 아래로 들어간다.
        int pillHeight = 56;
        int pillX = DISC / 2;
        int pillY = (height - pillHeight) / 2;
        RoundRectangle2D pill = new RoundRectangle2D.Float(pillX, pillY, getWidth() - pillX - 2, pillHeight, pillHeight, pillHeight);
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new RoundRectangle2D.Float(pillX, pillY + 3, getWidth() - pillX - 2, pillHeight, pillHeight, pillHeight));
        g.setPaint(new GradientPaint(0, pillY, top, 0, pillY + pillHeight, shade));
        g.fill(pill);
        g.setColor(new Color(255, 255, 255, 220));
        g.setStroke(new BasicStroke(2f));
        g.draw(pill);

        int textX = DISC + 16;
        g.setColor(new Color(255, 255, 255, 215));
        g.setFont(new Font("Malgun Gothic", Font.BOLD, 13));
        g.drawString("WORLD %02d".formatted(world), textX, pillY + 20);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Malgun Gothic", Font.BOLD, 26));
        g.drawString(JourneyMapPanel.WORLD_NAMES[world - 1], textX, pillY + 48);

        drawPlanet(g, 2, (height - DISC) / 2, DISC - 4);
        g.dispose();
    }

    /** 맵의 행성 그림과 같은 느낌으로 단순하게 그린 평면 행성. */
    private void drawPlanet(Graphics2D g, int x, int y, int d) {
        Ellipse2D disc = new Ellipse2D.Float(x, y, d, d);
        java.awt.Shape oldClip = g.getClip();
        switch (world) {
            case 1 -> { // 지구: 파란 바다, 초록 대륙, 흰 구름
                g.setColor(new Color(52, 118, 224));
                g.fill(disc);
                g.setClip(disc);
                g.setColor(new Color(96, 196, 124));
                g.fill(new Ellipse2D.Float(x + d * 0.10f, y + d * 0.18f, d * 0.42f, d * 0.34f));
                g.fill(new Ellipse2D.Float(x + d * 0.50f, y + d * 0.52f, d * 0.40f, d * 0.36f));
                g.setColor(new Color(255, 255, 255, 190));
                g.fill(new RoundRectangle2D.Float(x + d * 0.30f, y + d * 0.10f, d * 0.46f, d * 0.12f, d, d));
                g.fill(new RoundRectangle2D.Float(x + d * 0.08f, y + d * 0.66f, d * 0.36f, d * 0.10f, d, d));
            }
            case 2 -> { // 달: 라벤더빛 회색에 크레이터
                g.setColor(new Color(206, 208, 238));
                g.fill(disc);
                g.setClip(disc);
                g.setColor(new Color(150, 154, 210));
                g.fill(new Ellipse2D.Float(x + d * 0.18f, y + d * 0.22f, d * 0.22f, d * 0.22f));
                g.fill(new Ellipse2D.Float(x + d * 0.58f, y + d * 0.16f, d * 0.16f, d * 0.16f));
                g.fill(new Ellipse2D.Float(x + d * 0.48f, y + d * 0.56f, d * 0.28f, d * 0.28f));
                g.fill(new Ellipse2D.Float(x + d * 0.14f, y + d * 0.64f, d * 0.14f, d * 0.14f));
            }
            case 3 -> { // 토성: 베이지 줄무늬 몸통과 보랏빛 고리
                AffineTransform tilt = AffineTransform.getRotateInstance(Math.toRadians(-18), x + d / 2.0, y + d / 2.0);
                Ellipse2D ring = new Ellipse2D.Float(x - d * 0.22f, y + d * 0.36f, d * 1.44f, d * 0.28f);
                g.setStroke(new BasicStroke(d * 0.08f));
                g.setColor(new Color(178, 156, 240));
                g.draw(tilt.createTransformedShape(ring));
                g.setColor(new Color(236, 204, 156));
                g.fill(disc);
                g.setClip(disc);
                g.setColor(new Color(204, 160, 108));
                g.fill(new java.awt.geom.Rectangle2D.Float(x, y + d * 0.20f, d, d * 0.12f));
                g.fill(new java.awt.geom.Rectangle2D.Float(x, y + d * 0.62f, d, d * 0.10f));
                g.setClip(oldClip);
                // 고리의 앞쪽 절반만 몸통 위에 다시 그린다.
                Arc2D front = new Arc2D.Float(x - d * 0.22f, y + d * 0.36f, d * 1.44f, d * 0.28f, 180, 180, Arc2D.OPEN);
                g.setStroke(new BasicStroke(d * 0.08f));
                g.setColor(new Color(178, 156, 240));
                g.draw(tilt.createTransformedShape(front));
            }
            default -> { // 태양: 주황 구체와 바깥 빛
                g.setColor(new Color(255, 160, 90, 90));
                g.fill(new Ellipse2D.Float(x - 3, y - 3, d + 6, d + 6));
                g.setPaint(new RadialGradientPaint(x + d * 0.4f, y + d * 0.38f, d * 0.7f,
                        new float[]{0f, 1f}, new Color[]{new Color(255, 210, 120), new Color(232, 96, 56)}));
                g.fill(disc);
            }
        }
        g.setClip(oldClip);
        g.setColor(new Color(255, 255, 255, 230));
        g.setStroke(new BasicStroke(2f));
        g.draw(disc);
    }
}
