package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 하단 메뉴 탭의 단순한 한 색 그림(홈·월드맵·기룡이). 글꼴 기호(⌂ ⌖ ♧)는 컴퓨터마다 모양과 굵기가 달라서
 * 스테이지 카드 그림({@link StageIcons})처럼 도형으로 직접 그린다. 100 x 100 칸에 설계해 두고 크기만 바꿔 그린다.
 */
final class NavIcons {
    private NavIcons() {
    }

    static final int HOME = 0, MAP = 1, CHARACTER = 2;
    private static final double BOX = 100;
    private static final Area[] SHAPES = new Area[3];

    /** g의 현재 좌표계에서 (x, y)에 size x size 크기로 kind(HOME·MAP·CHARACTER) 그림을 color 색으로 그린다. */
    static void draw(Graphics2D g, int kind, double x, double y, double size, Color color) {
        final AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.scale(size / BOX, size / BOX);
        g.setColor(color);
        g.fill(at.createTransformedShape(shape(kind)));
    }

    private static synchronized Area shape(int kind) {
        final int index = Math.max(0, Math.min(2, kind));
        if (SHAPES[index] == null) {
            SHAPES[index] = switch (index) {
                case HOME -> home();
                case MAP -> planet();
                default -> face();
            };
        }
        return SHAPES[index];
    }

    /** 집: 지붕 + 몸통, 문과 굴뚝 */
    private static Area home() {
        final Path2D.Double roof = new Path2D.Double();
        roof.moveTo(50, 13);
        roof.lineTo(91, 49);
        roof.lineTo(9, 49);
        roof.closePath();
        final Area all = new Area(roof);
        all.add(outline(roof, 7f));
        final Area body = new Area(new RoundRectangle2D.Double(20, 44, 60, 44, 9, 9));
        body.subtract(new Area(new RoundRectangle2D.Double(42, 62, 16, 30, 7, 7)));       // 문
        all.add(body);
        all.add(new Area(new Rectangle2D.Double(68, 20, 10, 20)));                         // 굴뚝
        return all;
    }

    /** 고리 달린 행성: 월드맵 */
    private static Area planet() {
        final Area globe = new Area(new Ellipse2D.Double(50 - 26, 54 - 26, 52, 52));
        final AffineTransform tilt = AffineTransform.getRotateInstance(Math.toRadians(-22), 50, 54);
        final Area ring = outline(tilt.createTransformedShape(new Ellipse2D.Double(50 - 46, 54 - 15, 92, 30)), 6.5f);
        // 고리의 위쪽 반은 행성 뒤로 숨고(행성 둘레에 틈을 둔다), 아래쪽 반은 행성 앞을 지난다.
        final Area upperHalf = new Area(tilt.createTransformedShape(new Rectangle2D.Double(-20, 54 - 80, 140, 80)));
        final Area back = new Area(ring);
        back.intersect(upperHalf);
        back.subtract(new Area(new Ellipse2D.Double(50 - 32, 54 - 32, 64, 64)));
        final Area front = new Area(ring);
        front.subtract(upperHalf);
        final Area all = new Area(globe);
        all.add(back);
        all.add(front);
        return all;
    }

    /** 기룡이: 뿔 달린 동그란 얼굴 */
    private static Area face() {
        final Area all = new Area(new Ellipse2D.Double(50 - 31, 58 - 31, 62, 62));
        for (double[] horn : new double[][]{{24, 40, 29, 11, 46, 30}, {76, 40, 71, 11, 54, 30}}) {
            final Path2D.Double triangle = new Path2D.Double();
            triangle.moveTo(horn[0], horn[1]);
            triangle.lineTo(horn[2], horn[3]);
            triangle.lineTo(horn[4], horn[5]);
            triangle.closePath();
            all.add(new Area(triangle));
            all.add(outline(triangle, 4f));
        }
        all.subtract(new Area(new Ellipse2D.Double(38 - 5.5, 56 - 5.5, 11, 11)));          // 눈
        all.subtract(new Area(new Ellipse2D.Double(62 - 5.5, 56 - 5.5, 11, 11)));
        all.subtract(new Area(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                .createStrokedShape(new Arc2D.Double(37, 60, 26, 20, 205, 130, Arc2D.OPEN))));  // 웃는 입
        return all;
    }

    private static Area outline(Shape shape, float width) {
        return new Area(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(shape));
    }
}
