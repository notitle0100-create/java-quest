package kr.ac.kyonggi.javaquest;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** 앱 시작 화면: 로그인/회원가입. 성공하면 frame.onLogin으로 홈에 진입한다. */
final class LoginPanel extends JPanel {
    private static final Color INK = new Color(29, 38, 53);
    private static final Color MUTED = new Color(104, 120, 143);
    private static final Color LINE = new Color(226, 231, 240);
    private static final Color GREEN = new Color(39, 170, 105);

    private final JavaQuestFrame frame;
    private final AuthService auth;
    private final BufferedImage background = safeLoad("space-background.png");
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
        setOpaque(false);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(brand());
        content.add(Box.createVerticalStrut(20));

        deck.setOpaque(false);
        deck.setMaximumSize(new Dimension(420, 560));
        deck.add(loginCard(), "login");
        deck.add(signupCard(), "signup");
        content.add(deck);
        add(content);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        if (background != null) {
            double scale = Math.max(getWidth() / (double) background.getWidth(),
                    getHeight() / (double) background.getHeight());
            int dw = (int) (background.getWidth() * scale);
            int dh = (int) (background.getHeight() * scale);
            g.drawImage(background, (getWidth() - dw) / 2, (getHeight() - dh) / 2, dw, dh, null);
        } else {
            g.setColor(new Color(16, 22, 50));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        g.setPaint(new GradientPaint(0, 0, new Color(8, 17, 48, 150),
                0, getHeight(), new Color(22, 16, 56, 180)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private JPanel brand() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel mark = new JLabel("JQ", SwingConstants.CENTER);
        mark.setPreferredSize(new Dimension(52, 52));
        mark.setOpaque(true);
        mark.setBackground(Theme.PURPLE);
        mark.setForeground(Color.WHITE);
        mark.setFont(new Font("Malgun Gothic", Font.BOLD, 22));
        mark.setBorder(BorderFactory.createLineBorder(new Color(74, 63, 175)));
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel name = Theme.label("JAVA QUEST", 19, Color.WHITE);
        name.setFont(new Font("Malgun Gothic", Font.BOLD, 19));
        JLabel tag = Theme.label("GIRYONG WORLD", 9, new Color(170, 182, 216));
        tag.setFont(new Font("Malgun Gothic", Font.BOLD, 9));
        words.add(name);
        words.add(tag);
        row.add(mark);
        row.add(words);
        return row;
    }

    private JPanel loginCard() {
        GlassCard card = new GlassCard();
        card.add(tag("WELCOME BACK", Theme.PURPLE));
        card.add(heading("로그인"));
        card.add(sub("탐험가 아이디로 로그인하고 모험을 이어가세요."));
        card.add(Box.createVerticalStrut(10));
        card.add(labeled("아이디", loginId));
        card.add(labeled("비밀번호", loginPw));
        card.add(loginError);
        card.add(Box.createVerticalStrut(6));
        JButton go = primary("로그인  →", Theme.PURPLE);
        go.addActionListener(event -> doLogin());
        card.add(go);
        card.add(Box.createVerticalStrut(12));
        card.add(swap("아직 탐험가가 아니신가요?", "회원가입", () -> cards.show(deck, "signup")));
        loginPw.addActionListener(event -> doLogin());
        return card;
    }

    private JPanel signupCard() {
        GlassCard card = new GlassCard();
        card.add(tag("NEW EXPLORER", GREEN));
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

    // ---- 작은 UI 헬퍼 ----
    private JPanel labeled(String text, JComponent input) {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.setBorder(new EmptyBorder(0, 0, 12, 0));
        JLabel label = Theme.label(text, 12, new Color(71, 83, 108));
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

    private static void styleField(JTextField f) {
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        f.setPreferredSize(new Dimension(340, 44));
        f.setFont(new Font("Malgun Gothic", Font.PLAIN, 14));
        f.setForeground(INK);
        f.setBackground(Color.WHITE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(0, 12, 0, 12)));
    }

    private JButton primary(String text, Color color) {
        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(13, 16, 13, 16));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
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
        link.setForeground(Theme.PURPLE);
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
        JLabel label = Theme.label(" ", 12, new Color(220, 70, 70));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(4, 0, 0, 0));
        return label;
    }

    private static BufferedImage safeLoad(String name) {
        try {
            return Images.load(name);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /** 반투명한 밝은 글래스 카드. */
    private static final class GlassCard extends JPanel {
        GlassCard() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(26, 28, 24, 28));
            setMaximumSize(new Dimension(420, 560));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(244, 248, 255, 245));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.setColor(new Color(255, 255, 255, 200));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
