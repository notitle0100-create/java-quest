package kr.ac.kyonggi.javaquest;

import java.awt.*;
import java.awt.geom.*;

/** Game 2 관측 화면 전용 벡터 풍경. 지도나 미션 상태에 의존하지 않는다. */
final class ErrorWorldBackdrop {
    private ErrorWorldBackdrop() {}

    static void paint(Graphics2D g, int world, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(width / 1200.0, height / 650.0);
        switch (world) {
            case 1 -> earth(g);
            case 2 -> moon(g);
            case 3 -> saturn(g);
            case 4 -> sun(g);
            default -> throw new IllegalArgumentException("알 수 없는 월드");
        }
    }

    private static void sky(Graphics2D g, int top, int bottom) {
        g.setPaint(new GradientPaint(0, 0, new Color(top), 0, 650, new Color(bottom)));
        g.fillRect(0, 0, 1200, 650);
    }

    private static void disc(Graphics2D g, int rgb, double x, double y, double w, double h) {
        g.setColor(new Color(rgb));
        g.fill(new Ellipse2D.Double(x, y, w, h));
    }

    private static void stars(Graphics2D g) {
        for (int i = 0; i < 74; i++) {
            int size = i % 11 == 0 ? 3 : 1;
            disc(g, i % 11 == 0 ? 0xF1E8D5 : 0x8897AF, (i * 127 + 19) % 1200,
                    (i * 73 + 23) % 560, size, size);
        }
    }

    private static void earth(Graphics2D g) {
        sky(g, 0x76B8DE, 0xF8E5BF);
        // 낮은 태양과 옅은 구름으로 해가 막 오른 계곡을 표현한다.
        g.setPaint(new RadialGradientPaint(1007, 300, 190,
                new float[]{0f, .55f, 1f},
                new Color[]{new Color(0xFFF0BA), new Color(255, 226, 164, 120),
                        new Color(255, 226, 164, 0)}));
        g.fillOval(817, 110, 380, 380);
        disc(g, 0xFFF3CD, 953, 246, 108, 108);
        disc(g, 0xE3F2F5, 897, 150, 175, 11);
        disc(g, 0xEAF5F5, 1025, 180, 132, 8);
        disc(g, 0xF7F3E8, 865, 222, 112, 7);
        ridge(g, 0x9BBCC2, 372, 70, 0);
        ridge(g, 0x759E9D, 429, 73, 123);
        ridge(g, 0x54886F, 501, 84, 231);
        ridge(g, 0x356C55, 578, 66, 40);

        // 멀리서는 가늘고 가까워질수록 넓어지는 물길을 면으로 그린다.
        Path2D river = new Path2D.Double();
        river.moveTo(1103, 459);
        river.curveTo(1008, 497, 1162, 502, 1084, 551);
        river.curveTo(1032, 586, 943, 600, 930, 650);
        river.lineTo(1053, 650);
        river.curveTo(1016, 615, 1134, 582, 1137, 541);
        river.curveTo(1142, 505, 1038, 494, 1103, 459);
        g.setPaint(new GradientPaint(0, 459, new Color(0xE5E4BC), 0, 650, new Color(0x84C2C3)));
        g.fill(river);
        for (int i = 0; i < 9; i++) {
            int x = 909 + i * 32;
            int y = 544 + (i * 37) % 61;
            if (x > 1050 && x < 1140) continue;
            Path2D tree = new Path2D.Double();
            tree.moveTo(x, y - 29);
            tree.lineTo(x + 9, y);
            tree.lineTo(x + 3, y - 2);
            tree.lineTo(x + 3, y + 6);
            tree.lineTo(x - 3, y + 6);
            tree.lineTo(x - 3, y - 2);
            tree.lineTo(x - 9, y);
            tree.closePath();
            g.setColor(new Color(i % 2 == 0 ? 0x255846 : 0x3A7056));
            g.fill(tree);
        }
    }

    private static void ridge(Graphics2D g, int rgb, int y, int amplitude, int shift) {
        Path2D path = new Path2D.Double();
        path.moveTo(0, y);
        for (int x = 0; x <= 1200; x += 24)
            path.lineTo(x, y - amplitude * (.55 * Math.sin((x + shift) / 133.0)
                    + .24 * Math.sin((x + shift) / 31.0)));
        path.lineTo(1200, 650);
        path.lineTo(0, 650);
        path.closePath();
        g.setColor(new Color(rgb));
        g.fill(path);
    }

    private static void moon(Graphics2D g) {
        sky(g, 0x101B32, 0x435573);
        stars(g);
        disc(g, 0x72AEC4, 990, 166, 81, 81);
        Graphics2D globe = (Graphics2D) g.create();
        try {
            globe.clip(new Ellipse2D.Double(990, 166, 81, 81));
            disc(globe, 0x91C6AA, 993, 176, 39, 17);
            disc(globe, 0xACD1B4, 1022, 194, 26, 37);
        } finally { globe.dispose(); }
        ridge(g, 0x687D98, 447, 104, 67);
        ridge(g, 0xA5B0C2, 502, 67, 197);
        disc(g, 0x74839D, 914, 510, 245, 56);
        disc(g, 0xC2CAD5, 934, 517, 205, 24);
        disc(g, 0x7787A0, 1050, 594, 162, 27);
    }

    private static void saturn(Graphics2D g) {
        sky(g, 0x15152C, 0x3E304F);
        stars(g);
        Graphics2D system = (Graphics2D) g.create();
        try {
            system.rotate(-.31, 980, 350);
            rings(system);
            disc(system, 0xC79672, 876, 246, 208, 208);
            Graphics2D bands = (Graphics2D) system.create();
            try {
                bands.clip(new Ellipse2D.Double(876, 246, 208, 208));
                for (int i = 0; i < 7; i++)
                    disc(bands, i % 2 == 0 ? 0xE7BF8D : 0xAA795F, 863, 250 + i * 28, 233, 29);
                disc(bands, 0xDCAC83, 932, 330, 54, 16);
            } finally { bands.dispose(); }
            system.clip(new Rectangle2D.Double(0, 350, 1300, 320));
            rings(system);
        } finally { system.dispose(); }
    }

    private static void rings(Graphics2D g) {
        g.setColor(new Color(0xAF8D8E));
        g.setStroke(new BasicStroke(17));
        g.draw(new Ellipse2D.Double(780, 304, 400, 92));
        g.setColor(new Color(0xECB984));
        g.setStroke(new BasicStroke(4));
        g.draw(new Ellipse2D.Double(758, 294, 444, 112));
    }

    private static void sun(Graphics2D g) {
        sky(g, 0x221426, 0x622C37);
        stars(g);
        for (int i = 3; i >= 0; i--)
            disc(g, new int[]{0xB95748, 0x8D3C40, 0x74343C, 0x622B37}[i],
                    913 - i * 20, 262 - i * 20, 341 + i * 40, 341 + i * 40);
        disc(g, 0xF39557, 926, 274, 315, 315);
        disc(g, 0xFFD184, 953, 309, 260, 259);
        g.setColor(new Color(0xFFB170));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new CubicCurve2D.Double(978, 311, 937, 152, 1125, 142, 1145, 293));
        g.setColor(new Color(0xAC4944));
        g.setStroke(new BasicStroke(2));
        g.draw(new CubicCurve2D.Double(954, 331, 896, 167, 1112, 102, 1171, 291));
    }
}
