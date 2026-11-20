package kr.ac.kyonggi.javaquest;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicButtonUI;

/** 기룡이가 변해 가는 모습을 모아 보는 화면. */
final class CharacterGrowthPanel extends JPanel {
    private static final int FORM_COUNT = 5;
    private static final int STAGES_PER_WORLD = 4;
    private static final String[] FORM_NAMES = {
        "처음 만난 기룡이", "새로운 모습의 기룡이", "사람에 가까워진 기룡이",
        "거의 사람이 된 기룡이", "사람이 된 기룡이"
    };
    private static final String[] MILESTONE_NAMES = {
        "지구", "달 도착", "토성 도착", "태양 도착", "태양 완주"
    };
    private static final String[] FORM_LABELS = {"지구", "달 도착", "토성 도착", "태양 도착", "완주"};
    private static final String[] FORM_DESCRIPTIONS = {
        "처음 만난 기룡이와 여정을 시작해요.",
        "지구를 떠나 달에 도착해 기룡이가 조금 성장했어요.",
        "달을 지나 토성에 도착한 기룡이예요. 사람 모습에 더 가까워졌어요.",
        "토성 너머 태양에 도착했어요. 거의 사람이 된 모습이에요.",
        "태양의 마지막 스테이지를 마치고 마침내 사람이 되었어요."
    };
    private static final Color[] ACCENTS = {
        new Color(117, 176, 255), new Color(144, 170, 255),
        new Color(184, 150, 255), new Color(255, 173, 116), new Color(126, 226, 190)
    };
    private static final Color WHITE = new Color(246, 248, 255);
    private static final Color MUTED = new Color(185, 198, 225);
    private static final BufferedImage[] FORMS = loadForms();

    private final LearningService service;
    private final JourneyMapPanel.DemoState demo;
    private final BufferedImage background = Images.load("space-background.png");
    private final CharacterArt currentArt = new CharacterArt();
    private final CharacterArt nextArt = new CharacterArt();
    private final JLabel collectionCount = Theme.label("", 13, WHITE);
    private final JLabel formKicker = Theme.label("", 11, new Color(196, 184, 255));
    private final JLabel formTitle = Theme.label("", 25, WHITE);
    private final JLabel formDescription = Theme.label("", 14, MUTED);
    private final JLabel progressSummary = Theme.label("", 13, WHITE);
    private final JProgressBar collectionProgress = new JProgressBar(0, 100);
    private final JLabel nextTitle = Theme.label("", 17, WHITE);
    private final JLabel nextRequirement = Theme.label("", 12, MUTED);
    private final JLabel nextWorldProgress = Theme.label("", 12, MUTED);
    private final JProgressBar worldProgress = new JProgressBar(0, 4);
    private final List<MilestoneButton> milestoneButtons = new ArrayList<>();
    private int unlockedForms;
    private int selectedForm;

    CharacterGrowthPanel(LearningService service, JourneyMapPanel.DemoState demo) {
        this.service = service;
        this.demo = demo;
        unlockedForms = unlockedFormCount();
        selectedForm = unlockedForms - 1;

        setLayout(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(21, 30, 18, 30));
        add(buildHeading(), BorderLayout.NORTH);
        add(buildMainArea(), BorderLayout.CENTER);
        add(buildCollectionStrip(), BorderLayout.SOUTH);
        refreshSelection();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        Images.drawCover(g, background, getWidth(), getHeight());
        g.setPaint(new GradientPaint(0, 0, new Color(8, 16, 43, 142),
                0, getHeight(), new Color(10, 19, 48, 190)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private JPanel buildHeading() {
        JPanel heading = new JPanel(new BorderLayout(20, 0));
        heading.setOpaque(false);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel eyebrow = Theme.label("✦  GIRYONG GROWTH COLLECTION", 11, new Color(194, 184, 255));
        eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD, 11f));
        JLabel title = Theme.title("기룡이의 새로운 모습");
        title.setForeground(Color.WHITE);
        JLabel subtitle = Theme.label("월드를 하나씩 완주하며 기룡이의 변화를 모아 보세요.", 14, new Color(214, 224, 246));
        words.add(eyebrow);
        words.add(Box.createVerticalStrut(3));
        words.add(title);
        words.add(Box.createVerticalStrut(3));
        words.add(subtitle);
        heading.add(words, BorderLayout.CENTER);

        GlassPanel countPill = new GlassPanel(new Color(13, 24, 58, 205), new Color(186, 198, 255, 70), 18);
        countPill.setLayout(new BoxLayout(countPill, BoxLayout.Y_AXIS));
        countPill.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel caption = Theme.label("수집한 모습", 10, MUTED);
        caption.setAlignmentX(Component.CENTER_ALIGNMENT);
        collectionCount.setFont(collectionCount.getFont().deriveFont(Font.BOLD, 17f));
        collectionCount.setAlignmentX(Component.CENTER_ALIGNMENT);
        countPill.add(caption);
        countPill.add(Box.createVerticalStrut(3));
        countPill.add(collectionCount);
        heading.add(countPill, BorderLayout.EAST);
        return heading;
    }

    private JPanel buildMainArea() {
        JPanel main = new JPanel(new BorderLayout(14, 0));
        main.setOpaque(false);

        GlassPanel hero = new GlassPanel(new Color(9, 20, 52, 190), new Color(199, 214, 255, 70), 24);
        hero.setLayout(new BorderLayout(14, 0));
        hero.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 18));
        currentArt.setPreferredSize(new Dimension(300, 350));
        hero.add(currentArt, BorderLayout.WEST);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        formKicker.setFont(formKicker.getFont().deriveFont(Font.BOLD, 11f));
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 25f));
        formDescription.setAlignmentX(Component.LEFT_ALIGNMENT);
        formDescription.setMaximumSize(new Dimension(460, 48));
        progressSummary.setFont(progressSummary.getFont().deriveFont(Font.BOLD, 13f));
        collectionProgress.setStringPainted(false);
        collectionProgress.setBorderPainted(false);
        collectionProgress.setBackground(new Color(35, 48, 82));
        collectionProgress.setForeground(new Color(128, 123, 255));
        collectionProgress.setMaximumSize(new Dimension(480, 10));
        collectionProgress.setPreferredSize(new Dimension(360, 10));

        details.add(Box.createVerticalGlue());
        details.add(formKicker);
        details.add(Box.createVerticalStrut(10));
        details.add(formTitle);
        details.add(Box.createVerticalStrut(8));
        details.add(formDescription);
        details.add(Box.createVerticalStrut(21));
        details.add(progressSummary);
        details.add(Box.createVerticalStrut(9));
        details.add(collectionProgress);
        details.add(Box.createVerticalStrut(15));
        details.add(createStatsLine());
        details.add(Box.createVerticalGlue());
        hero.add(details, BorderLayout.CENTER);
        main.add(hero, BorderLayout.CENTER);
        main.add(buildNextReward(), BorderLayout.EAST);
        return main;
    }

    private JPanel createStatsLine() {
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        line.setOpaque(false);
        line.add(statPill("★", service.totalStars() * 25 + "점", "성장 포인트", new Color(255, 207, 99)));
        line.add(statPill("✦", service.totalStars() + "개", "모은 별", new Color(155, 211, 255)));
        return line;
    }

    private JPanel statPill(String icon, String value, String caption, Color tint) {
        GlassPanel pill = new GlassPanel(new Color(255, 255, 255, 17), new Color(226, 234, 255, 40), 14);
        pill.setLayout(new FlowLayout(FlowLayout.LEFT, 7, 5));
        JLabel mark = Theme.label(icon, 17, tint);
        JLabel words = Theme.label("<html><b>" + value + "</b> <span style='color:#b9c6e1'>" + caption + "</span></html>", 12, WHITE);
        pill.add(mark);
        pill.add(words);
        return pill;
    }

    private JPanel buildNextReward() {
        GlassPanel panel = new GlassPanel(new Color(10, 21, 55, 203), new Color(199, 214, 255, 72), 24);
        panel.setPreferredSize(new Dimension(292, 350));
        panel.setLayout(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 13, 16));
        JLabel kicker = Theme.label("NEXT TRANSFORMATION", 10, new Color(193, 183, 255));
        kicker.setFont(kicker.getFont().deriveFont(Font.BOLD, 10f));
        panel.add(kicker, BorderLayout.NORTH);
        nextArt.setPreferredSize(new Dimension(240, 188));
        panel.add(nextArt, BorderLayout.CENTER);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        nextTitle.setFont(nextTitle.getFont().deriveFont(Font.BOLD, 17f));
        nextRequirement.setAlignmentX(Component.LEFT_ALIGNMENT);
        nextWorldProgress.setAlignmentX(Component.LEFT_ALIGNMENT);
        worldProgress.setStringPainted(false);
        worldProgress.setBorderPainted(false);
        worldProgress.setBackground(new Color(35, 48, 82));
        worldProgress.setForeground(new Color(99, 203, 189));
        worldProgress.setMaximumSize(new Dimension(260, 8));
        worldProgress.setPreferredSize(new Dimension(220, 8));
        details.add(nextTitle);
        details.add(Box.createVerticalStrut(4));
        details.add(nextRequirement);
        details.add(Box.createVerticalStrut(10));
        details.add(nextWorldProgress);
        details.add(Box.createVerticalStrut(5));
        details.add(worldProgress);
        panel.add(details, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCollectionStrip() {
        JPanel strip = new JPanel(new BorderLayout(0, 8));
        strip.setOpaque(false);
        JPanel titleLine = new JPanel(new BorderLayout());
        titleLine.setOpaque(false);
        JLabel title = Theme.label("성장 기록", 14, WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        titleLine.add(title, BorderLayout.WEST);
        titleLine.add(Theme.label("미션을 완료하면 다음 모습이 열려요", 11, MUTED), BorderLayout.EAST);
        strip.add(titleLine, BorderLayout.NORTH);

        JPanel cards = new JPanel(new java.awt.GridLayout(1, FORM_COUNT, 9, 0));
        cards.setOpaque(false);
        for (int index = 0; index < FORM_COUNT; index++) {
            final int form = index;
            MilestoneButton button = new MilestoneButton(index);
            button.addActionListener(event -> {
                if (form < unlockedForms) {
                    selectedForm = form;
                    refreshSelection();
                }
            });
            milestoneButtons.add(button);
            cards.add(button);
        }
        strip.add(cards, BorderLayout.CENTER);
        return strip;
    }

    private void refreshSelection() {
        selectedForm = Math.max(0, Math.min(unlockedForms - 1, selectedForm));
        Color accent = ACCENTS[selectedForm];
        currentArt.setForm(selectedForm, accent, false);
        formKicker.setText("FORM  %02d  ·  %s".formatted(selectedForm + 1, FORM_LABELS[selectedForm]));
        formTitle.setText(FORM_NAMES[selectedForm]);
        formDescription.setText("<html>" + FORM_DESCRIPTIONS[selectedForm] + "</html>");
        boolean current = selectedForm == unlockedForms - 1;
        progressSummary.setText(current ? "현재 모습  ·  성장 단계 %d / %d".formatted(selectedForm + 1, FORM_COUNT)
                : "도감 미리보기  ·  성장 단계 %d / %d".formatted(selectedForm + 1, FORM_COUNT));
        collectionProgress.setValue(Math.round(100f * unlockedForms / FORM_COUNT));
        collectionCount.setText(unlockedForms + " / " + FORM_COUNT);

        if (unlockedForms < FORM_COUNT) {
            int worldNumber = unlockedForms;
            Chapter chapter = service.chapters().get(worldNumber - 1);
            int completed = demo.on
                    ? Math.max(0, Math.min(chapter.missions().size(), demo.frontier - (worldNumber - 1) * STAGES_PER_WORLD))
                    : service.completedCount(chapter);
            nextArt.setForm(unlockedForms, ACCENTS[unlockedForms], true);
            nextTitle.setText(FORM_NAMES[unlockedForms]);
            nextRequirement.setText("다음 여정 완료 보상");
            nextWorldProgress.setText("여정 진행  %d / %d 스테이지".formatted(completed, chapter.missions().size()));
            worldProgress.setMaximum(chapter.missions().size());
            worldProgress.setValue(completed);
        } else {
            nextArt.setForm(FORM_COUNT - 1, ACCENTS[FORM_COUNT - 1], false);
            nextTitle.setText("모든 모습 수집 완료!");
            nextRequirement.setText("모든 성장 모습을 모았어요.");
            nextWorldProgress.setText("다섯 가지 모습을 모두 수집했어요.");
            worldProgress.setMaximum(1);
            worldProgress.setValue(1);
        }

        for (int index = 0; index < milestoneButtons.size(); index++) {
            milestoneButtons.get(index).setState(index < unlockedForms, index == selectedForm,
                    index == unlockedForms - 1);
        }
    }

    private int unlockedFormCount() {
        if (demo.on) {
            if (demo.frontier >= WorldMapLayout.NODE_COUNT - 1) return FORM_COUNT;
            int reachedWorld = demo.frontier / STAGES_PER_WORLD + 1;
            return Math.max(1, Math.min(FORM_COUNT - 1, reachedWorld));
        }

        int count = 1; // 시작 모습은 처음부터 볼 수 있다.
        for (Chapter chapter : service.chapters()) {
            if (!service.isChapterComplete(chapter)) break;
            count++;
        }
        return Math.min(FORM_COUNT, count);
    }

    private static BufferedImage[] loadForms() {
        return new BufferedImage[] {
            Theme.characterImage(1), Theme.characterImage(2), Theme.characterImage(3),
            Theme.characterImage(4), loadHumanForm()
        };
    }

    private static BufferedImage loadHumanForm() {
        try (InputStream resource = CharacterGrowthPanel.class.getResourceAsStream("/ending/giryong-human.png")) {
            if (resource != null) return ImageIO.read(resource);
        } catch (IOException ignored) {
            // 아래 기본 형태로 대체한다.
        }
        return Theme.characterImage(4);
    }

    private static void drawContained(Graphics2D g, BufferedImage image, int x, int y, int width, int height,
                                      float opacity) {
        if (image == null || width <= 0 || height <= 0) return;
        double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
        int drawWidth = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int drawHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
        g.setComposite(AlphaComposite.SrcOver.derive(opacity));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, x + (width - drawWidth) / 2, y + (height - drawHeight) / 2,
                drawWidth, drawHeight, null);
        g.setComposite(AlphaComposite.SrcOver);
    }

    private final class MilestoneButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final int form;
        private boolean unlocked;
        private boolean selected;
        private boolean newest;

        MilestoneButton(int form) {
            this.form = form;
            setUI(new BasicButtonUI());
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(180, 118));
            setAccessibleContextName(MILESTONE_NAMES[form] + " · " + FORM_NAMES[form]);
        }

        private void setAccessibleContextName(String name) {
            getAccessibleContext().setAccessibleName(name);
            setToolTipText(name);
        }

        void setState(boolean unlocked, boolean selected, boolean newest) {
            this.unlocked = unlocked;
            this.selected = selected;
            this.newest = newest;
            setEnabled(unlocked);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Color accent = ACCENTS[form];
            Color fill = selected ? new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 42)
                    : new Color(9, 18, 46, unlocked ? 176 : 145);
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 18, 18));
            g.setStroke(new BasicStroke(selected ? 2f : 1f));
            g.setColor(selected ? accent : new Color(202, 216, 255, unlocked ? 68 : 36));
            g.draw(new RoundRectangle2D.Double(1, 1, w - 3, h - 3, 18, 18));

            int artWidth = 57, artHeight = h - 18;
            int artX = 8, artY = 9;
            drawContained(g, FORMS[form], artX, artY, artWidth, artHeight, unlocked ? 1f : .25f);
            if (!unlocked) drawLock(g, artX + 17, artY + 27, 25, new Color(226, 233, 255, 200));

            int textX = artX + artWidth + 7;
            g.setFont(new Font("Malgun Gothic", Font.BOLD, 10));
            g.setColor(selected ? accent : new Color(181, 194, 225));
            g.drawString(MILESTONE_NAMES[form], textX, 25);
            g.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
            g.setColor(unlocked ? WHITE : new Color(155, 169, 202));
            drawEllipsized(g, FORM_NAMES[form], textX, 48, Math.max(40, w - textX - 9));

            String status = !unlocked ? "잠김" : newest ? "현재 모습" : selected ? "선택 중" : "획득";
            g.setFont(new Font("Malgun Gothic", Font.BOLD, 10));
            g.setColor(!unlocked ? new Color(153, 164, 193) : newest ? new Color(121, 231, 189) : new Color(174, 215, 255));
            g.drawString(status, textX, h - 17);
            g.dispose();
        }

        private void drawEllipsized(Graphics2D g, String text, int x, int y, int width) {
            FontMetrics metrics = g.getFontMetrics();
            String value = text;
            while (value.length() > 1 && metrics.stringWidth(value) > width) {
                value = value.substring(0, value.length() - 1);
            }
            if (!value.equals(text)) value = value.substring(0, Math.max(0, value.length() - 1)) + "…";
            g.drawString(value, x, y);
        }
    }

    private static void drawLock(Graphics2D g, int x, int y, int size, Color color) {
        g.setColor(new Color(14, 22, 49, 205));
        g.fill(new RoundRectangle2D.Double(x, y + size * .42, size, size * .62, 7, 7));
        g.setColor(color);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(x + size * .2, y, size * .6, size * .72, 0, 180, Arc2D.OPEN));
        g.fill(new RoundRectangle2D.Double(x, y + size * .42, size, size * .58, 7, 7));
        g.setColor(new Color(40, 53, 87));
        g.fill(new Ellipse2D.Double(x + size * .43, y + size * .59, size * .14, size * .14));
        g.drawLine(x + size / 2, (int) (y + size * .71), x + size / 2, (int) (y + size * .83));
    }

    private static final class CharacterArt extends JComponent {
        private static final long serialVersionUID = 1L;
        private int form;
        private Color accent = ACCENTS[0];
        private boolean locked;

        void setForm(int form, Color accent, boolean locked) {
            this.form = Math.max(0, Math.min(FORM_COUNT - 1, form));
            this.accent = accent;
            this.locked = locked;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2, cy = getHeight() / 2;
            g.setPaint(new GradientPaint(cx, cy - getHeight() / 2f, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 55),
                    cx, cy + getHeight() / 2f, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 0)));
            g.fillOval(cx - getWidth() / 2 + 8, cy - getHeight() / 2 + 14, getWidth() - 16, getHeight() - 20);
            drawContained(g, FORMS[form], 7, 4, getWidth() - 14, getHeight() - 8, locked ? .22f : 1f);
            if (locked) drawLock(g, cx - 19, cy - 19, 38, WHITE);
            g.dispose();
        }
    }

    private static final class GlassPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color fill;
        private final Color line;
        private final int arc;

        GlassPanel(Color fill, Color line, int arc) {
            this.fill = fill;
            this.line = line;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, arc, arc));
            g.setColor(line);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 2, getHeight() - 2, arc, arc));
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
