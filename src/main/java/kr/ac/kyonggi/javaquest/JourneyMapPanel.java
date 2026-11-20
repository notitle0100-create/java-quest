package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * 월드맵: 네 행성(지구·달·토성·태양)이 한 화면에 모두 보이고, 그 사이로 스테이지 16개가 하나의 길로 이어진다.
 *
 * <p>배경 그림은 게임 화면과 같은 {@link CosmosArt}가 그리고, 노드·길의 위치는 {@link WorldMapLayout}이 정한다.
 * 창 크기가 바뀌면 행성과 길이 함께 비율대로 늘고 줄어든다(가로 스크롤 없음).
 * 기룡이는 선택한 스테이지 옆에 서고, 다른 스테이지로 옮겨 갈 때 길을 따라 걸어간다.
 * 클리어한 스테이지까지의 길은 금빛으로 이어진다.
 *
 * <p>잠금 모드(기본 켜짐, {@link #setLockMode}): 앞에서부터 차례로 클리어해야 다음 스테이지·행성이 열린다.
 * 못 깬 스테이지는 자물쇠 카드, 못 간 행성은 회색 그림자와 "?"로 보이고, 이미 클리어한 스테이지는 잠그지 않는다.
 * 끄면(시연용) 전부 열려 있다.
 *
 * <p>조작: 스테이지 클릭 = 입장, ← ↑ / → ↓ = 이전·다음 스테이지, ENTER = 선택한 스테이지 입장.
 */
final class JourneyMapPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int WORLD_COUNT = 4;
    // 월드 이름·제목·색은 상단바(JavaQuestFrame)의 월드 안내도 같이 쓰므로 패키지 안에 공개한다.
    static final String[] WORLD_NAMES = {"지구", "달", "토성", "태양"};
    static final String[] WORLD_TITLES = {
        "배열과 반복으로 데이터 다루기",
        "클래스·객체·메소드와 검색",
        "여러 클래스의 역할 분담과 객체 간 연관관계",
        "상속·다형성·인터페이스"
    };
    private static final String[] TITLES = {"개념 카드", "오류 수정", "정답 수집", "코딩 보스"};
    private static final String[] SUBTITLES = {"용어 짝 맞추기", "코드 고치기", "기룡이를 좌우로 이동", "조건을 만족하는 코드"};
    /** 행성마다의 포인트 색(월드 이름표). 각 행성의 대기권·고리·코로나 빛과 같은 계열이다. */
    static final Color[] ACCENT = {
        new Color(139, 188, 255), new Color(196, 208, 250), new Color(255, 204, 147), new Color(255, 170, 140)};
    private static final Color GOLD = new Color(255, 205, 96);
    /** 길 점선의 점마다 깔리는 어두운 테두리 색 */
    private static final Color DOT_HALO = new Color(18, 22, 58, 125);
    /** 선택한 스테이지(기룡이가 서 있는 곳)를 감싸는 고리 색. 어느 행성 배경 위에서도 눈에 띄는 선명한 분홍이다. */
    private static final Color SELECT = new Color(255, 64, 160);
    private static final Color SELECT_GLOW_OUTER = new Color(255, 64, 160, 60);
    private static final Color SELECT_GLOW_INNER = new Color(255, 64, 160, 110);
    private static final Color SELECT_EDGE = new Color(255, 255, 255, 235);
    /**
     * 월드(행성)별 스테이지 카드 색 {윗면, 아랫면 그늘}. 행성 그림 위에서 또렷이 구분되면서 월드의 분위기와 어울리게 잡았다.
     * 흰 그림이 잘 보이도록 노랑 계열은 쓰지 않는다. 하단바의 현재 탭 표시에도 같은 색을 쓴다.
     */
    static final Color[][] BOX = {
        {new Color(116, 88, 224), new Color(78, 58, 168)},      // 지구: 파랑·초록 행성 위의 보라
        {new Color(48, 100, 222), new Color(30, 68, 166)},      // 달: 은은한 라벤더 행성 위의 코발트 파랑
        {new Color(16, 150, 160), new Color(8, 104, 116)},      // 토성: 베이지 줄무늬 행성 위의 청록
        {new Color(160, 56, 184), new Color(108, 34, 134)}};    // 태양: 주황 행성 위의 자주
    /** 잠긴 카드: 지금 할 수 있는 카드가 먼저 눈에 띄도록 어두운 청회색으로 가라앉힌다. */
    private static final Color LOCKED_FACE = new Color(86, 93, 138), LOCKED_SHADE = new Color(58, 64, 104);
    private static final Color LOCKED_EDGE = new Color(255, 255, 255, 110), LOCKED_LOCK = new Color(192, 200, 232);
    /** 아직 못 가는 길의 점(흐린 회색)과 그 테두리 */
    private static final Color LOCKED_DOT = new Color(150, 158, 204, 150), LOCKED_DOT_HALO = new Color(12, 14, 40, 110);

    private final LearningService service;
    private final BiConsumer<Integer, Integer> openStage;
    private final IntConsumer worldChanged;
    private final List<StageNode> nodes = new ArrayList<>();
    private final MascotMarker mascot = new MascotMarker();
    private int selectedWorld;
    private int selectedStage = 1;
    private WorldMapLayout layout;
    /**
     * 기룡이가 서 있는 길 위의 위치(길이)와 노드 기준 자리. 이동 중에는 애니메이션이 바꾼다.
     * 자리는 옆자리(side: 1 = 오른쪽, -1 = 왼쪽)와 노드 위로 올라선 정도(lift: 0 = 노드 옆, 1 = 노드 위)로 나타낸다.
     */
    private double mascotAt = -1;
    private double mascotSide = 1;
    private double mascotLift = 0;
    /** 선택한 노드에 도착했을 때 설 자리. 이웃 노드를 덜 가리는 곳을 고른다. */
    private double mascotTargetSide = 1;
    private double mascotTargetLift = 0;
    private Timer mascotTimer;
    /**
     * 잠금 모드(기본 켜짐): 켜면 앞에서부터 차례로 클리어해야 다음 스테이지·행성이 열리고, 끄면 시연용으로 전부 열린다.
     * 이미 클리어한 스테이지는 잠그지 않고 언제든 다시 할 수 있다.
     */
    private boolean lockMode = true;
    /** 지금 갈 수 있는 맨 끝 스테이지의 노드 번호(= "다음 도전", 모두 클리어했으면 마지막 노드) */
    private int progressFrontier;
    /** 데모 상태(프레임이 들고 있어 맵을 다시 열어도 유지된다). */
    private final DemoState demo;

    /**
     * 맵을 열면 기룡이는 길 순서로 아직 별을 못 얻은 첫 스테이지("다음 도전")에 선다.
     * 모두 클리어했으면 initialWorld의 1단계에 선다.
     */
    /**
     * 데모 모드: 켜면 처음엔 지구 1단계만 열려 있고(저장된 진행 기록과 상관없이), 앞으로 한 칸씩 이동하면 그 스테이지가 열린다.
     * 달 1단계로 넘어가면 달의 "?"도 자동으로 사라진다. 끄면 클리어한 만큼만 열리는 원래 규칙을 쓴다.
     */
    static final class DemoState {
        boolean on;
        /** 이동으로 열린 맨 끝 노드 번호 */
        int frontier;
        /** 마지막으로 서 있던 노드 번호 */
        int node;

        DemoState(boolean on) {
            this.on = on;
        }
    }

    JourneyMapPanel(LearningService service, int initialWorld,
                    BiConsumer<Integer, Integer> openStage, IntConsumer worldChanged) {
        this(service, initialWorld, openStage, worldChanged, new DemoState(false));
    }

    JourneyMapPanel(LearningService service, int initialWorld,
                    BiConsumer<Integer, Integer> openStage, IntConsumer worldChanged, DemoState demo) {
        this.demo = demo;
        this.service = service;

        this.openStage = openStage;
        this.worldChanged = worldChanged;
        selectedWorld = Math.max(1, Math.min(WORLD_COUNT, initialWorld));
        setLayout(null);
        setFocusable(true);
        setOpaque(true);
        setBackground(new Color(13, 19, 40));
        add(mascot);                                  // 먼저 넣은 부품이 맨 위에 그려진다.
        for (int index = 0; index < WorldMapLayout.NODE_COUNT; index++) {
            StageNode node = new StageNode(index / 4 + 1, index % 4 + 1);
            nodes.add(node);
            add(node);
        }
        final int next = firstUncleared();
        progressFrontier = next >= 0 ? next : WorldMapLayout.NODE_COUNT - 1;
        if (demo.on) {
            demo.frontier = Math.max(demo.frontier, demo.node);
            selectedWorld = demo.node / 4 + 1;
            selectedStage = demo.node % 4 + 1;
        } else if (next >= 0) {

            selectedWorld = next / 4 + 1;
            selectedStage = next % 4 + 1;
        }
        setToolTipText("");                           // 아직 못 가는 행성 위에 마우스를 올렸을 때 안내를 띄우기 위해 등록한다.
        installKeyboardNavigation();
    }

    /** 지금 선택한(기룡이가 서 있는) 월드 번호(1~4). 상단바가 처음 열 때 월드 안내를 맞추는 데 쓴다. */
    int selectedWorld() {
        return selectedWorld;
    }

    boolean isLockMode() {
        return lockMode;
    }

    /**
     * 잠금 모드를 켜고 끈다(시연용 스위치). 켤 때 기룡이가 아직 못 가는 곳에 서 있으면 "다음 도전" 스테이지로 데려온다.
     * 행성 그림, 카드, 길 표시가 바로 바뀐다.
     */
    void setLockMode(boolean on) {
        if (lockMode == on) return;
        lockMode = on;
        if (on && !isStageUnlocked(selectedWorld, selectedStage)) {
            select(frontier() / 4 + 1, frontier() % 4 + 1);
        }
        for (StageNode node : nodes) node.repaint();
        repaint();
    }

    boolean isDemoMode() {
        return demo.on;
    }

    /** 데모 모드를 켜고 끈다(시연용 스위치). 켜면 처음(지구 1단계)부터 다시 시작한다. */
    void setDemoMode(boolean on) {
        if (demo.on == on) return;
        demo.on = on;
        if (on) {
            demo.frontier = 0;
            demo.node = 0;
            select(1, 1);
        } else if (lockMode && !isStageUnlocked(selectedWorld, selectedStage)) {
            select(frontier() / 4 + 1, frontier() % 4 + 1);
        }
        for (StageNode node : nodes) node.repaint();
        repaint();
    }

    /** 지금 갈 수 있는 맨 끝 노드: 데모 중에는 이동으로 연 곳까지, 아니면 클리어한 곳 다음까지 */
    private int frontier() {
        return demo.on ? demo.frontier : progressFrontier;
    }

    /** 데모 모드에서 열려 있는 맨 끝 바로 다음 스테이지로 이동하면 그 스테이지(와 행성)를 연다. */
    private boolean unlockByMoving(int index) {
        if (!lockMode || !demo.on || index != demo.frontier + 1) return false;
        demo.frontier = index;
        for (StageNode node : nodes) node.repaint();
        repaint();
        return true;
    }

    // ================================================================
    //  선택과 이동
    // ================================================================
    private void installKeyboardNavigation() {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("RIGHT"), "nextStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("DOWN"), "nextStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("LEFT"), "previousStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("UP"), "previousStage");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ENTER"), "openStage");
        getActionMap().put("nextStage", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { moveSelection(1); }
        });
        getActionMap().put("previousStage", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { moveSelection(-1); }
        });
        getActionMap().put("openStage", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (isStageUnlocked(selectedWorld, selectedStage)) {
                    openStage.accept(selectedWorld, selectedStage);
                }
            }
        });
    }

    /** 이전(-1)·다음(+1) 스테이지로 옮긴다. 16개 스테이지가 길을 따라 한 줄로 이어져 있다. */
    private void moveSelection(int direction) {
        int next = WorldMapLayout.nodeIndex(selectedWorld, selectedStage) + direction;
        if (next < 0 || next >= WorldMapLayout.NODE_COUNT) return;
        int world = next / 4 + 1, stage = next % 4 + 1;
        if (!isStageUnlocked(world, stage) && !unlockByMoving(next)) {
            nodes.get(next).shake();                  // 잠긴 곳은 흔들려서 못 간다고 알려 준다.
            return;
        }
        select(world, stage);
    }

    private void select(int world, int stage) {
        boolean otherWorld = world != selectedWorld;
        demo.node = WorldMapLayout.nodeIndex(world, stage);
        selectedWorld = world;
        selectedStage = stage;
        if (layout != null) {
            chooseMascotSpot();
            walkTo(targetAt(), mascotTargetSide, mascotTargetLift);
        }
        repaint();
        if (otherWorld) worldChanged.accept(selectedWorld);
    }

    private double targetAt() {
        return layout.nodeAt[WorldMapLayout.nodeIndex(selectedWorld, selectedStage)];
    }

    /** 기룡이를 길을 따라 target 위치까지 걸어가게 한다. 먼 곳일수록 조금 더 오래 걸린다. */
    private void walkTo(double target, double targetSide, double targetLift) {
        if (mascotTimer != null) mascotTimer.stop();
        if (mascotAt < 0) {
            mascotAt = target;
            mascotSide = targetSide;
            mascotLift = targetLift;
            placeMascot();
            return;
        }
        final double fromAt = mascotAt, fromSide = mascotSide, fromLift = mascotLift;
        final long duration = 300 + (long) Math.min(600, Math.abs(target - fromAt) * 0.8);
        final long startedAt = System.currentTimeMillis();
        mascotTimer = new Timer(16, event -> {
            double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / (double) duration);
            double eased = 1 - Math.pow(1 - progress, 3);
            mascotAt = fromAt + (target - fromAt) * eased;
            mascotSide = fromSide + (targetSide - fromSide) * eased;
            mascotLift = fromLift + (targetLift - fromLift) * eased;
            placeMascot();
            if (progress >= 1d) mascotTimer.stop();
        });
        mascotTimer.start();
    }

    /** 월드의 스테이지가 하나라도 열려 있으면(= 앞 월드를 끝냈거나, 이미 클리어한 스테이지가 있으면) 그 월드는 열린 것이다. */
    private boolean isWorldUnlocked(int world) {
        if (!lockMode) return true;
        for (int stage = 1; stage <= 4; stage++) {
            if (isStageUnlocked(world, stage)) return true;
        }
        return false;
    }

    /**
     * 잠금 모드에서는 "지금 갈 수 있는 맨 끝"(frontier)까지의 스테이지와 이미 클리어한 스테이지만 열린다.
     * 잠금 모드를 끄면 전부 열린다.
     */
    private boolean isStageUnlocked(int world, int stage) {
        if (world < 1 || world > WORLD_COUNT || stage < 1 || stage > 4) return false;
        if (!lockMode) return true;
        if (demo.on) return WorldMapLayout.nodeIndex(world, stage) <= demo.frontier;
        return WorldMapLayout.nodeIndex(world, stage) <= progressFrontier || stageStars(world, stage) > 0;
    }

    /** 못 가는 행성의 비트가 1인 마스크(0=지구 … 3=태양) */
    private int lockedWorldMask() {
        int mask = 0;
        for (int world = 1; world <= WORLD_COUNT; world++) {
            if (!isWorldUnlocked(world)) mask |= 1 << (world - 1);
        }
        return mask;
    }

    private int stageStars(int world, int stage) {
        return stageStars(service, world, stage);
    }

    private static int stageStars(LearningService service, int world, int stage) {
        if (world > service.chapters().size()) return 0;
        List<Mission> missions = service.chapters().get(world - 1).missions();
        return stage <= missions.size() ? service.stars(missions.get(stage - 1)) : 0;
    }

    /** 길 순서로 아직 별을 못 얻은 첫 스테이지의 노드 번호(모두 클리어했으면 -1). */
    private int firstUncleared() {
        return firstUnclearedNode(service);
    }

    private static int firstUnclearedNode(LearningService service) {
        for (int index = 0; index < WorldMapLayout.NODE_COUNT; index++) {
            if (stageStars(service, index / 4 + 1, index % 4 + 1) <= 0) return index;
        }
        return -1;
    }

    /**
     * 지금 배우는 월드 번호(1~4): 맵을 열면 기룡이가 서는 곳, 곧 길 순서로 아직 클리어하지 못한 첫 스테이지의 월드.
     * 모두 클리어했으면 0. 프로그램을 켤 때 홈 화면의 월드 안내를 맵과 같은 월드로 맞추는 데 쓴다.
     */
    static int currentWorld(LearningService service) {
        final int node = firstUnclearedNode(service);
        return node < 0 ? 0 : node / 4 + 1;
    }

    /** 클리어한 스테이지 중 길에서 가장 먼 것의 노드 번호(없으면 -1). */
    private int furthestCleared() {
        for (int index = WorldMapLayout.NODE_COUNT - 1; index >= 0; index--) {
            if (stageStars(index / 4 + 1, index % 4 + 1) > 0) return index;
        }
        return -1;
    }

    // ================================================================
    //  배치
    // ================================================================
    @Override
    public void doLayout() {
        final int w = getWidth(), h = getHeight();
        if (w < 8 || h < 8) return;
        if (layout == null || layout.w != Math.max(64, w) || layout.h != Math.max(64, h)) {
            layout = new WorldMapLayout(w, h);
        }
        for (StageNode node : nodes) node.place(layout);
        chooseMascotSpot();
        if (mascotTimer == null || !mascotTimer.isRunning()) {
            mascotAt = targetAt();
            mascotSide = mascotTargetSide;
            mascotLift = mascotTargetLift;
        }
        placeMascot();
    }

    /**
     * 길 위 at 지점의 노드 곁에 서 있는 기룡이의 자리. 화면 밖으로 나가지 않게 맞춘다.
     * lift가 0이면 노드 옆(side 1 = 오른쪽, -1 = 왼쪽)에, 1이면 노드 위(윗면에 발을 얹고)에 선다.
     * 노드 위에서는 side가 노드 가운데에서 얼마나 비껴 설지(-1 = 조금 왼쪽, 0 = 가운데, 1 = 조금 오른쪽)를 뜻한다.
     */
    private Rectangle mascotRect(double at, double side, double lift) {
        Point2D.Double p = layout.pointAt(at);
        double size = layout.nodeSize;
        int width = (int) Math.round(size * 0.95);
        int height = (int) Math.round(width * 125.0 / 76.0);
        double beside = side * (size * 0.52 + width / 2.0);
        double above = side * 0.10 * size;
        double feet = p.y + size * 0.20 * (1 - lift) + (-size * 0.36) * lift;
        double x = p.x + beside * (1 - lift) + above * lift - width / 2.0;
        double y = feet - height;
        x = Math.max(4, Math.min(getWidth() - 4 - width, x));
        if (y < 4) y = 4;
        return new Rectangle((int) Math.round(x), (int) Math.round(y), width, height);
    }

    /**
     * 선택한 노드의 오른쪽 옆, 왼쪽 옆, 위 중에서 다른 노드(와 자기 노드)를 가장 덜 가리는 자리를 고른다.
     * 옆자리가 비슷하면 오른쪽을 쓰고, 노드 위는 양옆이 다른 노드에 걸릴 때(길이 ∪자로 꺾이는 곳의 나란한 두 노드 등)만 쓴다.
     * 두 노드 사이 빈틈에 서면 어느 노드에 서 있는지 알 수 없고 길도 가리기 때문이다.
     */
    private void chooseMascotSpot() {
        final int selectedIndex = WorldMapLayout.nodeIndex(selectedWorld, selectedStage);
        final double at = layout.nodeAt[selectedIndex];
        final Rectangle rightArea = mascotRect(at, 1, 0), leftArea = mascotRect(at, -1, 0);
        final double right = mascotCover(rightArea, selectedIndex, false) + betweenPenalty(rightArea, selectedIndex);
        final double left = mascotCover(leftArea, selectedIndex, false) + betweenPenalty(leftArea, selectedIndex) + 1;
        // 노드 위에서는 발이 선택한 노드의 윗면에 살짝 닿는 것이 정상이라 그만큼의 겹침은 세지 않는다.
        // (화면 위쪽 끝에서 기룡이가 밀려 내려와 노드 번호를 가리게 되면 그 초과분은 크게 센다.)
        // 노드 위 자리는 조금 왼쪽·가운데·조금 오른쪽 중에서 고른다(별 배지가 오른쪽 위에 있어 왼쪽을 먼저 쓴다).
        final double s = layout.nodeSize;
        final Rectangle2D selected = new Rectangle2D.Double(
                layout.nodes[selectedIndex].x - s / 2, layout.nodes[selectedIndex].y - s / 2, s, s);
        double top = Double.MAX_VALUE, topSide = 0;
        for (int step = 0; step < 3; step++) {
            final double candidate = step - 1;                       // -1, 0, 1
            final Rectangle area = mascotRect(at, candidate, 1);
            final Rectangle2D self = selected.createIntersection(area);
            final double selfArea = self.isEmpty() ? 0 : self.getWidth() * self.getHeight();
            final double allowed = area.width * (0.14 * s + 2);
            final double cover = mascotCover(area, selectedIndex, true) + 3 * Math.max(0, selfArea - allowed)
                    + 0.045 * s * s + step * 0.5;
            if (cover < top) {
                top = cover;
                topSide = candidate;
            }
        }
        if (top < right && top < left) {
            mascotTargetSide = topSide;
            mascotTargetLift = 1;
        } else {
            mascotTargetSide = left < right ? -1 : 1;
            mascotTargetLift = 0;
        }
    }

    /**
     * 기룡이가 선택한 노드와 같은 높이의 이웃 노드 사이 빈틈에 서면 어느 노드에 서 있는지 헷갈리고 이음 길도 가려서 벌점을 준다.
     * (길이 ∪자로 꺾이는 곳의 나란한 두 노드: 창이 넓어 빈틈이 넉넉해도 기룡이가 거의 움직이지 않는 것처럼 보인다.)
     */
    private double betweenPenalty(Rectangle area, int selectedIndex) {
        final double s = layout.nodeSize;
        final Point2D.Double me = layout.nodes[selectedIndex];
        final double cx = area.getCenterX();
        if (Math.abs(cx - me.x) <= 0.3 * s) return 0;
        double penalty = 0;
        for (int j = 0; j < WorldMapLayout.NODE_COUNT; j++) {
            if (j == selectedIndex) continue;
            final Point2D.Double other = layout.nodes[j];
            if (Math.abs(other.y - me.y) >= 0.6 * s || Math.abs(other.x - me.x) >= 2.6 * s) continue;
            if ((cx - me.x) * (cx - other.x) < 0) penalty += 0.25 * s * s;
        }
        return penalty;
    }

    private double mascotCover(Rectangle area, int selectedIndex, boolean skipSelected) {
        final double s = layout.nodeSize;
        double cover = 0;
        for (int i = 0; i < WorldMapLayout.NODE_COUNT; i++) {
            if (skipSelected && i == selectedIndex) continue;
            Rectangle2D node = new Rectangle2D.Double(layout.nodes[i].x - s / 2, layout.nodes[i].y - s / 2, s, s);
            Rectangle2D overlap = node.createIntersection(area);
            if (overlap.isEmpty()) continue;
            cover += overlap.getWidth() * overlap.getHeight() * (i == selectedIndex ? 3 : 1);
        }
        return cover;
    }

    private void placeMascot() {
        if (layout == null || mascotAt < 0) return;
        mascot.setChapter(selectedWorld);
        mascot.setBounds(mascotRect(mascotAt, mascotSide, mascotLift));
    }

    // ================================================================
    //  그리기
    // ================================================================
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        final int w = getWidth(), h = getHeight();
        if (w < 8 || h < 8) return;
        if (layout == null || layout.w != Math.max(64, w) || layout.h != Math.max(64, h)) {
            layout = new WorldMapLayout(w, h);
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        CosmosArt.drawWorld(g, this, w, h, lockedWorldMask());      // 못 가는 행성은 회색 그림자 + "?"
        paintPath(g);
        g.dispose();
    }

    /** 아직 못 가는 행성(잠금 모드)에 마우스를 올리면 어떻게 열리는지 알려 준다. 카드 위에서는 카드 자신의 안내가 뜬다. */
    @Override
    public String getToolTipText(MouseEvent event) {
        if (layout == null || !lockMode) return null;
        for (int i = 1; i < layout.orbs.length; i++) {
            CosmosArt.Orb orb = layout.orbs[i];
            if (Math.hypot(event.getX() - orb.cx, event.getY() - orb.cy) <= orb.r && !isWorldUnlocked(i + 1)) {
                return "아직 갈 수 없는 행성 · %s 월드를 먼저 클리어하세요".formatted(WORLD_NAMES[i - 1]);
            }
        }
        return null;
    }

    private static double clamp(double value, double low, double high) {
        return value < low ? low : (value > high ? high : value);
    }

    /** 길의 from~to 구간만 따로 만든 선 */
    private Path2D.Double slice(double from, double to) {
        Path2D.Double part = new Path2D.Double();
        if (to <= from) return part;
        Point2D.Double start = layout.pointAt(from);
        part.moveTo(start.x, start.y);
        for (double[] q : layout.polyline) {
            if (q[2] > from && q[2] < to) part.lineTo(q[0], q[1]);
        }
        Point2D.Double end = layout.pointAt(to);
        part.lineTo(end.x, end.y);
        return part;
    }

    /**
     * 행성 사이를 잇는 길: 넓은 반투명 띠 위에 점선을 얹는다.
     * 클리어한 구간은 금빛, 갈 수 있는 나머지는 크림색, 잠긴 스테이지로 이어지는 구간(잠금 모드)은 흐린 회색이다.
     */
    private void paintPath(Graphics2D g) {
        final double u = layout.u;
        final float wide = (float) clamp(0.034 * u, 14, 26);
        final float core = (float) clamp(0.0095 * u, 4, 7);
        final double total = layout.totalLength();
        final double[] at = layout.nodeAt;
        // 금빛 구간: 잠금 모드에서는 처음부터 끊김 없이 클리어한 곳까지, 끄면 가장 멀리 클리어한 곳까지(예전과 같다).
        final int firstUncleared = firstUncleared();
        final int prefix = firstUncleared < 0 ? WorldMapLayout.NODE_COUNT - 1 : firstUncleared - 1;
        final int doneNode = lockMode ? (demo.on ? Math.min(prefix, demo.frontier) : prefix) : furthestCleared();
        final double doneTo = doneNode < 0 ? 0 : at[doneNode];

        // 잠긴 스테이지가 차지하는 길 구간(앞뒤 이웃 노드와의 한가운데까지)을 모은다.
        final List<double[]> dim = new ArrayList<>();
        if (lockMode) {
            for (int i = 0; i < WorldMapLayout.NODE_COUNT; i++) {
                if (isStageUnlocked(i / 4 + 1, i % 4 + 1)) continue;
                final double from = i == 0 ? 0 : (at[i - 1] + at[i]) / 2;
                final double to = i == WorldMapLayout.NODE_COUNT - 1 ? total : (at[i] + at[i + 1]) / 2;
                if (!dim.isEmpty() && from <= dim.get(dim.size() - 1)[1] + 1e-6) dim.get(dim.size() - 1)[1] = to;
                else dim.add(new double[]{from, to});
            }
        }

        g.setStroke(new BasicStroke(wide, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(236, 230, 255, 56));
        g.draw(layout.path);
        if (doneTo > 0) {
            g.setStroke(new BasicStroke(wide * 0.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 205, 96, 64));
            g.draw(slice(0, doneTo));
        }

        // 점선: 길이 0에 가까운 선을 둥근 끝으로 찍어 동글동글한 점이 된다. 구간이 달라도 점은 같은 간격으로 이어진다.
        // 점마다 어두운 테두리를 한 겹 먼저 깔아, 밝은 달 위나 줄무늬 위에서도 점이 또렷이 보이게 한다.
        final float period = core * 2.1f + 0.01f;
        drawDots(g, 0, doneTo, core, core, period, DOT_HALO, GOLD);
        final Color cream = new Color(255, 249, 232, 245);
        double cursor = doneTo;
        for (double[] range : dim) {
            if (range[1] <= cursor) continue;
            final double from = Math.max(cursor, range[0]);
            drawDots(g, cursor, from, core, core, period, DOT_HALO, cream);             // 잠긴 곳 앞까지는 크림색
            drawDots(g, from, range[1], core, core * 0.85f, period, LOCKED_DOT_HALO, LOCKED_DOT);
            cursor = range[1];
        }
        drawDots(g, cursor, total, core, core, period, DOT_HALO, cream);
    }

    /** 길의 from~to 구간에 점선을 찍는다: 점마다 haloColor 테두리를 먼저 깔고 dotColor 점을 얹는다. 점 간격은 core 기준이다. */
    private void drawDots(Graphics2D g, double from, double to, float core, float dotWidth, float period, Color haloColor, Color dotColor) {
        if (to - from < 0.5) return;
        final Path2D.Double part = slice(from, to);
        final float phase = (float) (from % period);
        g.setColor(haloColor);
        g.setStroke(dots(dotWidth + 3.6f, core, phase));
        g.draw(part);
        g.setColor(dotColor);
        g.setStroke(dots(dotWidth, core, phase));
        g.draw(part);
    }

    /** 점선 한 가지: 굵기 width의 동글동글한 점을 core 기준 간격으로 찍는다(phase = 시작 위치 어긋남). */
    private static BasicStroke dots(float width, float core, float phase) {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{0.01f, core * 2.1f}, phase);
    }

    // ================================================================
    //  스테이지 노드
    // ================================================================
    private final class StageNode extends JButton {
        private static final long serialVersionUID = 1L;
        /**
         * 노드를 그리는 기준 도화지 안의 위치(88x88 기준 단위)와 도화지 한 변(SIDE).
         * 별 배지, 떠오름, 선택 고리의 번지는 빛이 잘리지 않게 여백을 둔다.
         */
        private static final int PAD_X = 12, PAD_Y = 14, SIDE = 112;
        /** 카드 안 그림이 놓이는 칸의 한 변(기준 단위; 카드 윗면은 74). 그림은 이 칸의 70%쯤을 채운다. */
        private static final double ICON = 56;
        private final int world, stage;
        private double unit = 1;
        private float hoverAmount;
        private Timer hoverTimer;
        /** 잠긴 카드를 눌렀을 때 흔들리는 진행도(0~1, 1이면 멈춤) */
        private double shakeProgress = 1;
        private Timer shakeTimer;

        StageNode(int world, int stage) {
            this.world = world;
            this.stage = stage;
            setToolTipText("%s %d단계 · %s · %s".formatted(WORLD_NAMES[world - 1], stage, TITLES[stage - 1], SUBTITLES[stage - 1]));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);                      // 클릭해도 키보드 이동이 끊기지 않게 지도 쪽이 포커스를 유지한다.
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(event -> {
                if (!isStageUnlocked(world, stage)) {
                    if (unlockByMoving(WorldMapLayout.nodeIndex(world, stage))) {
                        select(world, stage);         // 데모: 바로 다음 스테이지는 이동만 한다(열리고 기룡이가 걸어간다).
                        return;
                    }
                    shake();
                          // 잠긴 카드는 열리지 않고 흔들려서 못 간다고 알려 준다.
                    return;
                }
                select(world, stage);
                openStage.accept(world, stage);
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent event) { animateHover(true); }
                @Override public void mouseExited(MouseEvent event) { animateHover(false); }
            });
        }

        /** 잠긴 카드는 무엇을 먼저 해야 열리는지(지금 갈 수 있는 맨 끝 스테이지)를 알려 준다. */
        @Override
        public String getToolTipText() {
            if (isStageUnlocked(world, stage)) return super.getToolTipText();
            if (demo.on) return "잠김 · 앞 단계부터 한 칸씩 이동하면 열려요";
            return "잠김 · %s %d단계를 먼저 클리어하세요".formatted(WORLD_NAMES[progressFrontier / 4], progressFrontier % 4 + 1);
        }

        /** 좌우로 짧게 흔들린다(0.34초). */
        void shake() {
            if (shakeTimer != null) shakeTimer.stop();
            final long startedAt = System.currentTimeMillis();
            shakeProgress = 0;
            shakeTimer = new Timer(16, event -> {
                shakeProgress = Math.min(1d, (System.currentTimeMillis() - startedAt) / 340d);
                repaint();
                if (shakeProgress >= 1d) shakeTimer.stop();
            });
            shakeTimer.start();
        }

        /** 노드 한 변이 layout.nodeSize가 되도록(74 단위) 크기를 맞추고 중심을 길 위 노드 위치에 둔다. */
        void place(WorldMapLayout map) {
            unit = map.nodeSize / 74.0;
            Point2D.Double center = map.nodes[WorldMapLayout.nodeIndex(world, stage)];
            int side = (int) Math.ceil(SIDE * unit);
            setBounds((int) Math.round(center.x - (PAD_X + 44) * unit), (int) Math.round(center.y - (PAD_Y + 40) * unit), side, side);
        }

        /** 둥근 사각 노드 부분에서만 클릭을 받는다(여백은 아래 그림을 가리지 않게 통과). */
        @Override
        public boolean contains(int x, int y) {
            double ux = x / unit - PAD_X, uy = y / unit - PAD_Y;
            return ux >= 7 && ux <= 81 && uy >= 3 && uy <= 83;
        }

        private void animateHover(boolean hovering) {
            if (hoverTimer != null) hoverTimer.stop();
            final float start = hoverAmount, end = hovering ? 1f : 0f;
            final long startedAt = System.currentTimeMillis();
            hoverTimer = new Timer(16, event -> {
                double progress = Math.min(1d, (System.currentTimeMillis() - startedAt) / 150d);
                double eased = 1 - Math.pow(1 - progress, 3);
                hoverAmount = (float) (start + (end - start) * eased);
                repaint();
                if (progress >= 1d) hoverTimer.stop();
            });
            hoverTimer.start();
        }

        /**
         * 카드 가운데에 게임 유형을 나타내는 단순한 흰색 그림을 그린다(1 카드 두 장·2 벌레·3 바구니·4 왕관).
         * 카드 그늘 색의 그림자를 살짝 깔아 떠 보이게 한다.
         */
        private void paintIcon(Graphics2D g, Color shade) {
            final Color drop = new Color(shade.getRed(), shade.getGreen(), shade.getBlue(), 150);
            StageIcons.draw(g, stage, 44 - ICON / 2.0, 40 - ICON / 2.0 - 1, ICON, Color.WHITE, drop, 2.5);
        }

        /** 카드 오른쪽 위에 얻은 별 개수(1~3)를 보여 주는 금빛 알약. 행성 위에서도 읽히도록 흰 테두리를 두르고 별을 크게 그린다. */
        private void paintStars(Graphics2D g, int count) {
            final String text = "★".repeat(count);
            final Font font = Theme.font("★", Font.BOLD, 12);
            final FontMetrics metrics = g.getFontMetrics(font);
            final int width = Math.max(26, metrics.stringWidth(text) + 10), height = 20, x = 90 - width, y = -5;
            g.setColor(Color.WHITE);
            g.fillRoundRect(x - 2, y - 2, width + 4, height + 4, 15, 15);
            g.setColor(new Color(255, 205, 80));
            g.fillRoundRect(x, y, width, height, 12, 12);
            g.setColor(new Color(122, 74, 10));
            g.setFont(font);
            g.drawString(text, x + (width - metrics.stringWidth(text)) / 2, y + (height + metrics.getAscent() - metrics.getDescent()) / 2);
        }

        /** 선택한 노드를 감싸는 분홍 고리: 번지는 빛 두 겹 + 흰 가는 선 + 분홍 굵은 선. */
        private void paintSelection(Graphics2D g) {
            g.setColor(SELECT_GLOW_OUTER);
            g.fillRoundRect(-8, -8, 104, 104, 46, 46);
            g.setColor(SELECT_GLOW_INNER);
            g.fillRoundRect(-4, -4, 96, 96, 40, 40);
            g.setStroke(new BasicStroke(2f));
            g.setColor(SELECT_EDGE);
            g.drawRoundRect(-3, -3, 94, 94, 40, 40);
            g.setStroke(new BasicStroke(4.5f));
            g.setColor(SELECT);
            g.drawRoundRect(0, 0, 88, 88, 35, 35);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            // 88x88 기준 단위로 그린 뒤 실제 크기에 맞게 배율을 곱한다.
            g.scale(unit, unit);
            final double shakeX = shakeProgress >= 1 ? 0 : Math.sin(shakeProgress * Math.PI * 6) * 5 * (1 - shakeProgress);
            g.translate(PAD_X + shakeX, PAD_Y - 5 * hoverAmount);
            final boolean locked = !isStageUnlocked(world, stage);
            final int stars = locked ? 0 : stageStars(world, stage);
            final boolean selected = world == selectedWorld && stage == selectedStage;
            final Color[] box = BOX[world - 1];
            final Color face = locked ? LOCKED_FACE : box[0];
            final Color shade = locked ? LOCKED_SHADE : box[1];
            if (selected) paintSelection(g);
            g.setColor(shade);
            g.fillRoundRect(7, 9, 74, 74, 28, 28);
            g.setColor(face);
            g.fillRoundRect(7, 3, 74, 74, 28, 28);
            g.setColor(locked ? LOCKED_EDGE : Color.WHITE);
            g.setStroke(new BasicStroke(5));
            g.drawRoundRect(8, 4, 72, 72, 27, 27);
            if (locked) {
                // 자물쇠: 윗부분 고리(활 모양)와 채운 몸통
                g.setColor(LOCKED_LOCK);
                g.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawArc(35, 18, 18, 26, 0, 180);
                g.setStroke(new BasicStroke(1f));
                g.fillRoundRect(30, 36, 28, 22, 8, 8);
            } else {
                paintIcon(g, shade);
            }
            if (stars > 0) paintStars(g, Math.min(stars, 3));
            g.dispose();
        }
    }

    // ================================================================
    //  기룡이
    // ================================================================
    private static final class MascotMarker extends JPanel {
        private static final long serialVersionUID = 1L;
        private int chapter = 1;

        MascotMarker() {
            setOpaque(false);
        }

        void setChapter(int chapter) {
            if (this.chapter != chapter) {
                this.chapter = chapter;
                repaint();
            }
        }

        /** 기룡이는 그림일 뿐이라 클릭은 아래의 스테이지 노드로 통과시킨다. */
        @Override
        public boolean contains(int x, int y) {
            return false;
        }

        private transient BufferedImage scaled;
        private int scaledChapter, scaledWidth, scaledHeight;

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            BufferedImage source = Theme.characterImage(chapter);
            if (source == null) {
                Theme.drawCharacter(g, chapter, 0, 0, getWidth(), getHeight());
                g.dispose();
                return;
            }
            // 원본(수백~천 픽셀)을 작게 한 번에 줄이면 가장자리가 지글거리므로, 화면 해상도에 맞춰 절반씩 줄여 한 번만 만들어 둔다.
            final double device = Math.max(1.0, Math.abs(g.getTransform().getScaleX()));
            final double fit = Math.min(getWidth() * device / source.getWidth(), getHeight() * device / source.getHeight());
            final int width = Math.max(1, (int) Math.round(source.getWidth() * fit));
            final int height = Math.max(1, (int) Math.round(source.getHeight() * fit));
            if (scaled == null || scaledChapter != chapter || scaledWidth != width || scaledHeight != height) {
                scaled = smoothScale(source, width, height);
                scaledChapter = chapter;
                scaledWidth = width;
                scaledHeight = height;
            }
            g.translate((getWidth() - width / device) / 2, (getHeight() - height / device) / 2);
            g.scale(1 / device, 1 / device);
            g.drawImage(scaled, 0, 0, null);
            g.dispose();
        }

        private static BufferedImage smoothScale(BufferedImage source, int width, int height) {
            BufferedImage current = source;
            int w = source.getWidth(), h = source.getHeight();
            while (w / 2 >= width && h / 2 >= height) {
                w /= 2;
                h /= 2;
                BufferedImage half = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = half.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(current, 0, 0, w, h, null);
                g.dispose();
                current = half;
            }
            BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(current, 0, 0, width, height, null);
            g.dispose();
            return out;
        }
    }
}
