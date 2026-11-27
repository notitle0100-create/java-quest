package kr.ac.kyonggi.javaquest;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import mascotkit.MascotAssets;
import mascotkit.MascotAssets.Expression;

final class MissionResultPanel extends JPanel {
    private static final MascotAssets MASCOTS = loadMascots();
    private final PlanetSkin skin;

    MissionResultPanel(Mission mission, boolean won, String detail,
                       String primaryLabel, Runnable primary, Runnable back) {
        int world = mission.chapterNumber();
        skin = PlanetSkin.forChapter(world);
        setLayout(new GridBagLayout());
        boolean human = won && world == 4 && mission.type() == GameType.HAND_CODING;
        JPanel card = skin.card();
        card.setLayout(new BorderLayout(28, 0));
        card.setPreferredSize(new Dimension(800, 416));
        card.add(new Portrait(world, won, human), BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel missionName = label(JourneyMapPanel.WORLD_NAMES[world - 1] + "  ·  " + mission.type().title(),
                20, Font.BOLD, skin.accentText());
        JLabel outcome = label(won ? "승리" : "패배", 56, Font.BOLD, won ? skin.success() : skin.danger());
        text.add(Box.createVerticalGlue());
        text.add(missionName);
        text.add(Box.createVerticalStrut(7));
        text.add(outcome);
        text.add(Box.createVerticalStrut(8));
        text.add(label(detail, 24, Font.BOLD, skin.ink()));
        text.add(Box.createVerticalStrut(32));
        addButton(text, primaryLabel, primary);
        if (back != null) {
            text.add(Box.createVerticalStrut(10));
            addButton(text, "월드맵으로", back);
        }
        text.add(Box.createVerticalGlue());
        card.add(text, BorderLayout.CENTER);
        add(card);
    }

    private void addButton(JPanel text, String title, Runnable action) {
        JButton button = skin.ghostButton(title);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 19f));
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setMaximumSize(new Dimension(254, 48));
        button.setPreferredSize(new Dimension(254, 48));
        button.addActionListener(event -> action.run());
        text.add(button);
    }

    private static JLabel label(String text, int size, int weight, Color color) {
        JLabel label = Theme.label(text, size, color);
        label.setFont(label.getFont().deriveFont(weight, (float) size));
        return label;
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            skin.paintBackground(g, this, getWidth(), getHeight());
        } finally {
            g.dispose();
        }
    }

    private static MascotAssets loadMascots() {
        try {
            return new MascotAssets();
        } catch (IOException exception) {
            System.err.println("결과 화면 표정 불러오기 실패: " + exception.getMessage());
            return null;
        }
    }

    private static final class Portrait extends JPanel {
        private final int world;
        private final Expression expression;
        private final BufferedImage human;

        Portrait(int world, boolean won, boolean human) {
            this.world = world;
            expression = won ? Expression.HAPPY : Expression.CRY;
            this.human = human ? CharacterGrowthPanel.loadHumanForm() : null;
            setOpaque(false);
            setPreferredSize(new Dimension(290, 364));
            getAccessibleContext().setAccessibleName(human ? "인간이 된 기룡이"
                    : world + "단계 기룡이 " + (won ? "기쁜 표정" : "슬픈 표정"));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getWidth() == 0 || getHeight() == 0) return;
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                if (human != null) {
                    double scale = Math.min(getWidth() / (double) human.getWidth(), getHeight() / (double) human.getHeight());
                    int width = (int) (human.getWidth() * scale), height = (int) (human.getHeight() * scale);
                    g.drawImage(human, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
                } else if (MASCOTS != null) {
                    var sprite = MASCOTS.frame(MascotAssets.CharacterId.GIRYONG, world, expression);
                    double scale = Math.min(getWidth() * .92 / sprite.width(), getHeight() * .94 / sprite.visibleHeight());
                    sprite.draw(g, getWidth() / 2.0, (getHeight() + sprite.visibleHeight() * scale) / 2, scale);
                } else {
                    Theme.drawCharacter(g, world, 0, 0, getWidth(), getHeight());
                }
            } finally {
                g.dispose();
            }
        }
    }
}
