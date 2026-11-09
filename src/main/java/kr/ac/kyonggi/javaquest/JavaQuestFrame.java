package kr.ac.kyonggi.javaquest;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicButtonUI;

/** Main window and navigation between the learning journey, missions and games. */
public final class JavaQuestFrame extends JFrame {
    private enum Nav { HOME, MAP, COLLECTION, SETTINGS }

    private final LearningService service;
    private final JPanel shell = new JPanel(new BorderLayout());
    private final JPanel sidebar = new JPanel();
    private final JPanel pageHost = new JPanel(new BorderLayout());
    private Nav selectedNav = Nav.HOME;
    private GamePanelBase activeGame;
    private Timer damageFlashTimer;

    public JavaQuestFrame(LearningService service) {
        super("JAVA QUEST | 기룡이와 함께하는 Java 학습");
        this.service = service;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 680));
        setSize(1180, 760);
        setLocationByPlatform(true);

        shell.setBackground(Theme.BACKGROUND);
        sidebar.setPreferredSize(new Dimension(218, 1));
        sidebar.setBackground(new Color(35, 31, 63));
        shell.add(sidebar, BorderLayout.WEST);
        pageHost.setBackground(Theme.BACKGROUND);
        shell.add(pageHost, BorderLayout.CENTER);
        setContentPane(shell);
        showHome();
    }

    void showHome() {
        leaveGame();
        selectedNav = Nav.HOME;
        JPanel page = page();
        page.add(topBar("홈", "오늘의 학습 여정을 이어가 볼까요?"));
        page.add(Box.createVerticalStrut(14));

        Chapter current = service.currentChapter().orElseThrow();
        JPanel hero = Theme.card();
        hero.setLayout(new BorderLayout(18, 0));
        hero.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(219, 214, 255)), Theme.padding(25, 28, 25, 28)));
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(Theme.label("반가워요, " + service.user().nickname() + "!", 16, Theme.PURPLE_DARK));
        words.add(Box.createVerticalStrut(8));
        words.add(Theme.title("Chapter %02d. %s".formatted(current.number(), current.title())));
        words.add(Box.createVerticalStrut(6));
        words.add(Theme.label(current.summary(), 15, Theme.MUTED));
        words.add(Box.createVerticalStrut(18));
        JButton continueButton = Theme.button("이어서 학습하기");
        continueButton.addActionListener(event -> showChapter(current.number()));
        continueButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        words.add(continueButton);
        hero.add(words, BorderLayout.CENTER);
        hero.add(new Theme.Mascot(), BorderLayout.EAST);
        page.add(hero);
        page.add(Box.createVerticalStrut(20));

        JPanel metrics = new JPanel(new GridLayout(1, 3, 14, 0));
        metrics.setOpaque(false);
        metrics.add(metricCard("오늘의 연속 학습", service.user().streakDays() + "일째", "DAY " + service.user().streakDays(), Theme.PURPLE));
        metrics.add(metricCard("최근 정답률", service.completedMissionCount() == 0 ? "0%" : "86%", "기록을 쌓아 보세요", Theme.GREEN));
        metrics.add(metricCard("획득 별", service.totalStars() + "개", "다음 별까지 한 걸음", Theme.YELLOW));
        page.add(metrics);
        page.add(Box.createVerticalStrut(20));

        JPanel goal = Theme.card();
        goal.setLayout(new BorderLayout(14, 0));
        JPanel goalText = new JPanel();
        goalText.setOpaque(false);
        goalText.setLayout(new BoxLayout(goalText, BoxLayout.Y_AXIS));
        goalText.add(Theme.heading("오늘의 목표"));
        goalText.add(Box.createVerticalStrut(6));
        goalText.add(Theme.label("미션 4개를 완료하면 다음 챕터가 열려요.", 14, Theme.MUTED));
        goal.add(goalText, BorderLayout.CENTER);
        JLabel state = Theme.label(service.completedCount(current) + " / 4 완료", 16, Theme.PURPLE);
        state.setHorizontalAlignment(SwingConstants.RIGHT);
        goal.add(state, BorderLayout.EAST);
        page.add(goal);
        display(page);
    }

    void showMap() {
        leaveGame();
        selectedNav = Nav.MAP;
        JPanel page = page();
        JourneyMapPanel journey = new JourneyMapPanel(service, this::showChapter);
        JScrollPane mapScroll = new JScrollPane(journey,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        mapScroll.setBorder(BorderFactory.createEmptyBorder());
        mapScroll.setPreferredSize(new Dimension(900, 540));
        mapScroll.getViewport().setBackground(new Color(248, 251, 255));
        mapScroll.getHorizontalScrollBar().setUnitIncrement(70);
        page.add(mapScroll);
        display(page);
    }

    void showCollection() {
        leaveGame();
        selectedNav = Nav.COLLECTION;
        JPanel page = page();
        page.add(topBar("도감", "완료한 미션과 얻은 별을 모아 봐요."));
        page.add(Box.createVerticalStrut(16));

        boolean hasCollection = false;
        for (Chapter chapter : service.chapters()) {
            for (Mission mission : chapter.missions()) {
                if (!service.isCompleted(mission)) {
                    continue;
                }
                hasCollection = true;
                JPanel item = Theme.card();
                item.setLayout(new BorderLayout(12, 0));
                item.add(Theme.label("CH%02d · %s".formatted(chapter.number(), mission.type().title()), 16, Theme.INK), BorderLayout.CENTER);
                item.add(Theme.label(stars(service.stars(mission)), 18, Theme.YELLOW), BorderLayout.EAST);
                page.add(item);
                page.add(Box.createVerticalStrut(8));
            }
        }
        if (!hasCollection) {
            page.add(Theme.label("아직 모은 기록이 없어요. 첫 미션을 시작해 보세요!", 16, Theme.MUTED));
        }
        display(page);
    }

    void showSettings() {
        leaveGame();
        selectedNav = Nav.SETTINGS;
        JPanel page = page();
        page.add(topBar("설정", "학습 데이터와 데모 상태를 관리합니다."));
        page.add(Box.createVerticalStrut(16));
        JPanel setting = Theme.card();
        setting.setLayout(new BoxLayout(setting, BoxLayout.Y_AXIS));
        setting.add(Theme.heading("데모 진행 상태 초기화"));
        setting.add(Box.createVerticalStrut(7));
        setting.add(Theme.label("챕터 1·2 완료, 메소드 2/4 완료 상태로 되돌립니다.", 14, Theme.MUTED));
        setting.add(Box.createVerticalStrut(15));
        JButton reset = Theme.ghostButton("데모 상태로 초기화");
        reset.setAlignmentX(Component.LEFT_ALIGNMENT);
        reset.addActionListener(event -> {
            int answer = JOptionPane.showConfirmDialog(this, "현재 진행 상태를 데모 상태로 되돌릴까요?", "초기화 확인", JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) {
                service.resetToDemoState();
                showSettings();
            }
        });
        setting.add(reset);
        page.add(setting);
        display(page);
    }

    void showChapter(int chapterNumber) {
        leaveGame();
        selectedNav = Nav.MAP;
        Chapter chapter = service.chapters().stream()
                .filter(item -> item.number() == chapterNumber)
                .findFirst()
                .orElseThrow();
        if (!service.isChapterUnlocked(chapter)) {
            showMap();
            return;
        }
        JPanel page = page();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JButton back = Theme.ghostButton("‹ 학습 여정");
        back.addActionListener(event -> showMap());
        top.add(back, BorderLayout.WEST);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel overline = Theme.label("CHAPTER %02d".formatted(chapter.number()), 13, Theme.PURPLE);
        overline.setAlignmentX(Component.LEFT_ALIGNMENT);
        labels.add(overline);
        labels.add(Box.createVerticalStrut(4));
        labels.add(Theme.title(chapter.title() + " 미션"));
        labels.add(Box.createVerticalStrut(4));
        labels.add(Theme.label(chapter.summary(), 14, Theme.MUTED));
        top.add(labels, BorderLayout.CENTER);
        JLabel status = Theme.label(service.completedCount(chapter) + " / 4 완료", 16, Theme.PURPLE);
        top.add(status, BorderLayout.EAST);
        page.add(top);
        page.add(Box.createVerticalStrut(20));

        for (Mission mission : chapter.missions()) {
            page.add(missionCard(mission));
            page.add(Box.createVerticalStrut(10));
        }
        display(page);
    }

    void showGame(Mission mission) {
        showGame(mission, false);
    }

    void showGame(Mission mission, boolean challenge) {
        leaveGame();
        activeGame = switch (mission.type()) {
            case MATCHING -> new MatchingGamePanel(this, service, mission, challenge);
            case TYPING -> new TypingGamePanel(this, service, mission);
            case STACK -> new CatchGamePanel(this, service, mission, challenge);
            case BUG_HUNTER -> new BugHunterGamePanel(this, service, mission);
        };
        selectedNav = Nav.MAP;
        display(activeGame);
    }

    void flashDamage() {
        if (damageFlashTimer != null) {
            damageFlashTimer.stop();
        }
        shell.setBorder(BorderFactory.createLineBorder(new Color(237, 75, 75), 7));
        damageFlashTimer = new Timer(420, event -> {
            shell.setBorder(null);
            damageFlashTimer.stop();
        });
        damageFlashTimer.setRepeats(false);
        damageFlashTimer.start();
    }

    private JPanel missionCard(Mission mission) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(16, 0));
        String number = "%02d".formatted(mission.number());
        JLabel order = Theme.label(number, 25, service.isMissionUnlocked(mission) ? Theme.PURPLE : Theme.MUTED);
        card.add(order, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.heading(mission.type().title()));
        text.add(Box.createVerticalStrut(4));
        text.add(Theme.label(mission.type().description(), 14, Theme.MUTED));
        if (service.isCompleted(mission)) {
            text.add(Box.createVerticalStrut(6));
            text.add(Theme.label(stars(service.stars(mission)) + " 획득", 13, Theme.YELLOW));
        }
        card.add(text, BorderLayout.CENTER);

        if (service.isMissionUnlocked(mission)) {
            JButton start = Theme.button(service.isCompleted(mission) ? "다시 하기" : "게임 시작");
            start.addActionListener(event -> showGame(mission));
            card.add(start, BorderLayout.EAST);
        } else {
            JLabel locked = Theme.label("🔒 이전 미션을 완료하세요", 13, Theme.MUTED);
            card.add(locked, BorderLayout.EAST);
        }
        return card;
    }

    private JPanel chapterMapCard(Chapter chapter) {
        boolean unlocked = service.isChapterUnlocked(chapter);
        boolean completed = service.isChapterComplete(chapter);
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(18, 0));
        JLabel num = Theme.label("%02d".formatted(chapter.number()), 25, unlocked ? Theme.PURPLE : Theme.MUTED);
        card.add(num, BorderLayout.WEST);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(Theme.heading(chapter.title()));
        words.add(Box.createVerticalStrut(4));
        words.add(Theme.label(chapter.summary(), 14, Theme.MUTED));
        card.add(words, BorderLayout.CENTER);
        if (unlocked) {
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            right.setOpaque(false);
            right.add(Theme.label(completed ? "완료" : service.completedCount(chapter) + " / 4 미션", 14, completed ? Theme.GREEN : Theme.PURPLE));
            JButton open = Theme.button(completed ? "다시 보기" : "열기");
            open.addActionListener(event -> showChapter(chapter.number()));
            right.add(open);
            card.add(right, BorderLayout.EAST);
        } else {
            card.add(Theme.label("🔒 잠김", 14, Theme.MUTED), BorderLayout.EAST);
        }
        return card;
    }

    private JPanel metricCard(String label, String value, String subtext, Color color) {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Theme.label(label, 13, Theme.MUTED));
        card.add(Box.createVerticalStrut(8));
        JLabel large = Theme.label(value, 25, color);
        large.setFont(large.getFont().deriveFont(java.awt.Font.BOLD));
        card.add(large);
        card.add(Box.createVerticalStrut(4));
        card.add(Theme.label(subtext, 12, Theme.MUTED));
        return card;
    }

    private JPanel topBar(String title, String subtitle) {
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(Theme.title(title));
        top.add(Box.createVerticalStrut(4));
        top.add(Theme.label(subtitle, 14, Theme.MUTED));
        return top;
    }

    private JPanel page() {
        JPanel page = new JPanel();
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(Theme.padding(28, 34, 30, 34));
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        return page;
    }

    private void display(JPanel page) {
        renderSidebar();
        pageHost.removeAll();
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        pageHost.add(scroll, BorderLayout.CENTER);
        pageHost.revalidate();
        pageHost.repaint();
    }

    private void renderSidebar() {
        sidebar.removeAll();
        sidebar.setBorder(Theme.padding(25, 16, 20, 16));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        JLabel logo = Theme.label("JAVA QUEST", 21, Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(java.awt.Font.BOLD));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(logo);
        sidebar.add(Box.createVerticalStrut(5));
        JLabel mascot = Theme.label("기룡이와 함께하는 학습 여정", 12, new Color(190, 183, 235));
        mascot.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(mascot);
        sidebar.add(Box.createVerticalStrut(28));
        sidebar.add(navButton("⌂  홈", Nav.HOME, this::showHome));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(navButton("⌖  학습 여정", Nav.MAP, this::showMap));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(navButton("★  도감", Nav.COLLECTION, this::showCollection));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(navButton("⚙  설정", Nav.SETTINGS, this::showSettings));
        sidebar.add(Box.createVerticalGlue());
        JLabel streak = Theme.label("🔥 " + service.user().streakDays() + "일 연속 학습 중", 13, new Color(232, 225, 255));
        streak.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(streak);
        sidebar.revalidate();
        sidebar.repaint();
    }

    private JButton navButton(String text, Nav nav, Runnable action) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new java.awt.Font("Malgun Gothic", java.awt.Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(selectedNav == nav ? Theme.PURPLE : new Color(35, 31, 63));
        button.setUI(new BasicButtonUI());
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.addActionListener(event -> action.run());
        return button;
    }

    private void leaveGame() {
        if (activeGame != null) {
            activeGame.stopGame();
            activeGame = null;
        }
    }

    private String stars(int amount) {
        return "★".repeat(amount) + "☆".repeat(3 - amount);
    }
}
