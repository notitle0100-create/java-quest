package kr.ac.kyonggi.javaquest;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import mascotkit.MascotAssets;
import mascotkit.MascotAssets.Expression;
import javax.swing.*;

/** 태양 월드 최종 클리어를 확정한 호출자가 여는 컷씬 재생 화면. */
public final class EndingCutscene extends JPanel {
    private enum Cue { INTRO, CARDS, DEBUG, COLLECT, BOSS, DEPARTURE, GATE, GATE_OPEN, FAREWELL, REACTION, TRANSFORM, REVEAL, RETURN }
    record Scene(int world, int form, String title, String speaker, String dialogue, Cue cue) {}
    private final List<Scene> scenes;
    private final String finishLabel;
    private int index;
    private final BufferedImage[][] rivals = loadRivals();
    private final MascotAssets giryong = loadGiryongExpressions();
    private final BufferedImage human = loadImage("/ending/giryong-human.png");
    private final BufferedImage pearl = loadPearl();
    private final BufferedImage locations = loadImage("/ending/locations-atlas.png");
    private final BufferedImage journeyLocations = loadImage("/ending/journey-atlas.png");
    private long started;
    private BufferedImage outgoing;
    private long transitionStarted;
    private int direction;
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JButton next = new JButton("→ 다음 컷");
    private final JButton previous = new JButton("← 이전 컷");
    private final JButton skip = new JButton("건너뛰기");
    private final JToggleButton autoplay = new JToggleButton("자동 OFF");
    private final Timer timer = new Timer(16, event -> tick((Timer) event.getSource()));

    private void tick(Timer clock) {
        if (outgoing != null && transitionProgress() >= 1) outgoing = null;
        if (autoplay.isSelected() && index + 1 < scenes.size() && elapsed() >= readingTime())
            showScene(index + 1);
        repaint();
        if (outgoing == null && elapsed() >= duration()
                && (!autoplay.isSelected() || index + 1 == scenes.size()))
            clock.stop();
    }

    private EndingCutscene(List<Scene> scenes, String finishLabel, Runnable close) {
        this.scenes = List.copyOf(scenes);
        this.finishLabel = finishLabel;
        setPreferredSize(new Dimension(1200, 680));
        setLayout(null);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(new Color(0xD4D8DF));
        for (AbstractButton control : new AbstractButton[]{previous, next, autoplay, skip}) {
            control.setUI(new javax.swing.plaf.basic.BasicButtonUI());
            control.setBackground(new Color(0x111319));
            control.setForeground(Color.WHITE);
            control.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            control.setFocusPainted(true);
            control.setMargin(new Insets(3, 5, 3, 5));
            control.setBorder(BorderFactory.createLineBorder(new Color(0x666B74)));
        }
        add(title);
        add(previous);
        add(next);
        add(autoplay);
        add(skip);
        autoplay.addActionListener(event -> {
            autoplay.setText(autoplay.isSelected() ? "자동 ON" : "자동 OFF");
            if (autoplay.isSelected()) timer.start();
        });
        skip.addActionListener(event -> close.run());
        previous.addActionListener(event -> { if (index > 0) showScene(index - 1); });
        next.addActionListener(event -> {
            if (outgoing != null) return;
            if (index + 1 == scenes.size()) close.run();
            else showScene(index + 1);
        });
        bindKey(this, "ESCAPE", close);
        bindKey(this, "LEFT", () -> previous.doClick(0));
        bindKey(this, "RIGHT", () -> next.doClick(0));
        bindKey(this, "ENTER", () -> next.doClick(0));
        showScene(0);
    }

    private void showScene(int page) {
        if (page != index && outgoing == null && getWidth() > 160 && getHeight() > 160) {
            Rectangle area = filmArea();
            outgoing = new BufferedImage(area.width, area.height, BufferedImage.TYPE_INT_RGB);
            Graphics2D snapshot = outgoing.createGraphics();
            try { paintScene(snapshot, area.width, area.height); } finally { snapshot.dispose(); }
            direction = page > index ? 1 : -1;
            transitionStarted = System.nanoTime();
        } else if (outgoing != null) {
            return;
        }
        index = page;
        Scene scene = scenes.get(index);
        title.setText("%02d / %02d    %s".formatted(index + 1, scenes.size(), scene.title()));
        previous.setEnabled(index > 0);
        next.setText(index + 1 == scenes.size() ? finishLabel : "→ 다음 컷");
        started = System.nanoTime();
        if (isShowing()) timer.restart();
        repaint();
    }

    private Rectangle filmArea() {
        int rail = Math.max(100, getWidth() / 10);
        return new Rectangle(rail, 62, Math.max(1, getWidth() - 2 * rail), Math.max(1, getHeight() - 116));
    }

    @Override public void doLayout() {
        Rectangle scene = filmArea();
        int rail = scene.x;
        previous.setBounds(10, getHeight() / 2 - 20, rail - 20, 40);
        next.setBounds(getWidth() - rail + 10, getHeight() / 2 - 20, rail - 20, 40);
        autoplay.setBounds(getWidth() - 204, 12, 92, 34);
        skip.setBounds(getWidth() - 104, 12, 92, 34);
        title.setBounds(12, getHeight() - 33, Math.max(1, getWidth() - 24), 24);
    }

    private double transitionProgress() {
        return (System.nanoTime() - transitionStarted) / 520_000_000.0;
    }

    private double readingTime() {
        return Math.max(duration() + .6, 2.8 + scenes.get(index).dialogue().length() * .075);
    }

    private static BufferedImage loadImage(String resource) {
        try (var stream = EndingCutscene.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException failure) {
            return null;
        }
    }

    private static MascotAssets loadGiryongExpressions() {
        try {
            return new MascotAssets();
        } catch (IOException failure) {
            return null;
        }
    }

    private static BufferedImage[][] loadRivals() {
        BufferedImage[][] sprites = new BufferedImage[4][Expression.values().length];
        java.util.Arrays.fill(sprites[0], loadImage("/ending/tanning-stage1.png"));
        for (int stage = 1; stage < sprites.length; stage++) {
            BufferedImage sheet = loadImage("/ending/tanning-stage" + (stage + 1) + "-expressions.png");
            if (sheet == null || sheet.getWidth() != 1774 || sheet.getHeight() != 887) continue;
            for (Expression expression : Expression.values()) {
                int offset = switch (expression) {
                    case NEUTRAL -> 0;
                    case HAPPY -> 1;
                    case CRY -> 2;
                    case HINT -> 3;
                };
                sprites[stage][expression.ordinal()] = sheet.getSubimage(offset * 443, 0, 443, 887);
            }
        }
        return sprites;
    }

    private static Expression giryongExpression(Scene scene, double time) {
        return switch (scene.cue()) {
            case INTRO -> time < .38 ? Expression.NEUTRAL : Expression.HAPPY;
            case CARDS, DEBUG -> Expression.HINT;
            case COLLECT -> time < .65 ? Expression.HINT : Expression.HAPPY;
            case BOSS -> scene.speaker().equals("기룡이") && scene.world() < 4
                    ? Expression.HAPPY : Expression.NEUTRAL;
            case DEPARTURE -> Expression.HAPPY;
            case GATE -> Expression.HINT;
            case FAREWELL -> time < .9 ? Expression.HINT : Expression.CRY;
            case REACTION -> Expression.CRY;
            case TRANSFORM -> Expression.HINT;
            default -> Expression.NEUTRAL;
        };
    }

    private static Expression rivalExpression(Scene scene, double time) {
        return switch (scene.cue()) {
            case BOSS -> scene.world() == 4 ? Expression.NEUTRAL : Expression.HAPPY;
            case DEPARTURE -> scene.world() == 2 ? Expression.HINT : Expression.NEUTRAL;
            case GATE -> Expression.HINT;
            case GATE_OPEN -> Expression.CRY;
            case FAREWELL -> time < 1.9 ? Expression.CRY : Expression.NEUTRAL;
            default -> Expression.NEUTRAL;
        };
    }

    private void drawGiryong(Graphics2D g, int form, Expression expression, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        if (giryong == null) {
            Theme.drawCharacter(g, form, x, y, width, height);
            return;
        }
        var neutral = giryong.frame(MascotAssets.CharacterId.GIRYONG, form, Expression.NEUTRAL);
        var frame = giryong.frame(MascotAssets.CharacterId.GIRYONG, form, expression);
        double scale = Math.min(width / (double) neutral.width(), height / (double) neutral.visibleHeight());
        double baseline = y + (height + neutral.visibleHeight() * scale) / 2;
        frame.draw(g, x + width / 2.0, baseline, scale);
    }
    private static BufferedImage loadPearl() {
        BufferedImage image = loadImage("/ending/pearl-k.png");
        // 장면 속 K의 크기를 맞추기 위해 투명 바깥 여백만 표시에서 제외한다.
        return image != null && image.getWidth() == 1536 && image.getHeight() == 1024
                ? image.getSubimage(378, 156, 780, 720) : image;
    }

    private double elapsed() {
        return (System.nanoTime() - started) / 1_000_000_000.0;
    }

    private double duration() {
        return switch (scenes.get(index).cue()) {
            case INTRO, GATE_OPEN -> .65;
            case GATE, RETURN -> 1.6;
            case CARDS, DEBUG, COLLECT, BOSS -> 1.3;
            case DEPARTURE -> .52;
            case FAREWELL -> 2.8;
            case REACTION -> 1.8;
            case TRANSFORM -> 2.4;
            case REVEAL -> 1.2;
        };
    }

    private static double ease(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    private static void drawSprite(Graphics2D g, BufferedImage sprite, int center, int top, int height) {
        if (sprite == null || height <= 0) return;
        int width = Math.max(1, sprite.getWidth() * height / sprite.getHeight());
        g.drawImage(sprite, center - width / 2, top, width, height, null);
    }

    private static boolean isJourney(Cue cue) {
        return switch (cue) {
            case INTRO, CARDS, DEBUG, COLLECT, BOSS, DEPARTURE -> true;
            default -> false;
        };
    }

    private static boolean hasRival(Cue cue) {
        return cue == Cue.BOSS || cue == Cue.DEPARTURE || cue == Cue.GATE
                || cue == Cue.GATE_OPEN || cue == Cue.FAREWELL;
    }

    private void paintReaction(Graphics2D g, int form, Expression expression, int w, int h, double progress, boolean silent) {
        int center = w * 3 / 5;
        g.setPaint(new GradientPaint(0, 0, new Color(9, 15, 33, 218),
                w, 0, new Color(9, 15, 33, 25)));
        g.fillRect(0, 0, w, h);
        int height = (int) (h * ((form == 1 ? 1.35 : 1.9) + .1 * progress));
        int top = (int) (h * (form < 3 ? -.10 : -.02));
        drawGiryong(g, form, expression, center - w / 2, top, w, height);
        if (silent) {
            g.setPaint(new GradientPaint(0, h * .68f, new Color(10, 14, 31, 0),
                    0, h, new Color(10, 14, 31, 200)));
            g.fillRect(0, h * 2 / 3, w, h / 3 + 1);
        }
    }
    private static final String[][] MISSION_CODES = {
        {"값 선언", "발사 허가", "점검 완료", "int altitude = 0;", "boolean ready = true;"},
        {"배열", "반복", "응답 수신", "int[] signals = receiver.read();", "for (int i = 0; i < signals.length; i++)"},
        {"설계도", "센서 객체", "통로 열림", "Sensor backup = new Sensor();", "Signal path = backup.read();"},
        {"공통 동작", "재정의", "관문 응답", "class SunGate extends Gate {", "    @Override void open() { … }"}
    };

    private static void paintMission(Graphics2D g, Scene scene, int w, int h, double progress) {
        Cue cue = scene.cue();
        String[] terms = MISSION_CODES[scene.world() - 1];
        int center = w * 68 / 100, y = h * 38 / 100;
        if (cue == Cue.CARDS || cue == Cue.COLLECT) {
            int cardWidth = Math.min(112, w / 7);
            for (int i = 0; i < 2; i++) {
                int side = i * 2 - 1;
                int x = center + side * (cardWidth / 2 + 12);
                if (cue == Cue.CARDS) x += (int) (side * 50 * (1 - progress));
                int top = cue == Cue.CARDS ? y + side * (int) ((1 - progress) * 28)
                        : (int) (y - 80 + 155 * ease(progress - i * .15) + i * 38);
                String label = cue == Cue.CARDS ? terms[i] : i == 0 ? terms[2] : "잡음";
                Color accent = cue == Cue.COLLECT && i == 1 ? new Color(0xF6B181) : new Color(0xA5E5EB);
                g.setColor(new Color(14, 25, 42, 234));
                g.fillRoundRect(x - cardWidth / 2, top, cardWidth, 46, 12, 12);
                g.setColor(accent);
                g.drawRoundRect(x - cardWidth / 2, top, cardWidth, 46, 12, 12);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.min(16, cardWidth / 4)));
                g.drawString(label, x - g.getFontMetrics().stringWidth(label) / 2, top + 29);
            }
        } else if (cue == Cue.DEBUG) {
            int width = w * 46 / 100, x = center - width / 2;
            g.setColor(new Color(12, 20, 36, 236));
            g.fillRoundRect(x, y, width, 92, 14, 14);
            g.setColor(new Color(0xA7DFE7));
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, Math.min(15, width / 25)));
            Graphics2D code = (Graphics2D) g.create(x + 12, y + 7, width - 24, 79);
            try {
                code.drawString(terms[3], 1, 29);
                code.drawString(terms[4], 1, 57);
                code.setColor(new Color(250, 157, 106));
                code.fillRect(0, 37 + (int) (28 * progress), width - 24, 2);
            } finally {
                code.dispose();
            }
        }
    }
    private static void drawGate(Graphics2D g, int w, int h, double open) {
        int center = w / 2, top = 69, floor = h - 153;
        int gap = (int) Math.round(open * w * .14);
        g.setPaint(new GradientPaint(center - Math.max(gap, 1), top, new Color(255, 194, 102, 0),
                center, top, new Color(255, 233, 177, 190), true));
        g.fillRect(center - gap, top, gap * 2, floor - top);
        g.setColor(new Color(40, 28, 58, 220));
        g.fillRoundRect(center - gap - 114, top, 112, floor - top, 24, 24);
        g.fillRoundRect(center + gap + 2, top, 112, floor - top, 24, 24);
        g.setColor(new Color(253, 173, 102));
        g.setStroke(new BasicStroke(3));
        g.drawLine(center - gap - 4, top + 12, center - gap - 4, floor - 12);
        g.drawLine(center + gap + 4, top + 12, center + gap + 4, floor - 12);
    }

    @Override public void addNotify() {
        super.addNotify();
        started = System.nanoTime();
        timer.restart();
    }

    @Override public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Rectangle area = filmArea();
        Graphics2D frame = (Graphics2D) graphics.create();
        try {
            frame.setColor(new Color(0x0D1016));
            frame.fillRect(0, 0, getWidth(), getHeight());
            frame.setColor(new Color(0x242832));
            for (int y = area.y + 3; y < area.y + area.height; y += 7)
                for (int x = 3; x < getWidth(); x += 7) {
                    if (x < area.x - 3 || x > area.x + area.width + 3)
                        frame.fillOval(x, y, 3, 3);
                }
            frame.setColor(new Color(0x07080C));
            for (int x = 12; x < getWidth(); x += 110) {
                frame.fillRoundRect(x, 3, 102, 42, 12, 12);
                frame.fillRoundRect(x, getHeight() - 38, 102, 35, 10, 10);
            }
            frame.setColor(new Color(0x353C48));
            for (int x = 12; x < getWidth() - 10; x += 22) {
                frame.fillRoundRect(x, area.y - 13, 13, 6, 3, 3);
                frame.fillRoundRect(x, area.y + area.height + 6, 13, 6, 3, 3);
            }
            frame.setColor(new Color(0x687488));
            frame.drawRect(area.x - 1, area.y - 1, area.width + 1, area.height + 1);
            frame.translate(area.x, area.y);
            frame.clipRect(0, 0, area.width, area.height);
            if (outgoing == null) {
                paintScene(frame, area.width, area.height);
            } else {
                double progress = ease(transitionProgress());
                int w = area.width, h = area.height;
                int step = w + 12;
                int shift = (int) Math.round(direction * step * progress);
                int arriving = direction * step - shift;
                frame.setColor(new Color(0x090A10));
                frame.fillRect(0, 0, w, h);
                frame.drawImage(outgoing, -shift, 0, w, h, null);
                frame.setColor(new Color(5, 7, 14, (int) (105 * progress)));
                frame.fillRect(-shift, 0, w, h);
                Graphics2D incoming = (Graphics2D) frame.create();
                try {
                    incoming.translate(arriving, 0);
                    incoming.clipRect(0, 0, w, h);
                    paintScene(incoming, w, h);
                } finally { incoming.dispose(); }
            }
        } finally { frame.dispose(); }
    }

    private void paintScene(Graphics2D graphics, int w, int h) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Scene scene = scenes.get(index);
            Cue cue = scene.cue();
            double time = elapsed();
            double progress = ease(time / duration());
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            boolean departure = cue == Cue.DEPARTURE;
            boolean rivalSpeaking = scene.speaker().startsWith("태닝");
            boolean duelCloseup = cue == Cue.BOSS && !rivalSpeaking;
            paintLocation(g, scene, w, h, departure ? 0 : progress);
            g.setColor(new Color(13, 17, 30, isJourney(cue) ? 65 : 40));
            g.fillRect(0, 0, w, h);
            if (locations == null && (cue == Cue.GATE || cue == Cue.GATE_OPEN || cue == Cue.FAREWELL
                    || cue == Cue.TRANSFORM || cue == Cue.REVEAL))
                drawGate(g, w, h, cue == Cue.GATE ? progress : 1);
            if (cue == Cue.FAREWELL || (cue == Cue.BOSS && !duelCloseup)) {
                int seam = w / 2;
                g.setColor(new Color(119, 62, 72, 110));
                g.fillPolygon(new int[]{seam + 62, w, w, seam - 70}, new int[]{0, 0, h, h}, 4);
                g.setColor(new Color(0x10121B));
                g.setStroke(new BasicStroke(6));
                g.drawLine(seam + 62, 0, seam - 70, h);
            }
            paintMission(g, scene, w, h, progress);
            Expression originalExpression = giryongExpression(scene, time);
            BufferedImage rival = rivals[scene.form() - 1][rivalExpression(scene, time).ordinal()];
            int lift = departure ? 0 : (int) Math.round(18 * (1 - progress));
            int figureHeight = h - 126;
            if (cue == Cue.TRANSFORM || cue == Cue.REVEAL || cue == Cue.RETURN) {
                boolean transformed = cue != Cue.TRANSFORM || time >= 1.15;
                if (transformed && human != null) {
                    int center = cue == Cue.RETURN ? (int) (w * (.65 - .15 * progress)) : w / 2;
                    drawSprite(g, human, center, 35 + lift, figureHeight);
                } else {
                    drawGiryong(g, 4, originalExpression, w / 4, 35 + lift, w / 2, figureHeight);
                }
                if (cue == Cue.TRANSFORM) {
                    double glow = Math.max(0, 1 - Math.abs(time - 1.15) / .9);
                    int radius = Math.max(1, (int) (90 + glow * 230));
                    g.setPaint(new RadialGradientPaint(w / 2f, h * .43f, radius,
                            new float[]{0, .48f, 1}, new Color[]{
                                new Color(255, 249, 223, (int) (245 * glow)),
                                new Color(255, 206, 132, (int) (210 * glow)), new Color(255, 196, 136, 0)
                            }));
                    g.fillRect(0, 0, w, h);
                }
                if (cue == Cue.RETURN) {
                    g.setColor(new Color(12, 20, 37, (int) (220 * (1 - progress))));
                    g.fillRect(0, 0, w, h);
                }
            } else if (cue == Cue.REACTION || duelCloseup) {
                paintReaction(g, scene.form(), originalExpression, w, h, progress, cue == Cue.REACTION);
            } else if (hasRival(cue)) {
                if (cue == Cue.FAREWELL)
                    drawGiryong(g, 4, originalExpression, -w / 12, h / 5, w * 2 / 3, (int) (h * 1.34));
                else
                    drawGiryong(g, scene.form(), originalExpression, w / 8, 35 + lift + figureHeight / 7, w / 3, figureHeight - figureHeight / 7);
                drawSprite(g, rival, (int) (w * (.67 + (cue == Cue.BOSS ? .23 * (1 - progress) : 0))), 35 + lift,
                        cue == Cue.FAREWELL ? (int) (h * 1.20) : figureHeight);
            } else {
                drawGiryong(g, scene.form(), originalExpression, w / 12, 35 + lift, w / 2, figureHeight);
            }
            g.setComposite(AlphaComposite.SrcOver);
            if (h > 150 && w > 170) {
                boolean kSpeaking = scene.speaker().equals("진주조개 K");
                if (pearl != null && (kSpeaking || cue == Cue.INTRO || cue == Cue.RETURN)) {
                    int pearlSize = Math.min(128, h / 3);
                    int pearlTop = h - pearlSize - 34 - (int) (5 * Math.sin(Math.min(time, duration()) * 5));
                    drawSprite(g, pearl, w - 110, pearlTop, pearlSize);
                }
                if (!scene.dialogue().isBlank()) paintDialogue(g, scene, w, h, progress);
            }
        } finally {
            g.dispose();
        }
    }

    /** 원화를 중앙 기준으로 채우고 장면의 카메라를 조금 이동시킨다. */
    private void paintLocation(Graphics2D g, Scene scene, int w, int h, double progress) {
        if (isJourney(scene.cue()) && journeyLocations != null) {
            drawLocationTile(g, journeyLocations, scene.world() - 1, w, h, progress);
            return;
        }
        if (locations == null || isJourney(scene.cue())) {
            Graphics2D scenery = (Graphics2D) g.create();
            try { ErrorWorldBackdrop.paint(scenery, scene.world(), w, h); }
            finally { scenery.dispose(); }
            return;
        }
        int tile = switch (scene.cue()) {
            case GATE, GATE_OPEN -> 0;
            case FAREWELL, REACTION -> 1;
            case TRANSFORM, REVEAL -> 2;
            case RETURN -> 3;
            default -> throw new IllegalStateException();
        };
        if (cueIsOpening(scene)) {
            drawLocationTile(g, locations, 2, w, h, progress);
            int gap = (int) (w * .5 * (scene.cue() == Cue.GATE_OPEN ? 1 : progress));
            for (int side : new int[]{-1, 1}) {
                Graphics2D door = (Graphics2D) g.create();
                try {
                    door.translate(side * gap, 0);
                    door.clipRect(side < 0 ? 0 : w / 2, 0, side < 0 ? w / 2 : w - w / 2, h);
                    drawLocationTile(door, locations, tile, w, h, 0);
                } finally { door.dispose(); }
            }
        } else {
            drawLocationTile(g, locations, tile, w, h, progress);
        }
    }

    private static boolean cueIsOpening(Scene scene) {
        return scene.cue() == Cue.GATE || scene.cue() == Cue.GATE_OPEN;
    }

    private static void drawLocationTile(Graphics2D g, BufferedImage locations, int tile, int w, int h, double progress) {
        int tw = locations.getWidth() / 2, th = locations.getHeight() / 2;
        int sx = tile % 2 * tw, sy = tile / 2 * th;
        double scale = Math.max(w / (double) tw, h / (double) th) * (1 + .05 * progress);
        int dw = (int) Math.ceil(tw * scale), dh = (int) Math.ceil(th * scale);
        int x = (w - dw) / 2, y = (h - dh) / 2;
        g.drawImage(locations, x, y, x + dw, y + dh, sx, sy, sx + tw, sy + th, null);
    }

    /** 말풍선은 장면과 함께 움직이고 한국어 대사를 폭에 맞춰 줄바꿈한다. */
    private static void paintDialogue(Graphics2D g, Scene scene, int w, int h, double progress) {
        boolean pearlSpeaking = scene.speaker().equals("진주조개 K");
        boolean rivalSpeaking = scene.speaker().startsWith("태닝");
        boolean radio = scene.speaker().contains("(무전)");
        boolean onRight = rivalSpeaking || pearlSpeaking;
        boolean duelCloseup = scene.cue() == Cue.BOSS && !rivalSpeaking;
        boolean pair = hasRival(scene.cue()) && !duelCloseup;
        int width = Math.min(420, Math.max(128, w * 43 / 100));
        int x = onRight ? w - width - 23 : 23;
        String display = scene.dialogue().replace("나 대신", "나\u00A0대신");
        var text = new AttributedString(display);
        text.addAttribute(TextAttribute.FONT, new Font(Font.SANS_SERIF, Font.BOLD, w < 650 ? 17 : 20));
        var measurer = new LineBreakMeasurer(text.getIterator(), g.getFontRenderContext());
        var lines = new ArrayList<java.awt.font.TextLayout>();
        while (measurer.getPosition() < display.length()) lines.add(measurer.nextLayout(width - 30));
        int height = 42 + lines.size() * 25;
        int y = pearlSpeaking || radio ? 21 : h - height - 24;
        y = Math.max(20, y);
        g.setColor(new Color(9, 12, 19, 245));
        g.fillRoundRect(x, y, width, height, 20, 20);
        if (!radio) {
            int sourceX = pearlSpeaking ? w - 110 : rivalSpeaking ? (int) (w * .67)
                    : scene.cue() == Cue.RETURN ? (int) (w * (.65 - .15 * progress))
                    : duelCloseup ? w * 3 / 5
                    : pair ? w * 7 / 24
                    : isJourney(scene.cue()) ? w / 3 : w / 2;
            int tail = Math.max(x + 23, Math.min(x + width - 23, sourceX));
            int edge = pearlSpeaking ? y + height - 1 : y + 1;
            int tipX = tail + Integer.signum(sourceX - tail) * 15;
            g.fillPolygon(new int[]{tail - 10, tail + 10, tipX},
                    new int[]{edge, edge, edge + (pearlSpeaking ? 15 : -15)}, 3);
        }
        g.setColor(new Color(pearlSpeaking ? 0xFFD39B : rivalSpeaking ? 0xFFB8CA : 0xA9D9FF));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        g.drawString(scene.speaker(), x + 15, y + 22);
        g.setColor(Color.WHITE);
        for (int i = 0; i < lines.size(); i++)
            lines.get(i).draw(g, x + 15, y + 45 + i * 25);
    }

    /** Swing EDT에서 호출한다. 저장이나 클리어 판정은 수행하지 않는다. */
    static List<Scene> readScript(boolean journey) throws IOException {
        String name = journey ? "/ending/journey.txt" : "/ending/ending.txt";
        try (var stream = EndingCutscene.class.getResourceAsStream(name)) {
            if (stream == null) throw new IOException("대사 파일 누락: " + name);
            var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            List<Scene> pages = new ArrayList<>();
            int row = 0;
            for (String line; (line = reader.readLine()) != null;) {
                row++;
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] columns = line.split("\\t", -1);
                if (columns.length != 5 || !columns[0].matches("[1-4]")
                        || columns[1].isBlank())
                    throw new IOException(name + ": " + row + "행 형식 오류");
                int world = Integer.parseInt(columns[0]);
                // 귀환 장소와 성장 단계는 별개다. 엔딩에서 지구로 돌아와도 4단계 모습이다.
                Cue cue;
                try {
                    cue = Cue.valueOf(columns[4]);
                    if (journey != isJourney(cue)
                            || (cue != Cue.REACTION && (columns[2].isBlank() || columns[3].isBlank())))
                        throw new IllegalArgumentException();
                } catch (IllegalArgumentException failure) {
                    throw new IOException(name + ": " + row + "행의 연출을 확인하세요.", failure);
                }
                pages.add(new Scene(world, journey ? world : 4, columns[1], columns[2], columns[3], cue));
            }
            if (pages.isEmpty()) throw new IOException("빈 대사 파일: " + name);
            return List.copyOf(pages);
        }
    }

    private static void show(Window owner, boolean journey) {
        List<Scene> pages;
        try {
            pages = new ArrayList<>();
            if (journey) pages.addAll(readScript(true));
            pages.addAll(readScript(false));
        } catch (IOException failure) {
            JOptionPane.showMessageDialog(owner, failure.getMessage(), "컷씬 오류", JOptionPane.ERROR_MESSAGE);
            return;
        }
        showPages(owner, journey ? "JAVA QUEST · 전체 이야기 시연" : "JAVA QUEST · 엔딩", pages);
    }

    /** 1~4는 게임 진입, 5는 지구·달·토성의 보스전 클리어 뒤 출발 장면이다. */
    static JPanel missionPage(int world, int stage, boolean includeArrival, Runnable done) throws IOException {
        if (world < 1 || world > 4 || stage < 1 || stage > 5)
            throw new IllegalArgumentException("월드 또는 스테이지 번호 범위 오류");
        Cue cue = switch (stage) {
            case 1 -> Cue.CARDS;
            case 2 -> Cue.DEBUG;
            case 3 -> Cue.COLLECT;
            case 4 -> Cue.BOSS;
            default -> Cue.DEPARTURE;
        };
        List<Scene> pages = readScript(true).stream()
                .filter(page -> page.world() == world
                        && (page.cue() == cue || (includeArrival && page.cue() == Cue.INTRO)))
                .toList();
        if (pages.isEmpty()) throw new IOException("재생할 컷씬이 없습니다.");
        return new EndingCutscene(pages, "계속", done);
    }

    static JPanel endingPage(Runnable done) throws IOException {
        return new EndingCutscene(readScript(false), "계속", done);
    }

    private static void bindKey(JComponent panel, String key, Runnable action) {
        panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        panel.getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                action.run();
            }
        });
    }

    private static void showPages(Window owner, String windowTitle, List<Scene> pages) {
        JDialog dialog = new JDialog(owner, windowTitle, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(new EndingCutscene(pages, "닫기", dialog::dispose));
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(880, 560));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    static JPanel epiloguePage(Runnable done) throws IOException {
        BufferedImage artwork = loadImage("/ending/epilogue-campus.png");
        BufferedImage solarArtwork = loadImage("/ending/epilogue-solar.png");
        if (artwork == null || solarArtwork == null) throw new IOException("에필로그 원화를 읽을 수 없습니다.");
        JPanel screen = new EpiloguePanel(new EpilogueAnimation(artwork, solarArtwork), done);
        screen.setPreferredSize(new Dimension(1200, 680));
        bindKey(screen, "ESCAPE", done);
        return screen;
    }

    private static final class EpiloguePanel extends JPanel {
        private final EpilogueAnimation renderer;
        private final Timer frames;
        private long opened;

        EpiloguePanel(EpilogueAnimation renderer, Runnable done) {
            this.renderer = renderer;
            frames = new Timer(1000 / 30, event -> {
                if (seconds() >= EpilogueAnimation.DURATION) {
                    ((Timer) event.getSource()).stop();
                    done.run();
                } else {
                    repaint();
                }
            });
        }

        @Override public void addNotify() {
            super.addNotify();
            opened = System.nanoTime();
            frames.start();
        }

        @Override public void removeNotify() {
            frames.stop();
            super.removeNotify();
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            renderer.paint((Graphics2D) graphics, getWidth(), getHeight(), seconds());
        }

        private double seconds() {
            return (System.nanoTime() - opened) / 1_000_000_000.0;
        }
    }

    private static void playEndingAnimation(Window owner) {
        JDialog dialog = new JDialog(owner, "JAVA QUEST · 에필로그", Dialog.ModalityType.APPLICATION_MODAL);
        try {
            dialog.setContentPane(epiloguePage(dialog::dispose));
        } catch (IOException failure) {
            dialog.dispose();
            JOptionPane.showMessageDialog(owner, failure.getMessage(), "엔딩 오류", JOptionPane.ERROR_MESSAGE);
            return;
        }
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
    /** 저장 데이터를 건드리지 않고 엔딩만 확인한다. */
    public static void main(String[] args) {
        if (args.length == 1 && "--ending-animation".equals(args[0])) {
            SwingUtilities.invokeLater(() -> playEndingAnimation(null));
            return;
        }
        boolean journey = args.length == 1 && "--journey".equals(args[0]);
        SwingUtilities.invokeLater(() -> show(null, journey));
    }
}
