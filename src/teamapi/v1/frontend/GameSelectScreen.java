package teamapi.v1.frontend;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;

public class GameSelectScreen extends JPanel {

    // ===== 색상 =====
    private static final Color NAVY         = new Color(30, 64, 124);
    private static final Color GREEN        = new Color(67, 143, 97);
    private static final Color GREEN_LIGHT  = new Color(226, 244, 232);
    private static final Color BLUE_LIGHT   = new Color(224, 237, 251);
    private static final Color BG           = new Color(247, 250, 254);
    private static final Color TEXT         = new Color(40, 56, 84);
    private static final Color MUTED        = new Color(120, 135, 155);
    private static final Color LINE         = new Color(190, 214, 238);
    private static final Color YELLOW       = new Color(253, 240, 205);
    private static final Color ORANGE       = new Color(232, 146, 112);
    private static final Color ORANGE_LIGHT = new Color(252, 228, 216);
    private static final Color LOCKED_BG    = new Color(240, 245, 251);
    private static final Color WHITE        = Color.WHITE;

    // ===== 크기 =====
    private static final int HEADER_HEIGHT = 70;
    private static final int CARD_HEIGHT   = 400;
    private static final String MASCOT_PATH = "/images/mascot.png";

    private static final String FONT_FAMILY = pickFont(
        "Malgun Gothic", "Apple SD Gothic Neo", "Noto Sans CJK KR", "Dialog"
    );

    private final Navigator nav;

    public GameSelectScreen(Navigator nav) {
        this.nav = nav;

        setLayout(new BorderLayout());
        setBackground(BG);

        add(createHeader(), BorderLayout.NORTH);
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
        logo.setPreferredSize(new Dimension(280, HEADER_HEIGHT));
        logo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                nav.goTo(Navigator.HOME);
            }
        });

        JLabel page = label("게임 선택", 20, Font.BOLD, NAVY);

        JPanel badgeWrap = new JPanel(new GridBagLayout());
        badgeWrap.setOpaque(false);
        badgeWrap.setBorder(new EmptyBorder(0, 0, 0, 40));
        badgeWrap.add(createBadge("Chapter 03. 메소드", GREEN_LIGHT, GREEN, 14));

        header.add(logo, BorderLayout.WEST);
        header.add(page, BorderLayout.CENTER);
        header.add(badgeWrap, BorderLayout.EAST);
        return header;
    }

    // =====================================================
    // 메인 콘텐츠
    // =====================================================
    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(BG);
        content.setBorder(new EmptyBorder(32, 40, 20, 40));

        content.add(createTitle(), BorderLayout.NORTH);
        content.add(createCards(), BorderLayout.CENTER);
        content.add(createBottom(), BorderLayout.SOUTH);
        return content;
    }

    private JPanel createTitle() {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(0, 0, 28, 0));

        box.add(label("어떤 게임으로 학습할까요?", 34, Font.BOLD, NAVY));
        box.add(Box.createVerticalStrut(8));
        box.add(label("게임을 하나 골라 미션을 완료하면 다음 챕터가 열려요.",
                16, Font.PLAIN, MUTED));
        return box;
    }

    /** 게임 카드 3장 (고정 높이, 위쪽 정렬) */
        /** 게임 카드 3장 (2단계 / 3단계 / 4단계 최종) */
    private JPanel createCards() {
        JPanel row = new JPanel(new GridLayout(1, 3, 24, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, CARD_HEIGHT));

        row.add(createGameCard(
            "2단계", "BUG", BLUE_LIGHT, NAVY,
            "오류 찾기 · 수정",
            "코드에서 오류를 찾아 고치고, 빈칸 채우기와 OX 퀴즈로 코드의 동작 원리를 익혀요.",
            "혼자 하기 · 제한 시간", ORANGE_LIGHT, ORANGE,
            Navigator.BUG_HUNTER, true
        ));

        row.add(createGameCard(
            "3단계", "?", LOCKED_BG, MUTED,
            "새로운 게임",
            "새로운 게임이 곧 추가될 예정이에요. 조금만 기다려 주세요!",
            "COMING SOON", LOCKED_BG, MUTED,
            null, false
        ));

        row.add(createGameCard(
            "4단계 · 최종", "</>", GREEN_LIGHT, GREEN,
            "손코딩 문제 해결",
            "조건에 맞는 코드를 직접 작성해 정확한 출력값을 만들어요. 틀리면 체력이 줄어드는 가장 어려운 단계예요.",
            "체력 3 · 최고 난이도", ORANGE_LIGHT, ORANGE,
            Navigator.TYPING, true
        ));

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(row, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel createGameCard(
        String tag, String icon, Color iconBg, Color iconFg,
        String title, String desc,
        String mode, Color modeBg, Color modeFg,
        String target, boolean enabled
    ) {
        RoundedPanel card = new RoundedPanel(enabled ? WHITE : LOCKED_BG, LINE, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 30, 28, 30));

        // 아이콘 박스
        RoundedPanel iconBox = new RoundedPanel(iconBg, null, 20);
        iconBox.setLayout(new GridBagLayout());
        iconBox.setPreferredSize(new Dimension(88, 88));
        iconBox.setMaximumSize(new Dimension(88, 88));
        iconBox.setAlignmentX(LEFT_ALIGNMENT);

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 26));
        iconLabel.setForeground(iconFg);
        iconBox.add(iconLabel);

        JLabel tagLabel = label(tag, 13, Font.BOLD, enabled ? GREEN : MUTED);
        JLabel titleLabel = label(title, 26, Font.BOLD, enabled ? NAVY : MUTED);

        JLabel descLabel = label(
            "<html><body style='width:260px'>" + desc + "</body></html>",
            15, Font.PLAIN, MUTED
        );

        RoundedPanel modeBadge = createBadge(mode, modeBg, modeFg, 13);
        modeBadge.setAlignmentX(LEFT_ALIGNMENT);
        modeBadge.setMaximumSize(modeBadge.getPreferredSize());

        RoundedButton button = new RoundedButton(enabled ? "시작하기" : "준비 중", GREEN, 14);
        button.setFont(font(Font.BOLD, 18));
        button.setForeground(WHITE);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setPreferredSize(new Dimension(200, 52));
        button.setMaximumSize(new Dimension(200, 52));
        button.setEnabled(enabled);
        if (enabled) {
            button.addActionListener(e -> nav.goTo(target));
        }

        card.add(iconBox);
        card.add(Box.createVerticalStrut(20));
        card.add(tagLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(descLabel);
        card.add(Box.createVerticalStrut(16));
        card.add(modeBadge);
        card.add(Box.createVerticalGlue());
        card.add(button);

        return card;
    }

    // ----- 하단: 홈으로 / 마스코트 -----
    private JPanel createBottom() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(24, 0, 0, 0));

        RoundedButton homeButton = new RoundedButton("홈으로", BLUE_LIGHT, 14);
        homeButton.setFont(font(Font.BOLD, 16));
        homeButton.setForeground(NAVY);
        homeButton.setPreferredSize(new Dimension(140, 56));
        homeButton.addActionListener(e -> nav.goTo(Navigator.HOME));

        RoundedPanel hint = new RoundedPanel(YELLOW, null, 12);
        hint.setLayout(new BorderLayout());
        hint.setBorder(new EmptyBorder(10, 22, 10, 22));
        hint.add(label("오늘의 목표: 미션 4개 완료", 14, Font.BOLD, TEXT));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        actions.setOpaque(false);
        actions.add(homeButton);
        actions.add(hint);

        bottom.add(actions, BorderLayout.WEST);

        JLabel mascot = createMascot(110);
        if (mascot != null) {
            bottom.add(mascot, BorderLayout.EAST);
        }
        return bottom;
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

    private static RoundedPanel createBadge(String text, Color bg, Color fg, int size) {
        RoundedPanel badge = new RoundedPanel(bg, null, 12);
        badge.setLayout(new BorderLayout());
        badge.setBorder(new EmptyBorder(8, 20, 8, 20));
        badge.add(label(text, size, Font.BOLD, fg));
        return badge;
    }

    private JLabel createMascot(int size) {
        URL url = getClass().getResource(MASCOT_PATH);
        if (url == null) return null;

        Image img = new ImageIcon(url).getImage()
                .getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new JLabel(new ImageIcon(img));
    }

    private static void applyQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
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
            applyQuality(g2);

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

    /** 둥근 버튼 (비활성 시 회색) */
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
            applyQuality(g2);

            Color c = base;
            if (!isEnabled())                 c = new Color(176, 190, 206);
            else if (getModel().isPressed())  c = base.darker().darker();
            else if (getModel().isRollover()) c = base.darker();

            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}