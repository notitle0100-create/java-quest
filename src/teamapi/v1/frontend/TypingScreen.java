package teamapi.v1.frontend;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 4단계 - 손코딩 문제 해결 (최종 단계)
 *  - 조건에 맞는 코드를 직접 작성
 *  - 작성한 코드를 실제로 컴파일/실행해서 출력값을 검사 (JDK 필요)
 *  - 오답 또는 조건 미충족 시 체력 감소, 체력이 0이 되면 게임 오버
 */
public class TypingScreen extends JPanel {

    // ===== 색상 =====
    private static final Color NAVY         = new Color(30, 64, 124);
    private static final Color GREEN        = new Color(67, 143, 97);
    private static final Color BLUE_LIGHT   = new Color(224, 237, 251);
    private static final Color BG           = new Color(247, 250, 254);
    private static final Color TEXT         = new Color(40, 56, 84);
    private static final Color MUTED        = new Color(120, 135, 155);
    private static final Color LINE         = new Color(190, 214, 238);
    private static final Color YELLOW       = new Color(253, 240, 205);
    private static final Color ORANGE       = new Color(232, 146, 112);
    private static final Color ORANGE_LIGHT = new Color(252, 228, 216);
    private static final Color RED          = new Color(214, 80, 72);
    private static final Color CODE_BG      = new Color(24, 43, 74);
    private static final Color CODE_GOOD    = new Color(130, 224, 160);
    private static final Color WHITE        = Color.WHITE;

    // ===== 크기 / 게임 설정 =====
    private static final int HEADER_HEIGHT = 70;
    private static final int BODY_HEIGHT   = 470;
    private static final int HP_MAX        = 3;
    private static final int RUN_TIMEOUT_SEC = 3;
    private static final String MASCOT_PATH = "/images/mascot.png";

    private static final String FONT_FAMILY = pickFont(
        "Malgun Gothic", "Apple SD Gothic Neo", "Noto Sans CJK KR", "Dialog"
    );

    // =====================================================
    // 문제 데이터
    //   template : 사용자가 쓴 코드가 /*CODE*/ 자리에 들어가서 실행된다
    //   expected : 기대 출력
    // =====================================================
    private static final String MAIN_TEMPLATE =
        "public class Main {\n"
      + "    public static void main(String[] args) {\n"
      + "/*CODE*/\n"
      + "    }\n"
      + "}\n";

    private static final String ARRAY_TEMPLATE =
        "public class Main {\n"
      + "    public static void main(String[] args) {\n"
      + "        int[] nums = {3, 8, 12, 5, 6, 9, 4};\n"
      + "/*CODE*/\n"
      + "    }\n"
      + "}\n";

    private static final String MAX_TEMPLATE =
        "public class Main {\n"
      + "/*CODE*/\n"
      + "\n"
      + "    public static void main(String[] args) {\n"
      + "        System.out.println(max(7, 12));\n"
      + "        System.out.println(max(20, 5));\n"
      + "    }\n"
      + "}\n";

    private static final String FACTORIAL_TEMPLATE =
        "public class Main {\n"
      + "/*CODE*/\n"
      + "\n"
      + "    public static void main(String[] args) {\n"
      + "        System.out.println(factorial(5));\n"
      + "        System.out.println(factorial(3));\n"
      + "    }\n"
      + "}\n";

    private static final class Condition {
        final String text;
        final Predicate<String> check;

        Condition(String text, Predicate<String> check) {
            this.text = text;
            this.check = check;
        }
    }

    private static final class Problem {
        final String title;
        final String statement;
        final String where;
        final String template;
        final String expected;
        final Condition[] conditions;      // 최대 3개

        Problem(String title, String statement, String where,
                String template, String expected, Condition... conditions) {
            this.title = title;
            this.statement = statement;
            this.where = where;
            this.template = template;
            this.expected = expected;
            this.conditions = conditions;
        }
    }

    /** 정규식이 코드에서 발견되면 조건 충족 */
    private static Condition has(String text, String regex) {
        Pattern pattern = Pattern.compile(regex, Pattern.DOTALL);
        return new Condition(text, code -> pattern.matcher(code).find());
    }

    /** 정규식이 코드에서 n번 이상 발견되면 조건 충족 */
    private static Condition countAtLeast(String text, String regex, int n) {
        Pattern pattern = Pattern.compile(regex);
        return new Condition(text, code -> {
            Matcher m = pattern.matcher(code);
            int count = 0;
            while (m.find()) count++;
            return count >= n;
        });
    }

    private static final String PRINTLN = "System\\s*\\.\\s*out\\s*\\.\\s*print(ln)?\\s*\\(";

    // 난이도 순서: 반복문 -> 반복문+출력형식 -> 메소드 -> 배열+조건 -> 재귀
    private static final Problem[] PROBLEMS = {

        new Problem(
            "1 ~ 10 합계 구하기",
            "for 문으로 1부터 10까지의 합을 구해서 출력하세요.",
            "main 메소드 안에 들어갈 코드를 작성하세요.",
            MAIN_TEMPLATE,
            "55",
            has("for 문을 사용할 것", "\\bfor\\s*\\("),
            has("변수에 값을 누적할 것", "\\w+\\s*\\+=|\\w+\\s*=\\s*\\w+\\s*\\+"),
            has("System.out.println 으로 출력할 것", PRINTLN)
        ),

        new Problem(
            "3단 출력하기",
            "for 문으로 3단을 1부터 3까지 \"3 x 1 = 3\" 형식으로 출력하세요.",
            "main 메소드 안에 들어갈 코드를 작성하세요.",
            MAIN_TEMPLATE,
            "3 x 1 = 3\n3 x 2 = 6\n3 x 3 = 9",
            has("for 문을 사용할 것", "\\bfor\\s*\\("),
            has("곱셈 연산자(*)를 사용할 것", "\\*"),
            has("System.out.println 으로 출력할 것", PRINTLN)
        ),

        new Problem(
            "큰 수 찾기 메소드",
            "두 정수 중 큰 값을 반환하는 메소드 max 를 작성하세요.\n"
                + "(채점할 때 max(7, 12) 와 max(20, 5) 를 호출해서 출력해요.)",
            "클래스 안에 들어갈 메소드만 작성하세요. main 은 이미 있어요.",
            MAX_TEMPLATE,
            "12\n20",
            has("static int max(int, int) 형태로 선언할 것",
                "static\\s+int\\s+max\\s*\\(\\s*int\\s+\\w+\\s*,\\s*int\\s+\\w+\\s*\\)"),
            has("return 으로 값을 반환할 것", "\\breturn\\b"),
            has("if 문 또는 삼항 연산자로 비교할 것", "\\bif\\s*\\(|\\?.*:")
        ),

        new Problem(
            "짝수 개수 세기",
            "배열 nums 에 들어 있는 짝수의 개수를 세어 출력하세요.\n"
                + "(이미 선언됨: int[] nums = {3, 8, 12, 5, 6, 9, 4};)",
            "nums 선언 아래, main 메소드 안에 들어갈 코드를 작성하세요.",
            ARRAY_TEMPLATE,
            "4",
            has("반복문을 사용할 것", "\\bfor\\s*\\(|\\bwhile\\s*\\("),
            has("나머지 연산자(%)로 짝수를 판별할 것", "%"),
            has("if 문으로 조건을 검사할 것", "\\bif\\s*\\(")
        ),

        new Problem(
            "팩토리얼 (재귀)",
            "재귀 호출로 n! 을 계산하는 메소드 factorial 을 작성하세요.\n"
                + "(채점할 때 factorial(5) 와 factorial(3) 을 호출해서 출력해요.)",
            "클래스 안에 들어갈 메소드만 작성하세요. main 은 이미 있어요.",
            FACTORIAL_TEMPLATE,
            "120\n6",
            has("static int factorial(int) 형태로 선언할 것",
                "static\\s+int\\s+factorial\\s*\\(\\s*int\\s+\\w+\\s*\\)"),
            countAtLeast("자기 자신을 다시 호출할 것 (재귀)", "factorial\\s*\\(", 2),
            has("재귀를 멈추는 종료 조건이 있을 것", "\\bif\\s*\\(|\\?.*:")
        )
    };

    // ===== 화면 이동 =====
    private final Navigator nav;

    // ===== 게임 상태 =====
    private enum Phase { PLAYING, JUDGING, SOLVED, OVER, CLEARED }

    private Phase phase = Phase.PLAYING;
    private int index = 0;
    private int hp = HP_MAX;
    private int score = 0;
    private int bestScore = 0;
    private int streak = 0;
    private int wrongOnProblem = 0;

    // ===== 갱신이 필요한 컴포넌트 =====
    private final JTextArea input = new JTextArea();
    private final JLabel[] conditionLabels = new JLabel[3];

    private final JLabel scoreLabel     = label("0", 24, Font.BOLD, NAVY);
    private final JLabel progressLabel  = label("", 24, Font.BOLD, NAVY);
    private final JLabel titleLabel     = label("", 22, Font.BOLD, NAVY);
    private final JLabel statementLabel = label(" ", 15, Font.PLAIN, TEXT);
    private final JLabel expectedLabel  = label(" ", 16, Font.BOLD, CODE_GOOD);
    private final JLabel whereLabel     = label(" ", 15, Font.BOLD, MUTED);
    private final JLabel hpLabel        = label("", 20, Font.BOLD, RED);
    private final JLabel streakLabel    = label("", 14, Font.BOLD, TEXT);
    private final JLabel bestLabel      = label("", 14, Font.BOLD, ORANGE);
    private final JLabel verdictLabel   = label(" ", 16, Font.BOLD, GREEN);
    private final JLabel detailLabel    = label(" ", 14, Font.PLAIN, TEXT);
    private final HpBar hpBar           = new HpBar();
    private final RoundedButton submitButton = new RoundedButton("제출하기", GREEN, 14);

    public TypingScreen(Navigator nav) {
        this.nav = nav;

        setLayout(new BorderLayout());
        setBackground(BG);

        add(createHeader(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);

        setupInput();
        submitButton.setEnabled(false);
        refreshLabels();

        // 이 화면이 보일 때 새 게임 시작
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                startSession();
            }
        });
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

        JLabel page = label("손코딩 문제 해결", 20, Font.BOLD, NAVY);

        JPanel modeWrap = new JPanel(new GridBagLayout());
        modeWrap.setOpaque(false);
        modeWrap.setBorder(new EmptyBorder(0, 0, 0, 40));
        modeWrap.add(createBadge("4단계 · 최종 단계", ORANGE_LIGHT, ORANGE, 14));

        header.add(logo, BorderLayout.WEST);
        header.add(page, BorderLayout.CENTER);
        header.add(modeWrap, BorderLayout.EAST);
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
        content.add(createBody(), BorderLayout.CENTER);
        content.add(createBottom(), BorderLayout.SOUTH);
        return content;
    }

    private JPanel createTitle() {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(0, 0, 28, 0));

        box.add(label("조건에 맞는 코드를 직접 작성하세요!", 34, Font.BOLD, NAVY));
        box.add(Box.createVerticalStrut(8));
        box.add(label("출력값이 정확해야 통과! 오답이거나 조건을 어기면 체력이 1 줄어요.  (Tab = 공백 4칸, Ctrl+Enter = 제출)",
                16, Font.PLAIN, MUTED));
        return box;
    }

    /** 왼쪽 문제 카드 | 가운데 체력 | 오른쪽 코드 입력 카드 */
    private JPanel createBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        JPanel left = createProblemCard();
        left.setPreferredSize(new Dimension(100, BODY_HEIGHT));
        gbc.gridx = 0;
        gbc.weightx = 1;
        body.add(left, gbc);

        JPanel middle = createHpPanel();
        middle.setPreferredSize(new Dimension(150, BODY_HEIGHT));
        gbc.gridx = 1;
        gbc.weightx = 0;
        body.add(middle, gbc);

        JPanel right = createEditorCard();
        right.setPreferredSize(new Dimension(100, BODY_HEIGHT));
        gbc.gridx = 2;
        gbc.weightx = 1;
        body.add(right, gbc);

        return body;
    }

    // ----- 왼쪽: 문제 / 조건 / 기대 출력 -----
    private JPanel createProblemCard() {
        RoundedPanel card = new RoundedPanel(WHITE, LINE, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 28, 22, 28));

        card.add(createInfoRow(createBadge("나", BLUE_LIGHT, NAVY, 14), scoreLabel));
        card.add(Box.createVerticalStrut(16));
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(statementLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(label("조건", 15, Font.BOLD, MUTED));
        card.add(Box.createVerticalStrut(6));

        for (int i = 0; i < conditionLabels.length; i++) {
            conditionLabels[i] = label(" ", 15, Font.BOLD, TEXT);
            card.add(conditionLabels[i]);
            card.add(Box.createVerticalStrut(4));
        }

        card.add(Box.createVerticalStrut(10));
        card.add(label("기대 출력", 15, Font.BOLD, MUTED));
        card.add(Box.createVerticalStrut(6));

        RoundedPanel expectedBox = new RoundedPanel(CODE_BG, null, 14);
        expectedBox.setLayout(new BorderLayout());
        expectedBox.setBorder(new EmptyBorder(12, 18, 12, 18));
        expectedBox.setAlignmentX(LEFT_ALIGNMENT);
        expectedBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        expectedLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
        expectedBox.add(expectedLabel);

        card.add(expectedBox);
        card.add(Box.createVerticalGlue());
        return card;
    }

    // ----- 가운데: 체력 -----
    private JPanel createHpPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(60, 0, 40, 0));

        JLabel title = label("HP", 13, Font.BOLD, RED);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        hpLabel.setHorizontalAlignment(SwingConstants.CENTER);

        panel.add(title, BorderLayout.NORTH);
        panel.add(hpBar, BorderLayout.CENTER);
        panel.add(hpLabel, BorderLayout.SOUTH);
        return panel;
    }

    // ----- 오른쪽: 코드 입력 / 채점 결과 -----
    private JPanel createEditorCard() {
        RoundedPanel card = new RoundedPanel(WHITE, LINE, 20);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(24, 28, 22, 28));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(createInfoRow(createBadge("내 코드", ORANGE_LIGHT, ORANGE, 14), progressLabel));
        top.add(Box.createVerticalStrut(14));
        top.add(whereLabel);

        // 입력창 (둥근 박스 안에 투명 텍스트 영역)
        RoundedPanel inputBox = new RoundedPanel(new Color(250, 252, 255), LINE, 16);
        inputBox.setLayout(new BorderLayout());
        inputBox.setBorder(new EmptyBorder(12, 16, 12, 16));

        JScrollPane scroll = new JScrollPane(input);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        inputBox.add(scroll, BorderLayout.CENTER);

        // 채점 결과
        RoundedPanel resultBox = new RoundedPanel(new Color(250, 252, 255), LINE, 14);
        resultBox.setLayout(new BoxLayout(resultBox, BoxLayout.Y_AXIS));
        resultBox.setBorder(new EmptyBorder(12, 18, 12, 18));
        resultBox.setPreferredSize(new Dimension(0, 112));
        resultBox.add(verdictLabel);
        resultBox.add(Box.createVerticalStrut(4));
        resultBox.add(detailLabel);

        card.add(top, BorderLayout.NORTH);
        card.add(inputBox, BorderLayout.CENTER);
        card.add(resultBox, BorderLayout.SOUTH);
        return card;
    }

    // ----- 하단: 버튼 / 연속 성공 / 최고 기록 / 게임 선택 / 마스코트 -----
    private JPanel createBottom() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(24, 0, 0, 0));

        submitButton.setFont(font(Font.BOLD, 20));
        submitButton.setForeground(WHITE);
        submitButton.setPreferredSize(new Dimension(220, 56));
        submitButton.addActionListener(e -> onSubmit());

        RoundedPanel streakBadge = new RoundedPanel(YELLOW, null, 12);
        streakBadge.setLayout(new BorderLayout());
        streakBadge.setBorder(new EmptyBorder(10, 22, 10, 22));
        streakBadge.add(streakLabel);

        RoundedPanel bestBadge = new RoundedPanel(ORANGE_LIGHT, null, 12);
        bestBadge.setLayout(new BorderLayout());
        bestBadge.setBorder(new EmptyBorder(10, 22, 10, 22));
        bestBadge.add(bestLabel);

        RoundedButton selectButton = new RoundedButton("게임 선택", BLUE_LIGHT, 14);
        selectButton.setFont(font(Font.BOLD, 16));
        selectButton.setForeground(NAVY);
        selectButton.setPreferredSize(new Dimension(130, 56));
        selectButton.addActionListener(e -> nav.goTo(Navigator.GAME_SELECT));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        actions.setOpaque(false);
        actions.add(submitButton);
        actions.add(streakBadge);
        actions.add(bestBadge);
        actions.add(selectButton);

        bottom.add(actions, BorderLayout.WEST);

        JLabel mascot = createMascot(110);
        if (mascot != null) {
            bottom.add(mascot, BorderLayout.EAST);
        }
        return bottom;
    }

    // =====================================================
    // 입력창 설정
    // =====================================================
    private void setupInput() {
        input.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        input.setForeground(TEXT);
        input.setCaretColor(NAVY);
        input.setOpaque(false);
        input.setLineWrap(false);
        input.setTabSize(4);

        // Tab -> 공백 4칸
        input.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "tab4");
        input.getActionMap().put("tab4", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                input.replaceSelection("    ");
            }
        });

        // Enter -> 이전 줄의 들여쓰기 유지 ( { 로 끝나면 4칸 더)
        input.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "smartEnter");
        input.getActionMap().put("smartEnter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int pos = input.getCaretPosition();
                    int line = input.getLineOfOffset(pos);
                    int start = input.getLineStartOffset(line);
                    String before = input.getText(start, pos - start);

                    StringBuilder indent = new StringBuilder();
                    for (char c : before.toCharArray()) {
                        if (c == ' ') indent.append(' ');
                        else break;
                    }
                    if (before.trim().endsWith("{")) {
                        indent.append("    ");
                    }
                    input.replaceSelection("\n" + indent);
                } catch (BadLocationException ex) {
                    input.replaceSelection("\n");
                }
            }
        });

        // Ctrl+Enter / Cmd+Enter -> 제출
        Action submit = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onSubmit();
            }
        };
        input.getInputMap().put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "submit");
        input.getInputMap().put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.META_DOWN_MASK), "submit");
        input.getActionMap().put("submit", submit);

        input.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { onTyped(); }
            @Override public void removeUpdate(DocumentEvent e)  { onTyped(); }
            @Override public void changedUpdate(DocumentEvent e) { onTyped(); }
        });
    }

    private void onTyped() {
        if (phase == Phase.PLAYING) {
            submitButton.setEnabled(!input.getText().trim().isEmpty());
        }
    }

    // =====================================================
    // 게임 로직
    // =====================================================
    private Problem current() {
        return PROBLEMS[index];
    }

    private void startSession() {
        index = 0;
        hp = HP_MAX;
        score = 0;
        streak = 0;
        loadProblem();
    }

    private void loadProblem() {
        Problem p = current();

        phase = Phase.PLAYING;
        wrongOnProblem = 0;

        titleLabel.setText(p.title);
        statementLabel.setText(html(p.statement, 500));
        whereLabel.setText(p.where);
        progressLabel.setText((index + 1) + " / " + PROBLEMS.length);

        for (int i = 0; i < conditionLabels.length; i++) {
            if (i < p.conditions.length) {
                conditionLabels[i].setForeground(TEXT);
                conditionLabels[i].setText("○ " + p.conditions[i].text);
            } else {
                conditionLabels[i].setText(" ");
            }
        }

        // 기대 출력 (줄바꿈 -> <br>)
        expectedLabel.setText("<html>" + escape(p.expected).replace("\n", "<br>") + "</html>");

        verdictLabel.setText(" ");
        detailLabel.setText(" ");

        input.setText("");
        input.setEditable(true);

        submitButton.setText("제출하기");
        submitButton.setEnabled(false);

        refreshLabels();
        SwingUtilities.invokeLater(input::requestFocusInWindow);
    }

    private void onSubmit() {
        switch (phase) {
            case PLAYING:
                if (submitButton.isEnabled()) judge();
                break;
            case SOLVED:
                index++;
                loadProblem();
                break;
            case OVER:
            case CLEARED:
                startSession();     // "다시 도전" / "다시 하기"
                break;
            default:
                break;              // JUDGING 중에는 무시
        }
    }

    /** 조건 검사(즉시) + 컴파일/실행(백그라운드) 후 결과 처리 */
    private void judge() {
        String code = input.getText();
        if (code.trim().isEmpty()) return;

        phase = Phase.JUDGING;
        input.setEditable(false);
        submitButton.setEnabled(false);
        submitButton.setText("채점 중...");
        verdictLabel.setForeground(MUTED);
        verdictLabel.setText("채점 중...");
        detailLabel.setText(" ");

        Problem p = current();

        // 1) 조건 검사
        String stripped = stripComments(code);
        boolean[] condOk = new boolean[p.conditions.length];
        for (int i = 0; i < condOk.length; i++) {
            condOk[i] = p.conditions[i].check.test(stripped);
        }

        // 2) 실제 실행 (UI 가 멈추지 않도록 백그라운드에서)
        String source = p.template.replace("/*CODE*/", code);

        new SwingWorker<RunResult, Void>() {
            @Override
            protected RunResult doInBackground() {
                return runJava(source);
            }

            @Override
            protected void done() {
                RunResult result;
                try {
                    result = get();
                } catch (Exception ex) {
                    result = RunResult.compileError("채점 중 오류가 발생했어요.");
                }
                onJudged(condOk, result);
            }
        }.execute();
    }

    private void onJudged(boolean[] condOk, RunResult r) {
        Problem p = current();

        // 조건 결과 표시
        boolean allCondOk = true;
        for (int i = 0; i < condOk.length; i++) {
            if (!condOk[i]) allCondOk = false;
            conditionLabels[i].setForeground(condOk[i] ? GREEN : RED);
            conditionLabels[i].setText("● " + p.conditions[i].text
                    + (condOk[i] ? "  (통과)" : "  (미충족)"));
        }

        // 출력 결과 판정
        boolean outputOk;
        if (!r.available) {
            outputOk = true;       // 실행 환경이 없으면 조건만 검사
        } else {
            outputOk = r.compiled && !r.timedOut && r.exitCode == 0
                    && normalize(r.output).equals(normalize(p.expected));
        }

        boolean success = allCondOk && outputOk;

        // 상세 메시지
        List<String> notes = new ArrayList<>();
        if (!r.available) {
            notes.add("JDK 를 찾지 못해 출력 검사는 건너뛰고 조건만 검사했어요.");
        } else if (!r.compiled) {
            notes.add("컴파일 오류 · " + r.message);
        } else if (r.timedOut) {
            notes.add("실행 시간이 " + RUN_TIMEOUT_SEC + "초를 넘었어요. 무한 반복이 아닌지 확인하세요.");
        } else if (r.exitCode != 0) {
            notes.add("실행 중 오류가 발생했어요 · " + firstLine(r.output));
        } else if (!outputOk) {
            String mine = normalize(r.output);
            notes.add("출력이 달라요.  내 출력: " + (mine.isEmpty() ? "(없음)" : shorten(mine)));
        } else {
            notes.add("출력이 기대 출력과 정확히 같아요.");
        }
        if (!allCondOk) {
            notes.add("충족하지 못한 조건이 있어요. 왼쪽 조건 목록을 확인하세요.");
        }
        detailLabel.setText(html(String.join("\n", notes), 440));

        if (success) {
            int gained = Math.max(100, 300 - 100 * wrongOnProblem);   // 틀린 횟수만큼 감점
            score += gained;
            streak++;
            bestScore = Math.max(bestScore, score);

            boolean last = index == PROBLEMS.length - 1;
            verdictLabel.setForeground(GREEN);
            if (last) {
                phase = Phase.CLEARED;
                verdictLabel.setText("최종 단계 클리어!  +" + gained + "점");
                submitButton.setText("다시 하기");
            } else {
                phase = Phase.SOLVED;
                verdictLabel.setText("통과!  +" + gained + "점");
                submitButton.setText("다음 문제");
            }
            submitButton.setEnabled(true);

        } else {
            hp--;
            wrongOnProblem++;
            streak = 0;
            bestScore = Math.max(bestScore, score);

            verdictLabel.setForeground(RED);
            if (hp <= 0) {
                phase = Phase.OVER;
                verdictLabel.setText("체력 소진  ·  게임 오버");
                submitButton.setText("다시 도전");
                submitButton.setEnabled(true);
            } else {
                phase = Phase.PLAYING;
                verdictLabel.setText("실패  ·  체력 -1  (남은 체력 " + hp + ")");
                input.setEditable(true);
                submitButton.setText("제출하기");
                submitButton.setEnabled(!input.getText().trim().isEmpty());
                SwingUtilities.invokeLater(input::requestFocusInWindow);
            }
        }

        refreshLabels();
    }

    private void refreshLabels() {
        scoreLabel.setText(String.valueOf(score));
        streakLabel.setText("연속 성공 ×" + streak);
        bestLabel.setText("최고 기록 " + bestScore);
        hpLabel.setText(hp + " / " + HP_MAX);
        hpBar.setHp(hp);
    }

    // =====================================================
    // 코드 실행 (JDK 의 컴파일러를 사용)
    // =====================================================
    private static final class RunResult {
        final boolean available;    // 컴파일러(JDK)를 쓸 수 있는가
        final boolean compiled;
        final boolean timedOut;
        final int exitCode;
        final String output;
        final String message;

        private RunResult(boolean available, boolean compiled, boolean timedOut,
                          int exitCode, String output, String message) {
            this.available = available;
            this.compiled = compiled;
            this.timedOut = timedOut;
            this.exitCode = exitCode;
            this.output = output;
            this.message = message;
        }

        static RunResult unavailable()           { return new RunResult(false, false, false, 0, "", ""); }
        static RunResult compileError(String m)  { return new RunResult(true, false, false, 0, "", m); }
        static RunResult timeout()               { return new RunResult(true, true, true, 0, "", ""); }
        static RunResult done(String out, int c) { return new RunResult(true, true, false, c, out, ""); }
    }

    private static RunResult runJava(String source) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return RunResult.unavailable();      // JRE 만 설치된 경우
        }

        Path dir = null;
        try {
            dir = Files.createTempDirectory("javaquest");
            Path file = dir.resolve("Main.java");
            Files.write(file, source.getBytes(StandardCharsets.UTF_8));

            // 컴파일
            ByteArrayOutputStream err = new ByteArrayOutputStream();
            int rc = compiler.run(null, null, err, "-encoding", "UTF-8", file.toString());
            if (rc != 0) {
                return RunResult.compileError(firstError(new String(err.toByteArray(), StandardCharsets.UTF_8)));
            }

            // 실행 (제한 시간 안에 끝나지 않으면 강제 종료)
            String javaBin = System.getProperty("java.home")
                    + File.separator + "bin" + File.separator + "java";
            Process process = new ProcessBuilder(
                    javaBin, "-Dfile.encoding=UTF-8", "-cp", dir.toString(), "Main")
                    .redirectErrorStream(true)
                    .start();

            if (!process.waitFor(RUN_TIMEOUT_SEC, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return RunResult.timeout();
            }

            String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return RunResult.done(out, process.exitValue());

        } catch (Exception e) {
            return RunResult.compileError("채점 환경 오류: " + e.getMessage());
        } finally {
            cleanup(dir);
        }
    }

    private static void cleanup(Path dir) {
        if (dir == null) return;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path f : stream) {
                Files.deleteIfExists(f);
            }
        } catch (IOException ignored) {
        }
        try {
            Files.deleteIfExists(dir);
        } catch (IOException ignored) {
        }
    }

    private static String firstError(String javacOutput) {
        for (String line : javacOutput.split("\\r?\\n")) {
            int i = line.indexOf("error:");
            if (i >= 0) return line.substring(i + 6).trim();
        }
        return "문법 오류가 있어요.";
    }

    // =====================================================
    // 문자열 헬퍼
    // =====================================================
    private static String stripComments(String code) {
        return code.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//.*", "");
    }

    private static String normalize(String s) {
        return s.replace("\r", "").replaceAll("[ \\t]+\\n", "\n").trim();
    }

    private static String firstLine(String s) {
        String[] lines = s.replace("\r", "").split("\n");
        return lines.length == 0 ? "" : shorten(lines[0].trim());
    }

    private static String shorten(String s) {
        String oneLine = s.replace("\n", "  /  ");
        return oneLine.length() > 90 ? oneLine.substring(0, 90) + "..." : oneLine;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** 긴 문장을 자동 줄바꿈하기 위한 HTML 변환 */
    private static String html(String text, int width) {
        return "<html><body style='width:" + width + "px'>"
                + escape(text).replace("\n", "<br>")
                + "</body></html>";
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

    /** [배지]  값  한 줄 */
    private static JPanel createInfoRow(JComponent badge, JLabel value) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(badge);
        row.add(value);
        return row;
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

    /** 세로 체력 바 (칸 단위, 남은 체력은 빨간색) */
    private static class HpBar extends JComponent {
        private static final int BAR_WIDTH = 74;
        private static final int GAP = 10;
        private int hp = HP_MAX;

        void setHp(int hp) {
            this.hp = Math.max(0, Math.min(HP_MAX, hp));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            applyQuality(g2);

            int x = (getWidth() - BAR_WIDTH) / 2;
            int segH = (getHeight() - GAP * (HP_MAX - 1)) / HP_MAX;

            // 아래 칸부터 채운다
            for (int k = 0; k < HP_MAX; k++) {
                int y = getHeight() - (k + 1) * segH - k * GAP;
                g2.setColor(k < hp ? RED : new Color(190, 214, 238));
                g2.fillRoundRect(x, y, BAR_WIDTH, segH, 20, 20);
            }
            g2.dispose();
        }
    }
}