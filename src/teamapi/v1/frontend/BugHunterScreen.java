package teamapi.v1.frontend;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

/** 2단계 - 코드 오류 찾기 및 수정 (오류 수정 / 빈칸 채우기 / OX 퀴즈) */
public class BugHunterScreen extends JPanel {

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
    private static final Color RED          = new Color(214, 80, 72);
    private static final Color CODE_BG      = new Color(24, 43, 74);
    private static final Color CODE_TEXT    = new Color(240, 244, 250);
    private static final Color CODE_YELLOW  = new Color(255, 208, 90);
    private static final Color CODE_MUTED   = new Color(120, 140, 175);
    private static final Color WHITE        = Color.WHITE;

    // ===== 크기 / 게임 설정 =====
    private static final int HEADER_HEIGHT = 70;
    private static final int BODY_HEIGHT   = 440;
    private static final int TOTAL_MS      = 20_000;   // 문제당 제한 시간
    private static final int MAX_OPTIONS   = 3;
    private static final String MASCOT_PATH = "/images/mascot.png";

    private static final String FONT_FAMILY = pickFont(
        "Malgun Gothic", "Apple SD Gothic Neo", "Noto Sans CJK KR", "Dialog"
    );

    // =====================================================
    // 문제 데이터  (코드는 6줄 이하로 작성하세요)
    // =====================================================
    private enum Type {
        FIND_FIX("오류 찾기 · 수정"),
        FILL_BLANK("빈칸 채우기"),
        OX("OX 퀴즈");

        final String label;

        Type(String label) {
            this.label = label;
        }
    }

    private static final class Problem {
        final Type type;
        final String[] code;
        final int bugLine;          // FIND_FIX 에서만 사용
        final String question;
        final String[] options;
        final int answer;
        final String explain;

        private Problem(Type type, String[] code, int bugLine, String question,
                        String[] options, int answer, String explain) {
            this.type = type;
            this.code = code;
            this.bugLine = bugLine;
            this.question = question;
            this.options = options;
            this.answer = answer;
            this.explain = explain;
        }

        /** 오류 찾기 · 수정: 버그 줄을 클릭하고 알맞은 수정 코드를 고른다 */
        static Problem findFix(String[] code, int bugLine, String[] fixes, int answer, String explain) {
            return new Problem(Type.FIND_FIX, code, bugLine,
                    "버그가 있는 줄을 고치려면 어떻게 해야 할까요?", fixes, answer, explain);
        }

        /** 빈칸 채우기: ____ 에 들어갈 코드를 고른다 */
        static Problem fillBlank(String[] code, String[] options, int answer, String explain) {
            return new Problem(Type.FILL_BLANK, code, -1,
                    "빈칸(____)에 들어갈 코드를 고르세요.", options, answer, explain);
        }

        /** OX 퀴즈: 코드에 대한 설명이 맞는지 판단한다 */
        static Problem ox(String[] code, String statement, boolean isTrue, String explain) {
            return new Problem(Type.OX, code, -1, statement,
                    new String[] { "O   맞아요", "X   틀려요" }, isTrue ? 0 : 1, explain);
        }
    }

    private static final Problem[] PROBLEMS = {

        // ----- 오류 찾기 · 수정 -----
        Problem.findFix(
            new String[] {
                "int sum = 0;",
                "for (int i = 1; i <= 5; i++) {",
                "    sum = i;",
                "}",
                "System.out.println(sum);"
            },
            2,
            new String[] { "sum += i;", "sum = sum - i;", "sum == i;" },
            0,
            "sum = i 는 반복할 때마다 값을 덮어써서 마지막 값 5만 남아요. 값을 쌓으려면 sum += i 로 누적해야 해요."
        ),

        Problem.findFix(
            new String[] {
                "public int square(int n) {",
                "    return n + n;",
                "}"
            },
            1,
            new String[] { "return n * n;", "return n ^ 2;", "return n * 2;" },
            0,
            "n + n 은 n의 2배예요. 제곱은 n * n 으로 구해요. ^ 는 제곱이 아니라 XOR 연산자예요."
        ),

        Problem.findFix(
            new String[] {
                "int[] arr = new int[3];",
                "for (int i = 0; i <= arr.length; i++) {",
                "    arr[i] = i * 2;",
                "}"
            },
            1,
            new String[] {
                "for (int i = 0; i < arr.length; i++) {",
                "for (int i = 1; i <= arr.length; i++) {",
                "for (int i = 0; i <= arr.length - 2; i++) {"
            },
            0,
            "배열 인덱스는 0부터 length - 1 까지예요. i <= arr.length 이면 마지막에 arr[3] 에 접근해서 ArrayIndexOutOfBoundsException 이 발생해요."
        ),

        // ----- 빈칸 채우기 -----
        Problem.fillBlank(
            new String[] {
                "public ____ add(int a, int b) {",
                "    return a + b;",
                "}"
            },
            new String[] { "int", "void", "String" },
            0,
            "a + b 는 정수이고 return 으로 돌려주므로 반환형은 int 예요. void 는 반환값이 없을 때 써요."
        ),

        Problem.fillBlank(
            new String[] {
                "for (int i = 0; i < 3; ____) {",
                "    System.out.println(i);",
                "}"
            },
            new String[] { "i++", "i--", "i == 3" },
            0,
            "i 를 0, 1, 2 로 늘려 가며 반복해야 하므로 i++ 예요. i-- 는 i 가 계속 작아져서 반복이 끝나지 않아요."
        ),

        Problem.fillBlank(
            new String[] {
                "int score = 75;",
                "if (score ____ 60) {",
                "    System.out.println(\"합격\");",
                "}"
            },
            new String[] { ">=", "=", "=>" },
            0,
            "'60점 이상' 은 >= 로 비교해요. = 는 대입 연산자이고, => 는 자바에 없는 연산자예요."
        ),

        // ----- OX 퀴즈 -----
        Problem.ox(
            new String[] {
                "int x = 5;",
                "x += 3;",
                "System.out.println(x);"
            },
            "이 코드를 실행하면 8이 출력된다.",
            true,
            "x += 3 은 x = x + 3 과 같아서 5 + 3 = 8 이 출력돼요."
        ),

        Problem.ox(
            new String[] {
                "int a = 10;",
                "int b = 3;",
                "System.out.println(a / b);"
            },
            "이 코드를 실행하면 3.33 이 출력된다.",
            false,
            "int 끼리 나누면 소수점 아래가 버려져서 3 이 출력돼요. 3.33 을 얻으려면 double 로 계산해야 해요."
        ),

        Problem.ox(
            new String[] {
                "public void show(int n) {",
                "    System.out.println(n);",
                "}",
                "int r = show(4);"
            },
            "이 코드는 오류 없이 컴파일된다.",
            false,
            "show 는 void 메소드라서 반환값이 없어요. 그 값을 int r 에 담으려 하면 컴파일 오류가 나요."
        )
    };

    // ===== 화면 이동 =====
    private final Navigator nav;

    // ===== 게임 상태 =====
    private enum Phase { ANSWERING, JUDGED, SUMMARY }

    private Phase phase = Phase.ANSWERING;
    private List<Problem> session = new ArrayList<>();
    private int index = 0;
    private int correctCount = 0;
    private int score = 0;
    private int bestScore = 0;
    private int streak = 0;
    private int remainingMs = TOTAL_MS;
    private int selectedLine = -1;
    private int selectedOption = -1;

    private final Timer timer;

    // ===== 갱신이 필요한 컴포넌트 =====
    private final CodeView codeView = new CodeView();
    private final CandidateButton[] optionButtons = new CandidateButton[MAX_OPTIONS];
    private final Component[] optionGaps = new Component[MAX_OPTIONS];

    private final JLabel scoreLabel    = label("0", 24, Font.BOLD, NAVY);
    private final JLabel typeLabel     = label("", 14, Font.BOLD, ORANGE);
    private final JLabel progressLabel = label("", 24, Font.BOLD, NAVY);
    private final JLabel questionLabel = label(" ", 16, Font.BOLD, TEXT);
    private final JLabel hintLabel     = label(" ", 15, Font.BOLD, GREEN);
    private final JLabel timeLabel     = label("", 20, Font.BOLD, ORANGE);
    private final JLabel streakLabel   = label("", 14, Font.BOLD, TEXT);
    private final JLabel bestLabel     = label("", 14, Font.BOLD, ORANGE);
    private final JLabel verdictLabel  = label(" ", 16, Font.BOLD, GREEN);
    private final JLabel explainLabel  = label(" ", 14, Font.PLAIN, TEXT);
    private final TimeBar timeBar      = new TimeBar();
    private final RoundedButton submitButton = new RoundedButton("정답 확인", GREEN, 14);

    public BugHunterScreen(Navigator nav) {
        this.nav = nav;

        setLayout(new BorderLayout());
        setBackground(BG);

        add(createHeader(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);

        timer = new Timer(100, e -> tick());
        codeView.setOnLineClick(this::selectLine);

        submitButton.setEnabled(false);
        refreshLabels();

        // 이 화면이 보일 때 새 라운드 시작, 숨겨질 때 타이머 정지
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    startSession();
                } else {
                    timer.stop();
                }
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
                leave(Navigator.HOME);
            }
        });

        JLabel page = label("코드 오류 찾기 · 수정", 20, Font.BOLD, NAVY);

        JPanel modeWrap = new JPanel(new GridBagLayout());
        modeWrap.setOpaque(false);
        modeWrap.setBorder(new EmptyBorder(0, 0, 0, 40));
        modeWrap.add(createBadge("2단계 · 제한 시간", ORANGE_LIGHT, ORANGE, 14));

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

        box.add(label("코드 속 오류를 찾아 고쳐 보세요!", 34, Font.BOLD, NAVY));
        box.add(Box.createVerticalStrut(8));
        box.add(label("오류 수정, 빈칸 채우기, OX 퀴즈로 코드의 동작 원리를 익혀요.",
                16, Font.PLAIN, MUTED));
        return box;
    }

    /** 왼쪽 코드 카드 | 가운데 타이머 | 오른쪽 문제 카드 */
    private JPanel createBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        JPanel left = createCodeCard();
        left.setPreferredSize(new Dimension(100, BODY_HEIGHT));
        gbc.gridx = 0;
        gbc.weightx = 1;
        body.add(left, gbc);

        JPanel middle = createTimePanel();
        middle.setPreferredSize(new Dimension(150, BODY_HEIGHT));
        gbc.gridx = 1;
        gbc.weightx = 0;
        body.add(middle, gbc);

        JPanel right = createOptionCard();
        right.setPreferredSize(new Dimension(100, BODY_HEIGHT));
        gbc.gridx = 2;
        gbc.weightx = 1;
        body.add(right, gbc);

        return body;
    }

    // ----- 왼쪽: 코드 카드 -----
    private JPanel createCodeCard() {
        RoundedPanel card = new RoundedPanel(WHITE, LINE, 20);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(24, 28, 22, 28));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(createInfoRow(createBadge("나", BLUE_LIGHT, NAVY, 14), scoreLabel));
        top.add(Box.createVerticalStrut(18));
        top.add(label("주어진 코드", 15, Font.BOLD, MUTED));

        card.add(top, BorderLayout.NORTH);
        card.add(codeView, BorderLayout.CENTER);
        card.add(hintLabel, BorderLayout.SOUTH);
        return card;
    }

    // ----- 가운데: 타이머 -----
    private JPanel createTimePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(60, 0, 40, 0));

        JLabel title = label("TIME", 13, Font.BOLD, ORANGE);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        timeLabel.setHorizontalAlignment(SwingConstants.CENTER);

        panel.add(title, BorderLayout.NORTH);
        panel.add(timeBar, BorderLayout.CENTER);
        panel.add(timeLabel, BorderLayout.SOUTH);
        return panel;
    }

    // ----- 오른쪽: 문제 / 보기 / 해설 카드 -----
    private JPanel createOptionCard() {
        RoundedPanel card = new RoundedPanel(WHITE, LINE, 20);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(24, 28, 22, 28));

        // 문제 유형 배지 (글자가 바뀌므로 직접 만든다)
        RoundedPanel typeBadge = new RoundedPanel(ORANGE_LIGHT, null, 12);
        typeBadge.setLayout(new BorderLayout());
        typeBadge.setBorder(new EmptyBorder(8, 20, 8, 20));
        typeBadge.add(typeLabel);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(createInfoRow(typeBadge, progressLabel));
        top.add(Box.createVerticalStrut(16));
        top.add(questionLabel);

        // 보기 버튼
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        for (int i = 0; i < MAX_OPTIONS; i++) {
            final int optionIndex = i;
            CandidateButton button = new CandidateButton("");
            button.addActionListener(e -> selectOption(optionIndex));
            optionButtons[i] = button;
            optionGaps[i] = Box.createVerticalStrut(8);

            list.add(button);
            list.add(optionGaps[i]);
        }

        JPanel listWrap = new JPanel(new BorderLayout());
        listWrap.setOpaque(false);
        listWrap.add(list, BorderLayout.NORTH);

        // 정답 판정 + 해설
        RoundedPanel explainBox = new RoundedPanel(new Color(250, 252, 255), LINE, 14);
        explainBox.setLayout(new BoxLayout(explainBox, BoxLayout.Y_AXIS));
        explainBox.setBorder(new EmptyBorder(12, 18, 12, 18));
        explainBox.setPreferredSize(new Dimension(0, 104));
        explainBox.add(verdictLabel);
        explainBox.add(Box.createVerticalStrut(4));
        explainBox.add(explainLabel);

        card.add(top, BorderLayout.NORTH);
        card.add(listWrap, BorderLayout.CENTER);
        card.add(explainBox, BorderLayout.SOUTH);
        return card;
    }

    // ----- 하단: 버튼 / 연속 정답 / 최고 기록 / 게임 선택 / 마스코트 -----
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
        selectButton.addActionListener(e -> leave(Navigator.GAME_SELECT));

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
    // 게임 로직
    // =====================================================
    private Problem current() {
        return session.get(index);
    }

    private void leave(String target) {
        timer.stop();
        nav.goTo(target);
    }

    /** 문제 순서를 섞어서 새 라운드를 시작한다 */
    private void startSession() {
        session = new ArrayList<>(Arrays.asList(PROBLEMS));
        Collections.shuffle(session);

        index = 0;
        correctCount = 0;
        score = 0;
        streak = 0;

        loadProblem();
    }

    private void loadProblem() {
        Problem p = current();

        phase = Phase.ANSWERING;
        selectedLine = -1;
        selectedOption = -1;
        remainingMs = TOTAL_MS;

        typeLabel.setText(p.type.label);
        progressLabel.setText((index + 1) + " / " + session.size());
        questionLabel.setText(html(p.question));

        switch (p.type) {
            case FIND_FIX:
                hintLabel.setText("버그가 있는 줄을 클릭하고, 수정 코드를 고르세요.");
                break;
            case FILL_BLANK:
                hintLabel.setText("빈칸에 들어갈 코드를 오른쪽에서 고르세요.");
                break;
            default:
                hintLabel.setText("코드를 읽고 오른쪽 설명이 맞는지 판단하세요.");
                break;
        }

        codeView.setProblem(p.code, p.type == Type.FIND_FIX);

        for (int i = 0; i < MAX_OPTIONS; i++) {
            boolean used = i < p.options.length;
            optionButtons[i].setVisible(used);
            optionGaps[i].setVisible(used);
            if (used) {
                optionButtons[i].setText(p.options[i]);
                optionButtons[i].setState(CandidateButton.State.NORMAL);
                optionButtons[i].setEnabled(true);
            }
        }

        verdictLabel.setText(" ");
        explainLabel.setText(" ");
        submitButton.setText("정답 확인");
        submitButton.setEnabled(false);

        refreshLabels();
        timer.restart();
    }

    private void tick() {
        if (phase != Phase.ANSWERING) {
            timer.stop();
            return;
        }
        remainingMs -= 100;
        if (remainingMs <= 0) {
            remainingMs = 0;
            judge(true);
        }
        refreshLabels();
    }

    private void selectLine(int line) {
        if (phase != Phase.ANSWERING) return;
        selectedLine = line;
        codeView.setSelectedLine(line);
        updateSubmit();
    }

    private void selectOption(int i) {
        if (phase != Phase.ANSWERING) return;

        if (selectedOption >= 0) {
            optionButtons[selectedOption].setState(CandidateButton.State.NORMAL);
        }
        selectedOption = i;
        optionButtons[i].setState(CandidateButton.State.SELECTED);

        Problem p = current();
        if (p.type == Type.FILL_BLANK) {
            codeView.setBlankFill(p.options[i]);     // 고른 코드를 빈칸에 바로 보여준다
        }
        updateSubmit();
    }

    private void updateSubmit() {
        Problem p = current();
        boolean ready = selectedOption >= 0
                && (p.type != Type.FIND_FIX || selectedLine >= 0);
        submitButton.setEnabled(ready);
    }

    private void onSubmit() {
        switch (phase) {
            case ANSWERING:
                if (submitButton.isEnabled()) judge(false);
                break;
            case JUDGED:
                next();
                break;
            default:
                startSession();     // "다시 하기"
                break;
        }
    }

    private void next() {
        index++;
        if (index >= session.size()) {
            showSummary();
        } else {
            loadProblem();
        }
    }

    private void judge(boolean timedOut) {
        timer.stop();
        phase = Phase.JUDGED;

        Problem p = current();
        boolean lineOk = p.type != Type.FIND_FIX || selectedLine == p.bugLine;
        boolean optionOk = selectedOption == p.answer;
        boolean correct = !timedOut && lineOk && optionOk;

        // 정답 공개
        codeView.reveal(p.type == Type.FIND_FIX ? p.bugLine : -1);
        if (p.type == Type.FILL_BLANK) {
            codeView.setBlankFill(p.options[p.answer]);
        }
        for (int i = 0; i < p.options.length; i++) {
            optionButtons[i].setEnabled(false);
        }
        optionButtons[p.answer].setState(CandidateButton.State.CORRECT);
        if (selectedOption >= 0 && selectedOption != p.answer) {
            optionButtons[selectedOption].setState(CandidateButton.State.WRONG);
        }

        // 점수 / 연속 정답
        if (correct) {
            int gained = 100 + remainingMs / 200;     // 남은 시간 보너스
            score += gained;
            streak++;
            correctCount++;
            bestScore = Math.max(bestScore, score);

            verdictLabel.setForeground(GREEN);
            verdictLabel.setText("정답!  +" + gained + "점");
        } else {
            streak = 0;

            verdictLabel.setForeground(RED);
            if (timedOut) {
                verdictLabel.setText("시간 초과");
            } else if (!lineOk) {
                verdictLabel.setText("오답  ·  버그가 있는 줄이 아니에요");
            } else {
                verdictLabel.setText("오답");
            }
        }
        explainLabel.setText(html(p.explain));

        boolean last = index == session.size() - 1;
        submitButton.setText(last ? "결과 보기" : "다음 문제");
        submitButton.setEnabled(true);
        refreshLabels();
    }

    private void showSummary() {
        phase = Phase.SUMMARY;

        verdictLabel.setForeground(NAVY);
        verdictLabel.setText("라운드 종료  ·  " + correctCount + " / " + session.size() + " 정답");
        explainLabel.setText(html("점수 " + score + "점  ·  최고 기록 " + bestScore
                + "점.  다시 하면 문제 순서가 바뀌어요."));

        submitButton.setText("다시 하기");
        submitButton.setEnabled(true);
        refreshLabels();
    }

    private void refreshLabels() {
        scoreLabel.setText(String.valueOf(score));
        streakLabel.setText("연속 정답 ×" + streak);
        bestLabel.setText("최고 기록 " + bestScore);
        timeLabel.setText((int) Math.ceil(remainingMs / 1000.0) + "초");
        timeBar.setRatio(remainingMs / (double) TOTAL_MS);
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

    /** 긴 문장을 자동 줄바꿈하기 위한 HTML 변환 (< > & 는 이스케이프) */
    private static String html(String text) {
        String escaped = text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
        return "<html><body style='width:440px'>" + escaped + "</body></html>";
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

    /**
     * 코드 창.
     * - 줄 번호 표시
     * - 오류 찾기 문제에서는 줄을 클릭해서 선택
     * - 빈칸 문제에서는 고른 보기를 빈칸에 채워서 표시
     */
    private static class CodeView extends JComponent {
        private static final int TOP    = 56;
        private static final int LINE_H = 30;
        private static final int LEFT   = 26;

        private final Font codeFont = new Font(Font.MONOSPACED, Font.BOLD, 17);

        private String[] lines = new String[0];
        private boolean selectable = false;
        private boolean revealed = false;
        private int hover = -1;
        private int selected = -1;
        private int bugLine = -1;
        private String blankFill = null;
        private IntConsumer onLineClick;

        CodeView() {
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    if (!selectable || revealed) return;
                    int line = lineAt(e.getY());
                    if (line != hover) {
                        hover = line;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (hover != -1) {
                        hover = -1;
                        repaint();
                    }
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (!selectable || revealed) return;
                    int line = lineAt(e.getY());
                    if (line >= 0 && onLineClick != null) {
                        onLineClick.accept(line);
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        void setOnLineClick(IntConsumer onLineClick) {
            this.onLineClick = onLineClick;
        }

        void setProblem(String[] lines, boolean selectable) {
            this.lines = lines;
            this.selectable = selectable;
            this.selected = -1;
            this.hover = -1;
            this.bugLine = -1;
            this.revealed = false;
            this.blankFill = null;
            setCursor(selectable
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            repaint();
        }

        void setSelectedLine(int line) {
            this.selected = line;
            repaint();
        }

        void setBlankFill(String fill) {
            this.blankFill = fill;
            repaint();
        }

        void reveal(int bugLine) {
            this.bugLine = bugLine;
            this.revealed = true;
            this.hover = -1;
            setCursor(Cursor.getDefaultCursor());
            repaint();
        }

        private int lineAt(int y) {
            if (y < TOP) return -1;
            int i = (y - TOP) / LINE_H;
            return i < lines.length ? i : -1;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            applyQuality(g2);

            int w = getWidth(), h = getHeight();

            // 창 배경
            g2.setColor(CODE_BG);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 16, 16));
            g2.setColor(LINE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 16, 16));

            // macOS 스타일 점 3개
            Color[] dots = { new Color(232, 140, 110), new Color(250, 200, 80), GREEN };
            for (int i = 0; i < dots.length; i++) {
                g2.setColor(dots[i]);
                g2.fillOval(26 + i * 24, 20, 14, 14);
            }

            g2.setFont(codeFont);
            FontMetrics fm = g2.getFontMetrics();

            for (int i = 0; i < lines.length; i++) {
                int top = TOP + i * LINE_H;

                // 줄 배경 (선택 / 정답 / 오답 / 마우스 오버)
                Color bg = null;
                if (revealed) {
                    if (bugLine >= 0 && i == bugLine) {
                        bg = new Color(67, 143, 97, 130);
                    } else if (selectable && i == selected) {
                        bg = new Color(214, 80, 72, 130);
                    }
                } else if (selectable && i == selected) {
                    bg = new Color(214, 80, 72, 110);
                } else if (selectable && i == hover) {
                    bg = new Color(255, 255, 255, 30);
                }
                if (bg != null) {
                    g2.setColor(bg);
                    g2.fillRoundRect(12, top, w - 24, LINE_H - 2, 8, 8);
                }

                int baseline = top + (LINE_H - fm.getHeight()) / 2 + fm.getAscent();

                // 줄 번호
                g2.setColor(CODE_MUTED);
                g2.drawString(String.valueOf(i + 1), LEFT, baseline);

                // 코드 (빈칸이 있으면 노란색, 고른 보기로 치환)
                String raw = lines[i];
                boolean hasBlank = raw.contains("____");
                String shown = (hasBlank && blankFill != null)
                        ? raw.replace("____", blankFill)
                        : raw;

                g2.setColor(hasBlank ? CODE_YELLOW : CODE_TEXT);
                g2.drawString(shown, LEFT + 34, baseline);
            }

            g2.dispose();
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

    /** 보기 한 줄 버튼 */
    private static class CandidateButton extends JButton {
        enum State { NORMAL, SELECTED, CORRECT, WRONG }

        private State state = State.NORMAL;

        CandidateButton(String text) {
            super(text);
            setAlignmentX(LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(0, 50));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
        }

        void setState(State state) {
            this.state = state;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            applyQuality(g2);

            Color fill, line, text;
            float stroke = 1.5f;

            switch (state) {
                case SELECTED:
                    fill = BLUE_LIGHT;
                    line = NAVY;
                    text = NAVY;
                    stroke = 3f;
                    break;
                case CORRECT:
                    fill = GREEN_LIGHT;
                    line = GREEN;
                    text = GREEN;
                    stroke = 3f;
                    break;
                case WRONG:
                    fill = new Color(244, 200, 198);
                    line = RED;
                    text = new Color(170, 45, 40);
                    stroke = 3f;
                    break;
                default:
                    boolean hover = isEnabled() && getModel().isRollover();
                    fill = hover ? new Color(240, 246, 253) : WHITE;
                    line = new Color(160, 190, 225);
                    text = TEXT;
            }

            int w = getWidth(), h = getHeight();
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 14, 14));

            g2.setColor(line);
            g2.setStroke(new BasicStroke(stroke));
            g2.draw(new RoundRectangle2D.Float(
                    stroke / 2, stroke / 2, w - stroke, h - stroke, 14, 14));

            g2.setFont(getFont());
            g2.setColor(text);
            FontMetrics fm = g2.getFontMetrics();
            int y = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), 24, y);

            g2.dispose();
        }
    }

    /** 세로 타이머 바 (아래에서부터 줄어드는 주황색) */
    private static class TimeBar extends JComponent {
        private static final int BAR_WIDTH = 74;
        private double ratio = 1.0;

        void setRatio(double ratio) {
            this.ratio = Math.max(0, Math.min(1, ratio));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            applyQuality(g2);

            int x = (getWidth() - BAR_WIDTH) / 2;
            int h = getHeight();

            g2.setColor(new Color(190, 214, 238));
            g2.fillRoundRect(x, 0, BAR_WIDTH, h, 20, 20);

            int fillH = (int) (h * ratio);
            g2.setColor(ORANGE);
            g2.fillRoundRect(x, h - fillH, BAR_WIDTH, fillH, 20, 20);

            g2.dispose();
        }
    }
}