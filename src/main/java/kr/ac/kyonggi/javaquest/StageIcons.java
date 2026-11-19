package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 월드맵 스테이지 카드에 들어가는 단순한 한 색 그림. 게임 유형별로 하나씩이다.
 * 눈이 카드보다 행성에 먼저 가도록 색 없이 한 가지 색(보통 흰색)의 납작한 모양으로만 그린다.
 *
 * <ol>
 *   <li>1단계 개념 카드(용어 짝 맞추기) = 겹쳐 놓은 카드 두 장</li>
 *   <li>2단계 오류 수정(코드 고치기) = 벌레(버그)</li>
 *   <li>3단계 정답 수집(기룡이를 좌우로 움직여 받기) = 떨어지는 공을 받는 바구니</li>
 *   <li>4단계 코딩 보스(조건을 만족하는 코드) = 왕관</li>
 * </ol>
 *
 * 그림은 100 x 100 칸 안에 도형으로 설계해 두고 원하는 크기로 키우고 줄여 그리므로 어떤 화면 배율에서도 또렷하다.
 */
final class StageIcons {
    private StageIcons() {
    }

    /** 설계 칸의 한 변 */
    private static final double BOX = 100;
    private static final Area[] SHAPES = new Area[4];

    /**
     * g의 현재 좌표계에서 (x, y)에 size x size 크기로 단계(1~4)의 그림을 color 색으로 그린다.
     * shadow가 null이 아니면 그 색의 그림자를 shadowDy만큼 아래에 먼저 깔아 살짝 떠 보이게 한다.
     */
    static void draw(Graphics2D g, int stage, double x, double y, double size, Color color, Color shadow, double shadowDy) {
        final Area shape = shape(stage);
        final double k = size / BOX;
        if (shadow != null) {
            final AffineTransform at = AffineTransform.getTranslateInstance(x, y + shadowDy);
            at.scale(k, k);
            g.setColor(shadow);
            g.fill(at.createTransformedShape(shape));
        }
        final AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.scale(k, k);
        g.setColor(color);
        g.fill(at.createTransformedShape(shape));
    }

    /** 그림이 설계 칸에서 차지하는 가로 비율(가운데 정렬용): 대략 칸의 70% */
    static final double VISIBLE = 0.70;

    private static synchronized Area shape(int stage) {
        final int index = Math.max(1, Math.min(4, stage)) - 1;
        if (SHAPES[index] == null) {
            SHAPES[index] = switch (index) {
                case 0 -> cards();
                case 1 -> bug();
                case 2 -> basket();
                default -> crown();
            };
        }
        return SHAPES[index];
    }

    // ---------------------------------------------------------------- 1단계: 카드 두 장
    private static Area cards() {
        final Area front = new Area(rotated(new RoundRectangle2D.Double(-19, -27, 38, 54, 11, 11), 59, 53, 9));
        final Area back = new Area(rotated(new RoundRectangle2D.Double(-19, -27, 38, 54, 11, 11), 40, 49, -11));
        // 뒤 카드는 테두리만 남기고, 앞 카드와 겹치는 부분은 앞 카드 둘레에 틈을 두고 비운다.
        final Area backRing = outline(back, 6.5f);
        final Area frontClear = new Area(front);
        frontClear.add(outline(front, 9f));
        backRing.subtract(frontClear);
        // 앞 카드 한가운데 동그란 구멍 하나: 카드에 찍힌 무늬
        front.subtract(new Area(rotatedEllipse(59, 53, 8.5)));
        final Area all = new Area(front);
        all.add(backRing);
        return all;
    }

    // ---------------------------------------------------------------- 2단계: 벌레
    private static Area bug() {
        final Area body = new Area(new Ellipse2D.Double(50 - 17, 59 - 21, 34, 42));
        body.subtract(new Area(new Rectangle2D.Double(48.3, 43, 3.4, 40)));           // 등 가운데 갈라진 날개 선
        final Area all = new Area(body);
        all.add(new Area(new Ellipse2D.Double(50 - 9.5, 31 - 9.5, 19, 19)));            // 머리
        final double[][] lines = {
            {45, 24, 38, 13}, {55, 24, 62, 13},                                         // 더듬이
            {35, 48, 18, 40}, {33, 60, 14, 60}, {35, 71, 19, 80},                      // 왼쪽 다리
            {65, 48, 82, 40}, {67, 60, 86, 60}, {65, 71, 81, 80}};                      // 오른쪽 다리
        for (double[] l : lines) all.add(line(l[0], l[1], l[2], l[3], 5f));
        return all;
    }

    // ---------------------------------------------------------------- 3단계: 공을 받는 바구니
    private static Area basket() {
        // 둥근 바구니: 타원의 아랫반쪽 + 윗테두리, 엮은 무늬(가로 한 줄·세로 한 줄)를 비워 낸다.
        final Area bowl = new Area(new Arc2D.Double(17, 26, 66, 56, 180, 180, Arc2D.CHORD));
        bowl.subtract(line(20, 67, 80, 67, 3.2f, BasicStroke.CAP_BUTT));
        bowl.subtract(line(50, 55, 50, 84, 3.2f, BasicStroke.CAP_BUTT));
        final Area all = new Area(bowl);
        all.add(new Area(new RoundRectangle2D.Double(13, 47, 74, 10, 5, 5)));           // 윗테두리
        all.add(new Area(new Ellipse2D.Double(50 - 9.5, 25 - 9.5, 19, 19)));            // 떨어지는 공
        return all;
    }

    // ---------------------------------------------------------------- 4단계: 왕관
    private static Area crown() {
        final Path2D.Double body = new Path2D.Double();
        body.moveTo(23, 62);
        body.lineTo(18, 37);
        body.lineTo(36, 51);
        body.lineTo(50, 28);
        body.lineTo(64, 51);
        body.lineTo(82, 37);
        body.lineTo(77, 62);
        body.closePath();
        final Area all = new Area(body);
        all.add(outline(new Area(body), 5f));                                           // 모서리를 둥글게
        all.add(new Area(new RoundRectangle2D.Double(22, 68, 56, 12, 6, 6)));           // 아랫띠
        for (double[] jewel : new double[][]{{18, 32}, {50, 23}, {82, 32}}) {
            all.add(new Area(new Ellipse2D.Double(jewel[0] - 5.5, jewel[1] - 5.5, 11, 11)));   // 끝의 보석
        }
        return all;
    }

    // ---------------------------------------------------------------- 도형 도우미
    /** shape를 중심(cx, cy)로 옮기고 degrees도 돌린 도형 */
    private static Shape rotated(Shape shape, double cx, double cy, double degrees) {
        final AffineTransform at = AffineTransform.getTranslateInstance(cx, cy);
        at.rotate(Math.toRadians(degrees));
        return at.createTransformedShape(shape);
    }

    private static Shape rotatedEllipse(double cx, double cy, double radius) {
        return new Ellipse2D.Double(cx - radius, cy - radius, radius * 2, radius * 2);
    }

    /** 도형의 테두리를 width 굵기로 둥글게 그린 띠(윤곽선 영역) */
    private static Area outline(Shape shape, float width) {
        return new Area(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(shape));
    }

    private static Area line(double x1, double y1, double x2, double y2, float width) {
        return line(x1, y1, x2, y2, width, BasicStroke.CAP_ROUND);
    }

    private static Area line(double x1, double y1, double x2, double y2, float width, int cap) {
        return new Area(new BasicStroke(width, cap, BasicStroke.JOIN_ROUND).createStrokedShape(new Line2D.Double(x1, y1, x2, y2)));
    }
}
