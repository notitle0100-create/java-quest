package kr.ac.kyonggi.javaquest;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicButtonUI;

/** Main window styled and navigated like the browser demo, implemented with Swing. */
public final class JavaQuestFrame extends JFrame {
    private enum Nav { HOME, MAP, COLLECTION, CHARACTER }

    /** 상·하단바 높이(모든 화면 공통). 맵이 넓게 보이도록 얇게 둔다. */
    private static final int TOP_HEIGHT = 62, BOTTOM_HEIGHT = 56;
    /** 하단바 오른쪽 조작 안내와 왼쪽 빈 칸의 폭 */
    private static final int HINT_WIDTH = 230;
    /** 어두운 맵 화면용 상·하단바 색: 맵 바탕의 위쪽·아래쪽 색과 이어지게 잡았다. */
    private static final Color CHROME_TOP = new Color(13, 19, 40), CHROME_BOTTOM = new Color(24, 16, 44);
    private static final Color CHROME_LINE = new Color(255, 255, 255, 34), LIGHT_LINE = new Color(229, 234, 243);
    private static final String MAP_HINT = "←  →  이동   ·   Enter  입장";

    private LearningService service;
    private final AuthService auth;
    private final JPanel shell = new JPanel(new BorderLayout());
    private final JPanel topBar = new JPanel(new BorderLayout());
    private final JPanel pageHost = new JPanel(new BorderLayout());
    private final JPanel bottomNav = new JPanel(new BorderLayout());
    private final List<NavButton> navButtons = new ArrayList<>();
    /** 맵 화면 상단바 가운데의 월드 안내(월드 번호·이름·제목) */
    private final WorldBanner worldBanner = new WorldBanner();
    /** true면 상·하단바를 어두운 맵용으로 그린다(맵 화면에서만). */
    private boolean darkChrome;
    /** 잠금 모드: 앞에서부터 차례로 열린다. 잠금 스위치를 없애서 늘 켜져 있다(맵의 끄기 기능은 시험용으로만 남겨 둔 것). */
    private final boolean lockMode = true;
    /** 시연용 데모 상태(오른쪽 위 "데모" 스위치). 켜면 처음엔 전부 잠겨 있고, 앞으로 한 칸씩 이동하면 열린다. 늘 켜진 채로 시작한다. */
    private final JourneyMapPanel.DemoState demo = new JourneyMapPanel.DemoState(true);
    private JourneyMapPanel map;
    private JLabel pointValue;
    private JLabel worldBreadcrumb;
    private int selectedWorld = 1;
    private final boolean[] seenWorldIntros = new boolean[4];
    private final java.util.Set<Mission> seenMissionIntros = new java.util.HashSet<>();
    private Nav selectedNav = Nav.MAP;
    private GamePanelBase activeGame;
    private Timer damageFlashTimer;
    private MatchingGameService matchingGames;

    public JavaQuestFrame(AuthService auth) {
        super("JAVA QUEST — 기룡이의 자바 월드");
        this.auth = auth;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 680));
        setSize(1280, 800);
        setLocationByPlatform(true);

        shell.setBackground(Theme.BACKGROUND);
        shell.add(topBar, BorderLayout.NORTH);
        pageHost.setBackground(Theme.BACKGROUND);
        shell.add(pageHost, BorderLayout.CENTER);
        shell.add(bottomNav, BorderLayout.SOUTH);
        setContentPane(shell);
        showLogin();
    }

    /** 시작 화면: 로그인/회원가입. 상·하단 메뉴는 숨긴다. */
    void showLogin() {
        setChromeVisible(false);
        displayPanel(new LoginPanel(this, auth), false);
    }

    /** 로그인 성공 → 해당 유저의 학습 서비스를 만들고 홈으로 진입한다. */
    void onLogin(User user) {
        service = LearningData.createService(user);
        java.util.Arrays.fill(seenWorldIntros, false);
        seenMissionIntros.clear();
        // 홈·맵의 월드 안내를 지금 배우는 월드에서 시작한다. 모두 클리어했으면 지구.
        int learningWorld = JourneyMapPanel.currentWorld(service);
        if (!demo.on && learningWorld > 0) selectedWorld = learningWorld;
        topBar.removeAll();   // 재로그인 시 중복 추가 방지
        bottomNav.removeAll();
        buildTopBar();
        buildBottomNav();
        showHome();
    }

    /** 로그아웃 → 시작(로그인) 화면으로 돌아간다. */
    void logout() {
        leaveGame();
        service = null;
        showLogin();
    }

    /**
     * 상단바. 맵 화면(어두운 바)에서는 가운데에 지금 월드의 이름·제목을 크게, 그 밖의 화면에서는 예전처럼 안내 글을 보여 준다.
     * 왼쪽·오른쪽 묶음도 세로 가운데에 놓는다.
     */
    private JPanel buildTopBar() {
        final boolean dark = darkChrome;
        topBar.removeAll();
        topBar.setBackground(dark ? CHROME_TOP : Color.WHITE);
        topBar.setPreferredSize(new Dimension(1000, TOP_HEIGHT));
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, dark ? CHROME_LINE : LIGHT_LINE),
                BorderFactory.createEmptyBorder(0, 32, 0, 32)));

        JButton brand = new JButton();
        brand.setUI(new BasicButtonUI());
        brand.setOpaque(false);
        brand.setContentAreaFilled(false);
        brand.setBorderPainted(false);
        brand.setFocusPainted(false);
        brand.setFocusable(false);
        brand.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        brand.setLayout(new GridBagLayout());
        JPanel brandContent = new JPanel(new FlowLayout(FlowLayout.LEFT, 11, 0));
        brandContent.setOpaque(false);
        JLabel mark = new JLabel("JQ", SwingConstants.CENTER);
        mark.setPreferredSize(new Dimension(38, 38));
        mark.setOpaque(true);
        mark.setBackground(Theme.PURPLE);
        mark.setForeground(Color.WHITE);
        mark.setFont(new Font("Malgun Gothic", Font.BOLD, 17));
        mark.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(79, 63, 175), 1),
                BorderFactory.createEmptyBorder(0, 0, 2, 0)));
        JPanel brandWords = new JPanel();
        brandWords.setOpaque(false);
        brandWords.setLayout(new BoxLayout(brandWords, BoxLayout.Y_AXIS));
        JLabel name = Theme.label("JAVA QUEST", 15, dark ? new Color(245, 246, 255) : Theme.INK);
        name.setFont(new Font("Malgun Gothic", Font.BOLD, 15));
        JLabel tagline = Theme.label("GIRYONG WORLD", 9, dark ? new Color(150, 158, 196) : new Color(151, 161, 179));
        tagline.setFont(new Font("Malgun Gothic", Font.BOLD, 9));
        brandWords.add(name);
        brandWords.add(Box.createVerticalStrut(3));
        brandWords.add(tagline);
        brandContent.add(mark);
        brandContent.add(brandWords);
        brand.add(brandContent);
        brand.addActionListener(event -> showMap());
        if (!dark) topBar.add(centered(brand), BorderLayout.WEST);

        if (dark) {
            worldBreadcrumb = null;
            worldBanner.setWorld(selectedWorld);
            topBar.add(worldBanner, BorderLayout.CENTER);
        } else {
            worldBreadcrumb = Theme.label("●  행성 탐험     /     WORLD 01 · 지구", 13, new Color(72, 86, 115));
            worldBreadcrumb.setFont(new Font("Malgun Gothic", Font.BOLD, 13));
            worldBreadcrumb.setHorizontalAlignment(SwingConstants.CENTER);
            topBar.add(worldBreadcrumb, BorderLayout.CENTER);
            updateWorldBreadcrumb();
        }

        JPanel status = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        status.setOpaque(false);
        if (!dark) status.add(statusPill("♨", Integer.toString(service.user().streakDays()), "연속 학습", new Color(247, 131, 102), dark));
        if (!dark) status.add(statusPill("★", Integer.toString(growthPoints()), "성장 포인트", new Color(239, 173, 39), dark));
        JButton profile = new JButton(service.user().nickname().substring(0, 1));
        profile.setFont(new Font("Malgun Gothic", Font.BOLD, 14));
        profile.setForeground(Color.WHITE);
        profile.setBackground(new Color(80, 188, 148));
        profile.setBorderPainted(false);
        profile.setFocusPainted(false);
        profile.setFocusable(false);
        profile.setMargin(new java.awt.Insets(0, 0, 0, 0));      // 글자("J")가 "…"로 줄어들지 않게
        profile.setPreferredSize(new Dimension(38, 38));
        if (!dark) {
            status.add(profile);              // 맵(어두운 바)에는 로고·연속 학습·성장 포인트·프로필을 두지 않는다.
            JButton logout = Theme.ghostButton("로그아웃");
            logout.setFont(Theme.font("로그아웃", Font.BOLD, 12));
            logout.addActionListener(event -> logout());
            status.add(logout);
        }
        if (dark) status.add(new DemoSwitch());          // 시연용 데모 스위치는 맵 화면에서만 보인다.
        topBar.add(centered(status), BorderLayout.EAST);
        refreshPointValue();
        return topBar;
    }

    /** panel을 세로 가운데에 놓는 투명한 틀 */
    private static JPanel centered(JComponent panel) {
        JPanel host = new JPanel(new GridBagLayout());
        host.setOpaque(false);
        host.add(panel);
        return host;
    }

    private JPanel statusPill(String icon, String value, String label, Color iconColor, boolean dark) {
        JPanel pill = new JPanel(new BorderLayout(6, 0));
        pill.setBackground(dark ? new Color(26, 32, 62) : Color.WHITE);
        pill.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(dark ? new Color(60, 68, 108) : LIGHT_LINE),
                BorderFactory.createEmptyBorder(4, 10, 4, 11)));
        JLabel mark = Theme.label(icon, 18, iconColor);
        pill.add(mark, BorderLayout.WEST);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        JLabel valueLabel = Theme.label(value, 14, dark ? Color.WHITE : Theme.INK);
        valueLabel.setFont(new Font("Malgun Gothic", Font.BOLD, 14));
        if (label.equals("성장 포인트")) pointValue = valueLabel;
        words.add(valueLabel);
        JLabel caption = Theme.label(label, 10, dark ? new Color(176, 184, 216) : new Color(135, 146, 166));
        words.add(caption);
        pill.add(words, BorderLayout.CENTER);
        return pill;
    }

    /** 하단바: 홈·월드맵·기룡이 탭(그림 + 이름). 맵 화면에서는 오른쪽에 조작 안내가 붙는다. */
    private JPanel buildBottomNav() {
        final boolean dark = darkChrome;
        bottomNav.removeAll();
        bottomNav.setBackground(dark ? CHROME_BOTTOM : Color.WHITE);
        bottomNav.setPreferredSize(new Dimension(1000, BOTTOM_HEIGHT));
        bottomNav.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, dark ? CHROME_LINE : LIGHT_LINE));
        navButtons.clear();
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 3));
        tabs.setOpaque(false);
        tabs.add(navButton("홈", Nav.HOME, NavIcons.HOME, dark, this::showHome));
        tabs.add(navButton("월드맵", Nav.MAP, NavIcons.MAP, dark, this::showMap));
        tabs.add(navButton("기룡이", Nav.CHARACTER, NavIcons.CHARACTER, dark, this::showCharacter));
        bottomNav.add(tabs, BorderLayout.CENTER);
        // 오른쪽 조작 안내와 같은 폭의 빈 칸을 왼쪽에 두어 탭이 늘 가운데에 오게 한다.
        JLabel hint = Theme.label(dark ? MAP_HINT : "", 11, new Color(150, 158, 190));
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        hint.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 24));
        hint.setPreferredSize(new Dimension(HINT_WIDTH, BOTTOM_HEIGHT));
        bottomNav.add(hint, BorderLayout.EAST);
        bottomNav.add(Box.createHorizontalStrut(HINT_WIDTH), BorderLayout.WEST);
        return bottomNav;
    }

    private NavButton navButton(String text, Nav nav, int iconKind, boolean dark, Runnable action) {
        NavButton button = new NavButton(text, nav, iconKind, dark);
        button.addActionListener(event -> action.run());
        navButtons.add(button);
        return button;
    }

    /** 상·하단바를 어두운 맵용(dark)이나 밝은 일반 화면용으로 맞춘다. 바뀔 때만 다시 만든다. */
    private void useChromeStyle(boolean dark) {
        if (dark == darkChrome) return;
        darkChrome = dark;
        buildTopBar();
        buildBottomNav();
        refreshNav();
        shell.revalidate();
        shell.repaint();
    }

    void showHome() {
        leaveGame();
        selectedNav = Nav.HOME;
        useChromeStyle(false);
        setChromeVisible(true);
        topBar.setVisible(false);                      // 홈은 상단바 없이 화면을 넓게 쓴다.
        refreshNav();
        displayPanel(new HomePanel(this, service), false);
    }

    /** 모험 시작 연출. 애니메이션 중에는 상/하단 메뉴를 숨기고, 끝나면 월드맵으로 넘어간다. */
    void showTravel() {
        leaveGame();
        setChromeVisible(false);
        try {
            displayPanel(new TravelPanel(this::showMap), false);
        } catch (java.io.IOException failure) {
            System.err.println("출발 연출 불러오기 실패: " + failure.getMessage());
            showMap();
        }
    }

    void showMap() {
        leaveGame();
        selectedNav = Nav.MAP;
        useChromeStyle(true);                          // 맵 화면에서만 상·하단바를 어둡게
        setChromeVisible(true);
        map = new JourneyMapPanel(service, selectedWorld, this::openStage, this::selectWorld, demo);
        map.setLockMode(lockMode);
        selectWorld(map.selectedWorld());              // 기룡이가 "다음 도전" 스테이지에 서므로 월드 안내도 그 월드로 맞춘다.
        refreshNav();
        displayPanel(map, false);
        SwingUtilities.invokeLater(map::requestFocusInWindow);
    }

    private void selectWorld(int worldNumber) {
        selectedWorld = Math.max(1, Math.min(4, worldNumber));
        updateWorldBreadcrumb();
    }

    /** 지금 선택한(맵에서 기룡이가 서 있는) 월드 번호(1~4). 홈 화면이 상단 안내와 같은 월드를 보여 주는 데 쓴다. */
    int selectedWorld() {
        return selectedWorld;
    }

    private void openStage(int worldNumber, int stageNumber) {
        selectWorld(worldNumber);
        Chapter world = service.chapters().get(worldNumber - 1);
        Mission mission = world.missions().get(stageNumber - 1);
        if (seenMissionIntros.add(mission)) {
            boolean showArrival = !seenWorldIntros[worldNumber - 1];
            seenWorldIntros[worldNumber - 1] = true;
            playStory(() -> EndingCutscene.missionPage(worldNumber, stageNumber, showArrival,
                    () -> showGame(mission)), () -> showGame(mission));
        } else {
            showGame(mission);
        }
    }

    void showBossClearStory(int world, Runnable done) {
        activeGame = null;
        if (world == 4) {
            Runnable epilogue = () -> playStory(() -> EndingCutscene.epiloguePage(done), done);
            playStory(() -> EndingCutscene.endingPage(epilogue), epilogue);
        } else {
            playStory(() -> EndingCutscene.missionPage(world, 5, false, done), done);
        }
    }

    void showMissionResult(Mission mission, boolean won, String detail,
                           String primaryLabel, Runnable primary, Runnable back) {
        activeGame = null; // 결과를 확정한 게임은 이미 자신의 타이머와 세션을 정리했다.
        setChromeVisible(false);
        displayPanel(new MissionResultPanel(mission, won, detail, primaryLabel, primary, back), false);
    }
    void showStoryPreview(String mode) {
        StoryPage story = switch (mode) {
            case "--journey" -> () -> EndingCutscene.journeyPreviewPage(this::dispose);
            case "--ending-animation" -> () -> EndingCutscene.epiloguePage(this::dispose);
            default -> () -> EndingCutscene.endingPage(this::dispose);
        };
        playStory(story, this::dispose);
    }
    @FunctionalInterface
    private interface StoryPage {
        JPanel load() throws java.io.IOException;
    }

    private void playStory(StoryPage story, Runnable fallback) {
        try {
            JPanel panel = story.load();
            setChromeVisible(false);
            displayPanel(panel, false);
            if (!isVisible()) setVisible(true);
        } catch (java.io.IOException failure) {
            System.err.println("컷씬 불러오기 실패: " + failure.getMessage());
            fallback.run();
        }
    }
    void showCollection() {
        leaveGame();
        selectedNav = Nav.COLLECTION;
        useChromeStyle(false);
        setChromeVisible(true);
        refreshNav();
        JPanel page = contentPage("기룡이 도감", "클리어한 미션에서 얻은 별을 모아 봐요.");
        for (Mission mission : playableMissions()) {
            JPanel item = Theme.card();
            item.setLayout(new BorderLayout(12, 0));
            item.add(Theme.label("STAGE %02d · %s".formatted(mission.number(), mission.type().title()), 15, Theme.INK), BorderLayout.CENTER);
            page.add(item);
            page.add(Box.createVerticalStrut(10));
        }
        displayPanel(page, true);
    }

    void showCharacter() {
        leaveGame();
        selectedNav = Nav.CHARACTER;
        useChromeStyle(false);
        setChromeVisible(true);
        topBar.setVisible(false);
        refreshNav();
        displayPanel(new CharacterGrowthPanel(service, demo), false);
    }

    void showChapter(int chapterNumber) {
        showMap();
    }

    /** 카드 게임 백엔드는 프로그램당 하나(활성 게임 1개 규칙). 처음 쓸 때 data/ 폴더의 txt를 읽는다. */
    MatchingGameService matchingGames() throws java.io.IOException {
        if (matchingGames == null) {
            java.nio.file.Path data = java.nio.file.Path.of("data");
            matchingGames = new MatchingGameManager(data.resolve("matching-cards.txt"),
                    data.resolve("matching-hints.txt"), data.resolve("game-results.txt"), null, null);
        }
        return matchingGames;
    }

    /** 데모 모드 여부. 데모 플레이는 실제 진행도(해금/별)를 저장하지 않는다. */
    boolean isDemoMode() {
        return demo.on;
    }

    void showGame(Mission mission) {
        showGame(mission, false);
    }

    void showGame(Mission mission, boolean challenge) {
        leaveGame();
        selectedWorld = Math.max(1, Math.min(4, mission.chapterNumber()));
        updateWorldBreadcrumb();
        try {
            activeGame = switch (mission.type()) {
                case MATCHING -> new MatchingGamePanel(this, service, mission, challenge);
                case TYPING -> new ErrorGamePanel(this, service, mission);
                case STACK -> new CatchGamePanel(this, service, mission, challenge);
                case HAND_CODING -> new HandCodingGamePanel(this, service, mission);
            };
            selectedNav = Nav.MAP;
            refreshNav();
            setChromeVisible(false);
            displayPanel(activeGame, true);
        } catch (Exception e) {
            System.err.println("게임 로드 에러: " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "게임 로드 실패: " + e.getMessage());
            showMap();
        }
    }

    /** 오답 효과: 레이아웃을 건드리지 않고(화면이 흔들리지 않게) 글라스 패널에 붉은 테두리만 덧그린다. */
    void flashDamage() {
        if (damageFlashTimer != null) damageFlashTimer.stop();
        if (!(getGlassPane() instanceof DamageGlass)) {
            setGlassPane(new DamageGlass());
        }
        Component glass = getGlassPane();
        glass.setVisible(true);
        damageFlashTimer = new Timer(420, event -> glass.setVisible(false));
        damageFlashTimer.setRepeats(false);
        damageFlashTimer.start();
    }

    /** 붉은 테두리만 그리는 투명 패널. 마우스 입력은 아래 화면으로 그대로 통과시킨다. */
    private static final class DamageGlass extends JComponent {
        DamageGlass() {
            setOpaque(false);
        }

        @Override
        public boolean contains(int x, int y) {
            return false;
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
            g.setColor(new Color(237, 75, 75));
            g.setStroke(new java.awt.BasicStroke(7));
            g.drawRect(3, 3, getWidth() - 7, getHeight() - 7);
            g.dispose();
        }
    }

    private JPanel contentPage(String title, String subtitle) {
        JPanel page = new JPanel();
        page.setBackground(new Color(247, 249, 252));
        page.setBorder(BorderFactory.createEmptyBorder(35, 48, 35, 48));
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.add(Theme.title(title));
        page.add(Box.createVerticalStrut(5));
        page.add(Theme.label(subtitle, 13, Theme.MUTED));
        page.add(Box.createVerticalStrut(18));
        return page;
    }

    private void displayPanel(JPanel panel, boolean scroll) {
        pageHost.removeAll();
        JPanel animated = new FadeInPanel(panel);
        if (scroll) {
            JScrollPane viewport = new JScrollPane(animated);
            viewport.setBorder(BorderFactory.createEmptyBorder());
            viewport.getVerticalScrollBar().setUnitIncrement(16);
            viewport.getViewport().setBackground(new Color(247, 249, 252));
            pageHost.add(viewport, BorderLayout.CENTER);
        } else {
            pageHost.add(animated, BorderLayout.CENTER);
        }
        pageHost.revalidate();
        pageHost.repaint();
        refreshPointValue();
    }

    private void setChromeVisible(boolean visible) {
        topBar.setVisible(visible);
        bottomNav.setVisible(visible);
        shell.revalidate();
        shell.repaint();
    }

    /** 현재 탭을 표시한다. 어두운 맵 화면에서는 표시 색이 지금 월드의 카드 색을 따른다. */
    private void refreshNav() {
        final Color accent = darkChrome ? JourneyMapPanel.BOX[selectedWorld - 1][0] : Theme.PURPLE;
        for (NavButton button : navButtons) {
            button.setActive(button.nav == selectedNav, accent);
        }
    }

    private void refreshPointValue() {
        if (pointValue != null) pointValue.setText(Integer.toString(growthPoints()));
    }

    private int growthPoints() {
        return service.totalStars() * 25;
    }

    private List<Mission> playableMissions() {
        Chapter chapter = service.chapters().get(selectedWorld - 1);
        return List.of(chapter.missions().get(0), chapter.missions().get(2));
    }

    private void updateWorldBreadcrumb() {
        if (worldBreadcrumb != null) {
            String[] planets = {"지구", "달", "토성", "태양"};
            worldBreadcrumb.setText("●  행성 탐험     /     WORLD %02d · %s".formatted(selectedWorld, planets[selectedWorld - 1]));
        }
        worldBanner.setWorld(selectedWorld);
        refreshNav();                                  // 현재 탭 표시 색이 월드 색을 따른다.
    }

    private void leaveGame() {
        if (activeGame != null) {
            activeGame.stopGame();
            activeGame = null;
        }
    }

    /** 하단바 탭 한 개: 위에 단순한 그림, 아래에 이름. 현재 탭은 알약 바탕과 위쪽 색 막대로 또렷이 표시한다. */
    private static final class NavButton extends JButton {
        private static final long serialVersionUID = 1L;
        final Nav nav;
        private final String label;
        private final int iconKind;
        private final boolean dark;
        private boolean active, hover;
        private Color accent = Theme.PURPLE;

        NavButton(String label, Nav nav, int iconKind, boolean dark) {
            this.label = label;
            this.nav = nav;
            this.iconKind = iconKind;
            this.dark = dark;
            setName("nav-" + nav.name().toLowerCase());
            getAccessibleContext().setAccessibleName(label);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);                       // 눌러도 맵의 키보드 이동(←→, Enter)이 끊기지 않게 한다.
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(116, BOTTOM_HEIGHT - 8));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent event) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent event) { hover = false; repaint(); }
            });
        }

        void setActive(boolean active, Color accent) {
            this.active = active;
            this.accent = accent;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            final int w = getWidth(), h = getHeight();
            final Color ink;
            if (dark) {
                ink = active ? Color.WHITE : hover ? new Color(206, 212, 236) : new Color(150, 158, 190);
            } else {
                ink = active ? Theme.PURPLE : hover ? new Color(112, 100, 205) : new Color(140, 150, 170);
            }
            if (active || hover) {
                g.setColor(dark ? new Color(255, 255, 255, active ? 30 : 16) : new Color(101, 81, 216, active ? 26 : 14));
                g.fillRoundRect(0, 2, w, h - 4, 18, 18);
            }
            if (active) {
                g.setColor(accent);
                g.fillRoundRect(w / 2 - 13, 2, 26, 3, 3, 3);
            }
            NavIcons.draw(g, iconKind, w / 2.0 - 11, 8, 22, ink);
            g.setFont(Theme.font(label, Font.BOLD, 12));
            g.setColor(ink);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, (w - metrics.stringWidth(label)) / 2, h - 9);
            g.dispose();
        }
    }

    /** 상단바 오른쪽 끝의 자그마한 시연용 스위치("이름 [ON/OFF]"). 눌러서 켜고 끈다. */
    private abstract class ToggleSwitch extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String label;
        private boolean hover;

        ToggleSwitch(String label, String tip) {
            this.label = label;
            setPreferredSize(new Dimension(88, 26));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(tip);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent event) { toggle(); repaint(); }
                @Override public void mouseEntered(MouseEvent event) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent event) { hover = false; repaint(); }
            });
        }

        abstract boolean isOn();

        abstract void toggle();

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            final int h = getHeight();
            final boolean on = isOn();
            g.setFont(Theme.font(label, Font.BOLD, 11));
            g.setColor(hover ? new Color(214, 220, 244) : new Color(176, 184, 216));
            g.drawString(label, 0, h / 2 + 4);
            final int x = 30, w = 52, th = 20, y = (h - th) / 2;
            g.setColor(on ? new Color(116, 88, 224) : new Color(52, 60, 98));
            g.fillRoundRect(x, y, w, th, th, th);
            g.setColor(new Color(255, 255, 255, on ? 70 : 40));
            g.drawRoundRect(x, y, w, th, th, th);
            g.setFont(Theme.font("ON", Font.BOLD, 10));
            final FontMetrics metrics = g.getFontMetrics();
            final String text = on ? "ON" : "OFF";
            g.setColor(on ? Color.WHITE : new Color(150, 158, 190));
            g.drawString(text, on ? x + 10 : x + w - 10 - metrics.stringWidth(text), y + (th + metrics.getAscent() - metrics.getDescent()) / 2);
            g.fillOval(on ? x + w - 17 : x + 3, y + 3, 14, 14);
            g.dispose();
        }
    }

    /** "데모" 스위치: 켜면 처음엔 전부 잠겨 있고 앞으로 한 칸씩 이동하면 열린다(켤 때마다 처음부터). 끄면 클리어한 만큼만 열린다. */
    private final class DemoSwitch extends ToggleSwitch {
        private static final long serialVersionUID = 1L;

        DemoSwitch() {
            super("데모", "시연용 · 켜면 처음엔 전부 잠겨 있고, 앞으로 한 칸씩 이동하면 열려요(켤 때마다 처음부터). 끄면 클리어한 만큼만 열려요");
        }

        @Override boolean isOn() { return demo.on; }

        @Override void toggle() {
            if (map != null) map.setDemoMode(!demo.on);
            else demo.on = !demo.on;
        }
    }

    /**
     * 맵 화면 상단바 가운데: 지금 서 있는 월드를 크게 보여 준다.
     * 첫 줄은 월드 색의 "WORLD 01"(이름보다 조금 작은 글자)과 큼직한 월드 이름, 둘째 줄은 월드 제목이다.
     * 글은 화면 가운데(아래 탭과 같은 세로줄)에 맞추되 양옆 칸을 넘지 않는다.
     */
    private final class WorldBanner extends JComponent {
        private static final long serialVersionUID = 1L;
        private int world = 1;

        WorldBanner() {
            setOpaque(false);
        }

        void setWorld(int world) {
            this.world = Math.max(1, Math.min(4, world));
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(420, TOP_HEIGHT);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            final int w = getWidth(), h = getHeight();
            final String tag = "WORLD %02d".formatted(world);
            final String name = JourneyMapPanel.WORLD_NAMES[world - 1];
            String title = JourneyMapPanel.WORLD_TITLES[world - 1];
            final double spacing = 1.0, tagGap = 12, rowGap = 6;
            final int limit = w - 16;

            // 칸이 좁으면 글자를 한 단계씩 줄이고, 제목은 그래도 길면 끝을 줄임표로 줄인다. {이름, 월드 번호, 제목}
            final int[][] sizes = {{28, 26, 13}, {26, 24, 12}, {24, 22, 12}};
            Font nameFont = null, tagFont = null, titleFont = null;
            FontMetrics nameMetrics = null, tagMetrics = null, titleMetrics = null;
            for (int[] size : sizes) {
                nameFont = Theme.font(name, Font.BOLD, size[0]);
                tagFont = Theme.font(tag, Font.BOLD, size[1]);
                titleFont = Theme.font(title, Font.BOLD, size[2]);
                nameMetrics = g.getFontMetrics(nameFont);
                tagMetrics = g.getFontMetrics(tagFont);
                titleMetrics = g.getFontMetrics(titleFont);
                if (spacedWidth(tagMetrics, tag, spacing) + tagGap + nameMetrics.stringWidth(name) <= limit
                        && titleMetrics.stringWidth(title) <= limit) break;
            }
            while (titleMetrics.stringWidth(title) > limit && title.length() > 4) {
                title = title.substring(0, title.length() - 2) + "…";
            }

            // 세로: 글자가 실제로 차지하는 높이를 재서 두 줄을 막대 한가운데에 놓는다.
            // 월드가 바뀌어도 줄이 오르내리지 않도록 네 월드의 이름·제목을 모두 합친 높이로 잰다.
            final Rectangle2D nameInk = ink(g, nameFont, JourneyMapPanel.WORLD_NAMES);
            final Rectangle2D titleInk = ink(g, titleFont, JourneyMapPanel.WORLD_TITLES);
            final double nameUp = -nameInk.getY(), nameDown = nameInk.getMaxY();
            final double titleUp = -titleInk.getY(), titleDown = titleInk.getMaxY();
            final double top = (h - (nameUp + nameDown + rowGap + titleUp + titleDown)) / 2.0;
            final float nameBase = (float) (top + nameUp);
            final float titleBase = (float) (nameBase + nameDown + rowGap + titleUp);

            // 가로: 화면 가운데에 맞추되, 양옆 칸을 넘으면 칸 안으로 당긴다.
            final double tagWidth = spacedWidth(tagMetrics, tag, spacing);
            final double rowWidth = tagWidth + tagGap + nameMetrics.stringWidth(name);
            final double titleWidth = titleMetrics.stringWidth(title);
            final double half = Math.max(rowWidth, titleWidth) / 2.0;
            final double windowCenter = getParent() == null ? w / 2.0 : getParent().getWidth() / 2.0 - getX();
            final double center = Math.max(8 + half, Math.min(w - 8 - half, windowCenter));

            final float rowLeft = (float) (center - rowWidth / 2.0);
            g.setFont(tagFont);
            g.setColor(JourneyMapPanel.ACCENT[world - 1]);
            drawSpaced(g, tag, rowLeft, nameBase, tagMetrics, spacing);
            g.setFont(nameFont);
            g.setColor(Color.WHITE);
            g.drawString(name, (float) (rowLeft + tagWidth + tagGap), nameBase);
            g.setFont(titleFont);
            g.setColor(new Color(190, 198, 232));
            g.drawString(title, (float) (center - titleWidth / 2.0), titleBase);
            g.dispose();
        }

        /** font로 texts를 각각 썼을 때 글자가 실제로 칠해지는 영역을 모두 합친 것(기준선이 y = 0) */
        private Rectangle2D ink(Graphics2D g, Font font, String[] texts) {
            Rectangle2D union = null;
            for (String text : texts) {
                Rectangle2D bounds = font.createGlyphVector(g.getFontRenderContext(), text).getVisualBounds();
                union = union == null ? bounds : union.createUnion(bounds);
            }
            return union;
        }

        /** 글자 사이를 spacing만큼 벌려 쓴 글의 너비 */
        private double spacedWidth(FontMetrics metrics, String text, double spacing) {
            return metrics.stringWidth(text) + spacing * (text.length() - 1);
        }

        /** 글자 사이를 spacing만큼 벌려 쓴다(영문 이름표용). */
        private void drawSpaced(Graphics2D g, String text, float x, float y, FontMetrics metrics, double spacing) {
            float cursor = x;
            for (char c : text.toCharArray()) {
                g.drawString(String.valueOf(c), cursor, y);
                cursor += (float) (metrics.charWidth(c) + spacing);
            }
        }
    }

    private static final class FadeInPanel extends JPanel {
        private float opacity;

        FadeInPanel(JPanel content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content, BorderLayout.CENTER);
            Timer fade = new Timer(16, null);
            long startedAt = System.currentTimeMillis();
            fade.addActionListener(event -> {
                opacity = Math.min(1f, (System.currentTimeMillis() - startedAt) / 220f);
                repaint();
                if (opacity >= 1f) fade.stop();
            });
            fade.start();
        }

        @Override
        protected void paintChildren(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.SrcOver.derive(opacity));
            super.paintChildren(g);
            g.dispose();
        }
    }
}
