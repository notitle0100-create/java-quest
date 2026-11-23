package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicButtonUI;

/** Shared visual language for the Swing screens. */
public final class Theme {
    public static final Color INK = new Color(29, 38, 53);
    public static final Color MUTED = new Color(104, 117, 135);
    public static final Color BACKGROUND = new Color(247, 249, 252);
    public static final Color SURFACE = Color.WHITE;
    public static final Color LINE = new Color(224, 230, 238);
    public static final Color PURPLE = new Color(101, 81, 216);
    public static final Color PURPLE_DARK = new Color(75, 58, 170);
    public static final Color GREEN = new Color(39, 170, 105);
    public static final Color YELLOW = new Color(255, 186, 45);
    public static final Color RED = new Color(226, 83, 83);
    private static final BufferedImage GIRYONG = loadGiryong();

    private Theme() {
    }

    /** Malgun Gothic에 없는 글리프(이모지, ⌂ 등)가 있으면 모두 그릴 수 있는 Dialog 글꼴로 대체한다. */
    public static Font font(String text, int style, int size) {
        Font font = new Font("Malgun Gothic", style, size);
        return text == null || font.canDisplayUpTo(text) < 0 ? font : new Font("Dialog", style, size);
    }

    public static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(font(text, Font.PLAIN, size));
        return label;
    }

    public static JLabel title(String text) {
        JLabel label = label(text, 28, INK);
        label.setFont(font(text, Font.BOLD, 28));
        return label;
    }

    public static JLabel heading(String text) {
        JLabel label = label(text, 18, INK);
        label.setFont(font(text, Font.BOLD, 18));
        return label;
    }

    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        return panel;
    }

    public static JButton button(String text) {
        JButton button = new JButton(text);
        // Keep the custom project colors consistent across Windows look-and-feels.
        button.setUI(new BasicButtonUI());
        button.setFont(font(text, Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(PURPLE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton ghostButton(String text) {
        JButton button = button(text);
        button.setForeground(INK);
        button.setBackground(SURFACE);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(9, 15, 9, 15)));
        return button;
    }

    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static void drawGiryong(Graphics2D graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        if (GIRYONG != null) {
            double scale = Math.min(width / (double) GIRYONG.getWidth(), height / (double) GIRYONG.getHeight());
            int drawWidth = Math.max(1, (int) Math.round(GIRYONG.getWidth() * scale));
            int drawHeight = Math.max(1, (int) Math.round(GIRYONG.getHeight() * scale));
            int drawX = x + (width - drawWidth) / 2;
            int drawY = y + (height - drawHeight) / 2;
            Graphics2D mascotGraphics = (Graphics2D) graphics.create();
            mascotGraphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            mascotGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            mascotGraphics.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
            mascotGraphics.drawImage(GIRYONG, drawX, drawY, drawWidth, drawHeight, null);
            mascotGraphics.dispose();
            return;
        }
        graphics.setColor(new Color(91, 193, 126));
        graphics.fillOval(x + width / 8, y + height / 4, width * 3 / 4, height * 2 / 3);
        graphics.setColor(new Color(81, 111, 205));
        graphics.fillOval(x + width / 4, y + height / 10, width / 6, height / 4);
        graphics.fillOval(x + width * 3 / 5, y + height / 10, width / 6, height / 4);
        graphics.setColor(Color.WHITE);
        graphics.fillOval(x + width / 3, y + height / 2, width / 7, height / 6);
        graphics.fillOval(x + width / 2, y + height / 2, width / 7, height / 6);
    }

    private static BufferedImage loadGiryong() {
        return loadMascot("giryong.png");
    }

    private static BufferedImage loadMascot(String name) {
        try (InputStream resource = Theme.class.getResourceAsStream("/kr/ac/kyonggi/javaquest/" + name)) {
            if (resource != null) {
                return ImageIO.read(resource);
            }
            Path sourceFile = Path.of("src", "main", "resources", "kr", "ac", "kyonggi", "javaquest", name);
            return Files.isRegularFile(sourceFile) ? ImageIO.read(sourceFile.toFile()) : null;
        } catch (IOException exception) {
            return null;
        }
    }

    private static final java.util.Map<Integer, BufferedImage> CHARACTERS = new java.util.HashMap<>();

    /** 챕터(행성)별 마스코트 이미지. 전용 이미지가 없으면 기본 기룡이를 쓴다. */
    private static BufferedImage characterFor(int chapter) {
        return CHARACTERS.computeIfAbsent(chapter, Theme::loadCharacter);
    }

    private static BufferedImage loadCharacter(int chapter) {
        String name = switch (chapter) {
            case 2 -> "giryong-ch2.png";
            case 3 -> "giryong-ch3.png";
            case 4 -> "giryong-ch4.png";
            default -> null;
        };
        BufferedImage image = name == null ? null : loadMascot(name);
        return image != null ? image : GIRYONG;
    }

    /** 챕터 마스코트 원본 이미지(없으면 기본 기룡이, 그것도 없으면 null). 작게 줄여 그릴 때 직접 부드럽게 축소하려고 연다. */
    static BufferedImage characterImage(int chapter) {
        return characterFor(chapter);
    }

    /** 챕터에 맞는 마스코트를 그린다. 전용 이미지가 없으면 기룡이를 그린다. */
    public static void drawCharacter(Graphics2D graphics, int chapter, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        BufferedImage image = characterFor(chapter);
        if (image == null) {
            drawGiryong(graphics, x, y, width, height);
            return;
        }
        double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
        int drawWidth = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int drawHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
        int drawX = x + (width - drawWidth) / 2;
        int drawY = y + (height - drawHeight) / 2;
        Graphics2D mascotGraphics = (Graphics2D) graphics.create();
        mascotGraphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        mascotGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        mascotGraphics.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        mascotGraphics.drawImage(image, drawX, drawY, drawWidth, drawHeight, null);
        mascotGraphics.dispose();
    }

    private static final java.util.Map<String, BufferedImage> MASCOTS = new java.util.HashMap<>();

    /** 이름으로 마스코트 이미지를 그린다(예: "tanning.png"). 없으면 아무것도 안 그린다. */
    public static void drawMascot(Graphics2D graphics, String name, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        BufferedImage image = MASCOTS.computeIfAbsent(name, Theme::loadMascot);
        if (image == null) return;
        double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
        int drawWidth = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int drawHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2, drawWidth, drawHeight, null);
        g.dispose();
    }

    public static final class Mascot extends JPanel {
        public Mascot() {
            setOpaque(false);
            setPreferredSize(new Dimension(125, 125));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawGiryong(g, 0, 0, getWidth(), getHeight());
            g.dispose();
        }
    }
}
