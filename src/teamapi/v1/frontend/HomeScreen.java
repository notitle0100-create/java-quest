package teamapi.v1.frontend;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

public class HomeScreen extends JPanel {

    // ===== 색상 =====
    private static final Color NAVY        = new Color(30, 64, 124);
    private static final Color GREEN       = new Color(67, 143, 97);
    private static final Color GREEN_LIGHT = new Color(226, 244, 232);
    private static final Color BLUE_LIGHT  = new Color(224, 237, 251);
    private static final Color BG          = new Color(247, 250, 254);
    private static final Color TEXT        = new Color(40, 56, 84);
    private static final Color MUTED       = new Color(120, 135, 155);
    private static final Color LINE        = new Color(190, 214, 238);
    private static final Color YELLOW      = new Color(253, 240, 205);
    private static final Color WHITE       = Color.WHITE;

    // ===== 크기 =====
    private static final int SIDEBAR_WIDTH = 240;
    private static final int HEADER_HEIGHT = 70;

    // 마스코트 이미지 경로 (없으면 자동으로 생략됨)
    private static final String MASCOT_PATH = "/images/mascot.png";

    private static final String FONT_FAMILY = pickFont(
        "Malgun Gothic", "Apple SD Gothic Neo", "Noto Sans CJK KR", "Dialog"
    );

    private final Navigator nav;

    public HomeScreen(Navigator nav) {
        this.nav = nav;

        setLayout(new BorderLayout());
        setBackground(BG);

        add(createHeader(), BorderLayout.NORTH);
        add(createSidebar(), BorderLayout.WEST);
        add(createContent(), BorderLayout.CENTER);
    }

    // =====================================================
    // 상단 헤더
    // =====================================================
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(WHITE);
        header.setPreferredSize(new Dimension(0, HEADER_HEIGHT));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, LINE));

        JLabel logo = label("JAVA QUEST", 24, Font.BOLD, NAVY);
        logo.setBorder(new EmptyBorder(0, 40, 0, 0));
        logo.setPreferredSize(new Dimension(SIDEBAR_WIDTH + 40, HEADER_HEIGHT));

        JLabel page = label("홈", 20, Font.BOLD, NAVY);
        page.setBorder(new EmptyBorder(0, 30, 0, 0));

        JLabel user = label("Java 탐험가님", 14, Font.PLAIN, MUTED);
        user.setBorder(new EmptyBorder(0, 0, 0, 40));

        header.add(logo, BorderLayout.WEST);
        header.add(page, BorderLayout.CENTER);
        header.add(user, BorderLayout.EAST);

        return header;
    }

    // =====================================================
    // 사이드바
    // =====================================================
    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(WHITE);
        side.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        side.setBorder(new EmptyBorder(40, 20, 30, 20));

        MenuButton home    = new MenuButton("HOME", "홈", true);
        MenuButton map     = new MenuButton("MAP", "학습 여정", false);
        MenuButton collect = new MenuButton("COLLECT", "도감", false);
        MenuButton set     = new MenuButton("SET", "설정", false);

        home.addActionListener(e -> nav.goTo(Navigator.HOME));
        map.addActionListener(e -> nav.goTo(Navigator.GAME_SELECT));
        // map, collect, set 은 화면이 만들어지면 nav.goTo(...) 로 연결

        JPanel menus = new JPanel();
        menus.setOpaque(false);
        menus.setLayout(new BoxLayout(menus, BoxLayout.Y_AXIS));

        menus.add(home);
        menus.add(Box.createVerticalStrut(14));
        menus.add(map);
        menus.add(Box.createVerticalStrut(14));
        menus.add(collect);
        menus.add(Box.createVerticalStrut(14));
        menus.add(set);

        side.add(menus, BorderLayout.NORTH);
        side.add(createStreakBox(), BorderLayout.SOUTH);

        return side;
    }

    private JPanel createStreakBox() {
        RoundedPanel box = new RoundedPanel(GREEN_LIGHT, null, 18);
        box.setLayout(new GridLayout(2, 1, 0, 4));
        box.setBorder(new EmptyBorder(16, 10, 16, 10));

        JLabel title = label("오늘의 연속 학습", 12, Font.BOLD, GREEN);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel value = label("7일째", 20, Font.BOLD, GREEN);
        value.setHorizontalAlignment(SwingConstants.CENTER);

        box.add(title);
        box.add(value);
        return box;
    }

    // =====================================================
    // 메인 콘텐츠
    // =====================================================
    private JScrollPane createContent() {
        JPanel content = new JPanel();
        content.setBackground(BG);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(35, 40, 35, 40));

        content.add(createGreeting());
        content.add(Box.createVerticalStrut(35));
        content.add(createMainCards());
        content.add(Box.createVerticalStrut(28));
        content.add(createStatsBar());

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        return scroll;
    }

    private JPanel createGreeting() {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setAlignmentX(LEFT_ALIGNMENT);

        box.add(createBadge("DAY 7", YELLOW, TEXT, 14));
        box.add(Box.createVerticalStrut(14));
        box.add(label("반가워요, Java 탐험가!", 33, Font.BOLD, NAVY));
        box.add(Box.createVerticalStrut(8));
        box.add(label("오늘은 메소드 챕터를 이어서 학습해볼까요?", 17, Font.PLAIN, MUTED));

        return box;
    }

    private JPanel createMainCards() {
        JPanel cards = new JPanel(new GridBagLayout());
        cards.setOpaque(false);
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setPreferredSize(new Dimension(0, 270));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        // 학습 카드 : 목표 카드 = 2 : 1 비율
        gbc.gridx = 0;
        gbc.weightx = 2;
        gbc.insets = new Insets(0, 0, 0, 20);
        cards.add(createLearningCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 0, 0);
        cards.add(createGoalCard(), gbc);

        return cards;
    }

    // ----- 현재 학습 카드 -----
    private JPanel createLearningCard() {
        RoundedPanel card = new RoundedPanel(WHITE, LINE, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(26, 30, 26, 30));

        JPanel badge = createBadge("현재 학습", GREEN_LIGHT, GREEN, 13);

        RoundedProgressBar progress = new RoundedProgressBar(50, GREEN, new Color(190, 214, 238));
        progress.setAlignmentX(LEFT_ALIGNMENT);
        progress.setPreferredSize(new Dimension(340, 12));
        progress.setMaximumSize(new Dimension(340, 12));

        RoundedButton button = new RoundedButton("이어 학습하기", GREEN, 12);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setFont(font(Font.BOLD, 18));
        button.setForeground(WHITE);
        button.setPreferredSize(new Dimension(190, 50));
        button.setMaximumSize(new Dimension(190, 50));

        // 학습 화면이 생기기 전까지는 버그 헌터로 연결
        button.addActionListener(e -> nav.goTo(Navigator.GAME_SELECT));

        card.add(badge);
        card.add(Box.createVerticalStrut(16));
        card.add(label("Chapter 03. 메소드", 26, Font.BOLD, NAVY));
        card.add(Box.createVerticalStrut(6));
        card.add(label("매개변수와 반환값", 17, Font.PLAIN, MUTED));
        card.add(Box.createVerticalStrut(18));
        card.add(label("미션 2 / 4 완료", 14, Font.BOLD, MUTED));
        card.add(Box.createVerticalStrut(8));
        card.add(progress);
        card.add(Box.createVerticalGlue());
        card.add(button);

        return card;
    }

    // ----- 오늘의 목표 카드 -----
    private JPanel createGoalCard() {
        RoundedPanel card = new RoundedPanel(BLUE_LIGHT, null, 20);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(26, 30, 26, 20));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

        JLabel desc = label(
            "<html>미션 4개를 완료하면<br>다음 챕터가 열려요.</html>",
            18, Font.BOLD, TEXT
        );

        RoundedPanel time = new RoundedPanel(WHITE, null, 12);
        time.setLayout(new BorderLayout());
        time.setBorder(new EmptyBorder(8, 18, 8, 18));
        time.add(label("예상 12분", 13, Font.BOLD, MUTED));
        time.setAlignmentX(LEFT_ALIGNMENT);
        time.setMaximumSize(time.getPreferredSize());

        text.add(label("오늘의 목표", 18, Font.BOLD, NAVY));
        text.add(Box.createVerticalStrut(28));
        text.add(desc);
        text.add(Box.createVerticalGlue());
        text.add(time);

        card.add(text, BorderLayout.CENTER);

        JLabel mascot = createMascot(150);
        if (mascot != null) {
            card.add(mascot, BorderLayout.EAST);
        }

        return card;
    }

    // ----- 하단 통계 -----
    private JPanel createStatsBar() {
        RoundedPanel bar = new RoundedPanel(WHITE, LINE, 20);
        bar.setLayout(new GridLayout(1, 4, 10, 0));
        bar.setBorder(new EmptyBorder(32, 35, 32, 35));
        bar.setAlignmentX(LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(0, 105));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));

        bar.add(label("최근 성과", 15, Font.BOLD, MUTED));
        bar.add(createStat("정답률", "86%"));
        bar.add(createStat("획득 별", "18개"));
        bar.add(createStat("연속 학습", "7일"));

        return bar;
    }

    private JPanel createStat(String title, String value) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.add(label(title, 20, Font.BOLD, NAVY));
        p.add(label(value, 20, Font.BOLD, NAVY));
        return p;
    }

    // =====================================================
    // 공통 헬퍼
    // =====================================================
    private static String pickFont(String... candidates) {
        String[] installed = GraphicsEnvironment
                .getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String want : candidates) {
            for (String have : installed) {
                if (have.equalsIgnoreCase(want)) return have;
            }
        }
        return "Dialog";
    }

    private static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel createBadge(String text, Color bg, Color fg, int size) {
        RoundedPanel badge = new RoundedPanel(bg, null, 12);
        badge.setLayout(new BorderLayout());
        badge.setBorder(new EmptyBorder(8, 18, 8, 18));
        badge.add(label(text, size, Font.BOLD, fg));
        badge.setAlignmentX(LEFT_ALIGNMENT);
        badge.setMaximumSize(badge.getPreferredSize());
        return badge;
    }

    private JLabel createMascot(int size) {
        URL url = getClass().getResource(MASCOT_PATH);
        if (url == null) return null;

        Image img = new ImageIcon(url).getImage()
                .getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new JLabel(new ImageIcon(img));
    }

    // =====================================================
    // 커스텀 컴포넌트
    // =====================================================

    /** 둥근 모서리 + 선택적 테두리 패널 */
    private static class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color border;
        private final int radius;

        RoundedPanel(Color fill, Color border, int radius) {
            this.fill = fill;
            this.border = border;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));

            if (border != null) {
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(
                        1, 1, getWidth() - 2, getHeight() - 2, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** 둥근 버튼 */
    private static class RoundedButton extends JButton {
        private final Color base;
        private final int radius;

        RoundedButton(String text, Color base, int radius) {
            super(text);
            this.base = base;
            this.radius = radius;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Color c = base;
            if (getModel().isPressed())       c = base.darker().darker();
            else if (getModel().isRollover()) c = base.darker();

            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** 사이드바 메뉴 버튼 (영문 라벨 + 한글 라벨) */
    private static class MenuButton extends JButton {
        private final String en;
        private final String ko;
        private final boolean selected;

        MenuButton(String en, String ko, boolean selected) {
            this.en = en;
            this.ko = ko;
            this.selected = selected;

            setAlignmentX(LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(200, 56));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (selected) {
                g2.setColor(BLUE_LIGHT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(240, 245, 251));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
            }

            int baseY = getHeight() / 2 + 5;

            g2.setFont(font(Font.BOLD, 12));
            g2.setColor(selected ? NAVY : TEXT);
            g2.drawString(en, 18, baseY);

            g2.setFont(font(selected ? Font.BOLD : Font.PLAIN, 16));
            g2.setColor(selected ? NAVY : MUTED);
            g2.drawString(ko, 100, baseY + 1);

            g2.dispose();
        }
    }

    /** 둥근 진행바 */
    private static class RoundedProgressBar extends JComponent {
        private final int percent;
        private final Color fill;
        private final Color track;

        RoundedProgressBar(int percent, Color fill, Color track) {
            this.percent = percent;
            this.fill = fill;
            this.track = track;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();

            g2.setColor(track);
            g2.fillRoundRect(0, 0, w, h, h, h);

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w * percent / 100, h, h, h);

            g2.dispose();
        }
    }
}