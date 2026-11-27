package kr.ac.kyonggi.javaquest;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** 지구와 태양에서 이어지는 두 기룡이의 에필로그. */
final class EpilogueAnimation {
    static final double DURATION = 43.0;
    private static final Color MATTE = new Color(0x101722);
    private static final double DISSOLVE = .72;
    private static final double[] STARTS = {0, 4.6, 9.3, 14, 23, 25.5, 30.5, 35.4};
    private static final int FIRST_SOLAR_SHOT = 4;
    private static final String[] SOLAR_LINES = {
        "",
        "기룡이녀석.. 대학교는 잘 다니고 있으려나?",
        "아아~ 나도 다니고 싶었는데...",
        "언젠가 또 만나면 좋겠네"
    };
    private final BufferedImage[] pictures = new BufferedImage[STARTS.length];

    EpilogueAnimation(BufferedImage campusAtlas, BufferedImage solarAtlas) {
        loadShots(campusAtlas, 0);
        loadShots(solarAtlas, FIRST_SOLAR_SHOT);
    }

    private void loadShots(BufferedImage atlas, int firstShot) {
        int width = atlas.getWidth() / 2;
        int height = atlas.getHeight() / 2;
        for (int i = 0; i < 4; i++) {
            pictures[firstShot + i] = atlas.getSubimage(i % 2 * width, i / 2 * height, width, height);
        }
    }
    void paint(Graphics2D graphics, int width, int height, double elapsed) {
        if (width <= 0 || height <= 0) return;
        double time = Math.max(0, Math.min(DURATION, elapsed));
        int current = 0;
        while (current + 1 < STARTS.length && time >= STARTS[current + 1]) current++;
        double local = time - STARTS[current];
        int pictureWidth = Math.min(width, height * 16 / 9);
        int pictureHeight = Math.min(height, width * 9 / 16);

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setColor(MATTE);
            g.fillRect(0, 0, width, height);
            g.translate((width - pictureWidth) / 2, (height - pictureHeight) / 2);
            g.clipRect(0, 0, pictureWidth, pictureHeight);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (current > 0 && local < DISSOLVE) {
                paintShot(g, current - 1, time - STARTS[current - 1], pictureWidth, pictureHeight);
                g.setComposite(AlphaComposite.SrcOver.derive((float) smooth(local / DISSOLVE)));
            }
            paintShot(g, current, local, pictureWidth, pictureHeight);
            g.setComposite(AlphaComposite.SrcOver);
            String line = subtitle(current, local);
            if (!line.isEmpty()) paintSubtitle(g, pictureWidth, pictureHeight, local, line);
            double visible = Math.min(smooth(time / .8), smooth((DURATION - time) / 1.35));
            g.setComposite(AlphaComposite.SrcOver.derive((float) (1 - visible)));
            g.setColor(MATTE);
            g.fillRect(0, 0, pictureWidth, pictureHeight);
        } finally {
            g.dispose();
        }
    }

    private void paintShot(Graphics2D g, int shot, double time, int width, int height) {
        BufferedImage art = pictures[shot];
        double progress = smooth(time / (shot == 3 ? 8 : 5.3));
        double zoom = shot == 3 ? 1.02 + .12 * progress
                : shot >= FIRST_SOLAR_SHOT ? 1.01 + .07 * progress : 1.04 + .085 * progress;
        double scale = Math.max(width / (double) art.getWidth(), height / (double) art.getHeight()) * zoom;
        int drawnWidth = (int) Math.ceil(art.getWidth() * scale);
        int drawnHeight = (int) Math.ceil(art.getHeight() * scale);
        double anchor = switch (shot) {
            case 0 -> .25 + .55 * progress;
            case 1 -> .69 - .39 * progress;
            case 2 -> .4 + .2 * progress;
            default -> .5;
        };
        int x = (int) ((width - drawnWidth) * anchor);
        int y = (int) ((height - drawnHeight) * (shot == 3 ? .22 : .4));
        g.drawImage(art, x, y, drawnWidth, drawnHeight, null);
        if (shot != 1 && shot < FIRST_SOLAR_SHOT) paintGlints(g, time, width, height);
    }

    private static void paintGlints(Graphics2D g, double time, int width, int height) {
        for (int i = 0; i < 9; i++) {
            double drift = (i * .173 + time * (.038 + .005 * (i % 3))) % 1;
            int x = (int) (width * ((i * .213 + drift * .42) % 1));
            int y = (int) (height * (.08 + drift * .68 + Math.sin(i + time) * .022));
            int radius = Math.max(1, width / 460) + (i % 3 == 0 ? 1 : 0);
            int alpha = (int) (95 * Math.sin(drift * Math.PI));
            g.setColor(new Color(255, 234, 185, alpha));
            g.fillOval(x, y, radius * 2 + 1, radius + 1);
        }
    }

    private static String subtitle(int shot, double time) {
        if (time < .9) return "";
        if (shot == STARTS.length - 1 && time < 3.6) return "기룡아, 거기서도 네가 하고 싶은 거 다 해.";
        if (shot >= FIRST_SOLAR_SHOT) return SOLAR_LINES[shot - FIRST_SOLAR_SHOT];
        if (shot != 3) return "";
        return time < 4.0 ? "나, 여기서 매일 웃으면서 잘 지내고 있어." : "날 인간으로 만들어 줘서 고마워!";
    }

    private static void paintSubtitle(Graphics2D g, int width, int height, double time, String line) {
        float opacity = (float) smooth((time - .9) / .5);
        g.setComposite(AlphaComposite.SrcOver.derive(opacity));
        int base = height * 87 / 100;
        g.setPaint(new GradientPaint(0, height * .68f, new Color(16, 23, 34, 0),
                0, height, new Color(16, 23, 34, 230)));
        g.fillRect(0, height * 68 / 100, width, height * 32 / 100 + 1);
        g.setColor(Color.WHITE);
        int fontSize = Math.max(1, width / 38);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        g.drawString(line, (width - g.getFontMetrics().stringWidth(line)) / 2, base);
        g.setComposite(AlphaComposite.SrcOver);
    }

    private static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }
}
