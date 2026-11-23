package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

final class LoginPanel extends JPanel {
    private static final Color INK = new Color(245, 246, 255);
    private static final Color MUTED = new Color(178, 187, 218);
    private static final Color LINE = new Color(151, 164, 214, 140);
    private static final Color GREEN = JourneyMapPanel.BOX[2][0];
    private static final Color PURPLE = JourneyMapPanel.BOX[0][0];
    private static final Color GOLD = new Color(255, 205, 96);
    private static final Color SELECT = new Color(255, 64, 160);

    private final JavaQuestFrame frame;
    private final AuthService auth;
    private final CardLayout cards = new CardLayout();
    private final JPanel deck = new JPanel(cards);

    private final JTextField loginId = field();
    private final JPasswordField loginPw = passwordField();
    private final JLabel loginError = errorLabel();

    private final JTextField signupId = field();
    private final JPasswordField signupPw = passwordField();
    private final JPasswordField signupPw2 = passwordField();
    private final JTextField signupNick = field();
    private final JLabel signupError = errorLabel();

    LoginPanel(JavaQuestFrame frame, AuthService auth) {
        this.frame = frame;
        this.auth = auth;
        setLayout(new GridBagLayout());
        setOpaque(true);
        setBackground(new Color(13, 19, 40));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        deck.setOpaque(false);
        deck.setMaximumSize(new Dimension(420, 580));
        deck.add(loginCard(), "login");
        deck.add(signupCard(), "signup");
        content.add(deck);
        add(content);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        CosmosArt.drawWorld(g, this, getWidth(), getHeight(), 0);
        g.setColor(new Color(8, 17, 48, 120));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private JPanel loginCard() {
        GlassCard card = new GlassCard(JourneyMapPanel.BOX[0][1]);
        card.add(tag("WELCOME BACK", GOLD));
        card.add(heading("로그인"));
        card.add(sub("탐험가 아이디로 로그인하고 모험을 이어가세요."));
        card.add(Box.createVerticalStrut(10));
        card.add(labeled("아이디", loginId));
        card.add(labeled("비밀번호", loginPw));
        card.add(loginError);
        card.add(Box.createVerticalStrut(6));
        JButton go = primary("로그인  →", PURPLE);
        go.addActionListener(event -> doLogin());
        card.add(go);
        card.add(Box.createVerticalStrut(12));
        card.add(swap("아직 탐험가가 아니신가요?", "회원가입", () -> cards.show(deck, "signup")));
        loginPw.addActionListener(event -> doLogin());
        return card;
    }

    private JPanel signupCard() {
        GlassCard card = new GlassCard(JourneyMapPanel.BOX[2][1]);
        card.add(tag("NEW EXPLORER", GOLD));
        card.add(heading("회원가입"));
        card.add(sub("새 탐험가 계정을 만들어 진행도를 저장하세요."));
        card.add(Box.createVerticalStrut(10));
        card.add(labeled("아이디 (영문·숫자 4~12자)", signupId));
        card.add(labeled("비밀번호 (4자 이상)", signupPw));
        card.add(labeled("비밀번호 확인", signupPw2));
        card.add(labeled("닉네임 (화면에 표시될 이름)", signupNick));
        card.add(signupError);
        card.add(Box.createVerticalStrut(6));
        JButton go = primary("탐험가 등록하기", GREEN);
        go.addActionListener(event -> doSignup());
        card.add(go);
        card.add(Box.createVerticalStrut(12));
        card.add(swap("이미 계정이 있으신가요?", "로그인", () -> cards.show(deck, "login")));
        return card;
    }

    private void doLogin() {
        AuthService.Account account = auth.login(loginId.getText().trim(), new String(loginPw.getPassword()));
        if (account == null) {
            loginError.setText("아이디 또는 비밀번호가 올바르지 않습니다.");
            return;
        }
        frame.onLogin(new User(account.nickname(), 1));
    }

    private void doSignup() {
        String pw = new String(signupPw.getPassword());
        if (!pw.equals(new String(signupPw2.getPassword()))) {
            signupError.setText("비밀번호가 일치하지 않습니다.");
            return;
        }
        String error = auth.signup(signupId.getText().trim(), pw, signupNick.getText().trim());
        if (error != null) {
            signupError.setText(error);
            return;
        }
        frame.onLogin(new User(signupNick.getText().trim(), 1));
    }

    private JPanel labeled(String text, JComponent input) {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.setBorder(new EmptyBorder(0, 0, 12, 0));
        JLabel label = Theme.label(text, 12, new Color(222, 228, 250));
        label.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(label);
        box.add(Box.createVerticalStrut(5));
        box.add(input);
        return box;
    }

    private static JTextField field() {
        JTextField f = new JTextField();
        styleField(f);
        return f;
    }

    private static JPasswordField passwordField() {
        JPasswordField f = new JPasswordField();
        styleField(f);
        return f;
    }

    private static Border ring(Color color) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2, true), new EmptyBorder(0, 12, 0, 12));
    }

    private static void styleField(JTextField f) {
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        f.setPreferredSize(new Dimension(340, 44));
        f.setFont(new Font("Malgun Gothic", Font.PLAIN, 14));
        f.setForeground(Color.WHITE);
        f.setCaretColor(Color.WHITE);
        f.setSelectionColor(new Color(101, 81, 216));
        f.setSelectedTextColor(Color.WHITE);
        f.setBackground(new Color(14, 20, 56));
        f.setBorder(ring(LINE));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.setBorder(ring(SELECT)); }
            @Override public void focusLost(FocusEvent e) { f.setBorder(ring(LINE)); }
        });
    }

    private JButton primary(String text, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth() - 1, h = getHeight() - 7;
                int top = getModel().isPressed() ? 5 : 0;
                g.setColor(color.darker());
                g.fillRoundRect(0, 6, w, h, 26, 26);
                g.setColor(color);
                g.fillRoundRect(0, top, w, h, 26, 26);
                g.setStroke(new BasicStroke(3f));
                g.setColor(Color.WHITE);
                g.drawRoundRect(1, top + 1, w - 2, h - 2, 24, 24);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(13, 16, 19, 16));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return button;
    }

    private JComponent swap(String prompt, String action, Runnable onClick) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        row.add(Theme.label(prompt, 12, MUTED));
        JButton link = new JButton(action);
        link.setUI(new BasicButtonUI());
        link.setOpaque(false);
        link.setContentAreaFilled(false);
        link.setBorderPainted(false);
        link.setFocusPainted(false);
        link.setForeground(GOLD);
        link.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
        link.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        link.addActionListener(event -> onClick.run());
        row.add(link);
        return row;
    }

    private JLabel tag(String text, Color color) {
        JLabel label = Theme.label(text, 12, color);
        label.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel heading(String text) {
        JLabel label = Theme.label(text, 22, INK);
        label.setFont(new Font("Malgun Gothic", Font.BOLD, 22));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(4, 0, 2, 0));
        return label;
    }

    private JLabel sub(String text) {
        JLabel label = Theme.label(text, 13, MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel errorLabel() {
        JLabel label = Theme.label(" ", 12, new Color(255, 145, 158));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(4, 0, 0, 0));
        return label;
    }

    private static final class GlassCard extends JPanel {
        private final Color shade;

        GlassCard(Color shade) {
            this.shade = shade;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(26, 28, 34, 28));
            setMaximumSize(new Dimension(420, 580));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 9;
            g.setColor(shade);
            g.fillRoundRect(0, 8, w, h, 34, 34);
            g.setColor(new Color(22, 27, 72, 238));
            g.fillRoundRect(0, 0, w, h, 34, 34);
            g.setStroke(new BasicStroke(4f));
            g.setColor(Color.WHITE);
            g.drawRoundRect(2, 2, w - 4, h - 4, 31, 31);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
