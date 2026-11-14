package keywordfall;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.function.LongSupplier;
import teamapi.v1.Game;
import teamapi.v1.GameResult;
import teamapi.v1.GameService;
import teamapi.v1.GameStatus;
import teamapi.v1.GameType;
import teamapi.v1.Question;

/**
 * 단어 낙하 게임(FALLING_ANSWER) 백엔드. 한 판에 주제가 하나 정해지고, 위에서 자바 관련 단어가 떨어진다.
 * 주제에 맞는 단어(정답)에 닿으면 점수를 얻고, 맞지 않는 단어(오답)에 닿으면 체력이 깎인다.
 *
 * <p>한 판은 시작할 때 정답 {@value #CORRECT_COUNT}개 + 오답 {@value #WRONG_COUNT}개의 순서가 확정된다.
 * 챕터별 주제 이름, 정답 단어 그룹, 오답 단어 그룹은 txt(KeywordBank)에서 정해진다.
 *
 * <p>GameService의 문제 풀이용 메서드(submitAnswer, nextQuestion, getExplanation)는 쓰지 않으며
 * UnsupportedOperationException을 던진다. 대신 {@link #setMoveDirection}, {@link #getState}를 쓴다.
 * 상태는 요청이 올 때 시계 기준으로 10ms 단위 시뮬레이션을 진행해 갱신한다.
 *
 * <p>끝나는 조건(모두 FINISHED): 체력 소진, 모든 아이템이 지나감, 제한시간 도달.
 * 결과 매핑: 정답 수 = 받은 정답 아이템, 출제 수 = 정답 아이템 수, 답변 수 = 받았거나 놓친 정답 아이템.
 */
public final class KeywordFallManager implements GameService {

    static final GameType GAME_TYPE = GameType.FALLING_ANSWER;

    // ---- 임시 규칙 값 (팀 합의 후 조정) ----
    public static final int FIELD_WIDTH = 1000;
    public static final int FIELD_HEIGHT = 400;
    static final int PLAYER_RADIUS = 14;
    static final int ITEM_RADIUS = 22;
    static final double PLAYER_SPEED = 530.0;      // 초당 이동 픽셀
    static final double SPEED_SCALE = 0.55;         // 낙하 속도 배율(1.0 = 기준 속도)
    static final int CORRECT_COUNT = 10;           // 한 판의 정답 아이템 수
    static final int WRONG_COUNT = 10;             // 한 판의 오답 아이템 수
    static final int POINTS_PER_CATCH = 10;        // 정답 하나당 원점수
    static final int MAX_HEALTH = 3;
    static final long DEFAULT_LIMIT_MILLIS = 60_000L;
    static final long STEP_MILLIS = 10L;
    static final long FIRST_SPAWN_MILLIS = 800L;
    static final double MIN_X_GAP = 90.0;          // 연속 아이템의 최소 가로 간격(읽기 쉽게)
    static final int CHAR_WIDTH_ESTIMATE = 11;     // 영문·숫자·기호 글자 하나의 폭 추정(px). 화면 글꼴이 더 넓으면 키운다.
    static final int WIDE_CHAR_WIDTH_ESTIMATE = 18; // 한글 등 넓은 글자 하나의 폭 추정(px)
    static final int LABEL_EDGE_PADDING = 13;      // 글자 상자 안쪽 여백 + 가장자리 여유(px)

    private final PlayerAccess access;
    private final ResultRecorder recorder;
    private final KeywordBank bank;
    private final LongSupplier clock;
    private final long limitMillis;
    private final long seed;
    private final boolean fixedSeed;

    private final Map<String, Session> sessions = new HashMap<>();
    private final Map<String, GameResult> endedResults = new HashMap<>();
    private String activeGameId;

    public KeywordFallManager(PlayerAccess access, ResultRecorder recorder, KeywordBank bank) {
        this(access, recorder, bank, System::currentTimeMillis, DEFAULT_LIMIT_MILLIS, 0, false);
    }

    /** 테스트용: 시계, 제한시간, 난수 시드를 지정할 수 있다. */
    KeywordFallManager(PlayerAccess access, ResultRecorder recorder, KeywordBank bank,
                       LongSupplier clock, long limitMillis, long seed, boolean fixedSeed) {
        this.access = Objects.requireNonNull(access);
        this.recorder = Objects.requireNonNull(recorder);
        this.bank = Objects.requireNonNull(bank);
        this.clock = Objects.requireNonNull(clock);
        if (limitMillis < 1000) {
            throw new IllegalArgumentException("제한시간은 1초 이상이어야 합니다.");
        }
        this.limitMillis = limitMillis;
        this.seed = seed;
        this.fixedSeed = fixedSeed;
    }

    // ---- GameService ----

    @Override
    public synchronized Game startGame(String userId, int chapterId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("사용자 ID가 비어 있습니다.");
        }
        if (!access.isLoggedInAs(userId)) {
            throw new IllegalStateException("로그인된 사용자와 일치하지 않습니다.");
        }
        if (!access.isUnlocked(userId, chapterId)) {
            throw new IllegalStateException("잠긴 챕터입니다: " + chapterId);
        }
        if (activeGameId != null) {
            throw new IllegalStateException("이미 진행 중인 게임이 있습니다.");
        }
        String title = bank.chapterTitle(chapterId); // 규칙이 없는 챕터는 IllegalArgumentException
        Random rnd = fixedSeed ? new Random(seed) : new Random();
        Session s = new Session(UUID.randomUUID().toString(), userId, chapterId, title,
                buildPlan(bank, chapterId, rnd), clock.getAsLong());
        sessions.put(s.gameId, s);
        activeGameId = s.gameId;
        return snapshot(s);
    }

    @Override
    public synchronized Game getGame(String gameId) {
        Session s = session(gameId);
        advance(s);
        return snapshot(s);
    }

    /** 이 게임은 문제가 없으므로 항상 null. */
    @Override
    public synchronized Question getCurrentQuestion(String gameId) {
        session(gameId);
        return null;
    }

    @Override
    public boolean submitAnswer(String gameId, String questionId, String userInput) {
        throw new UnsupportedOperationException("실시간 게임입니다. setMoveDirection을 사용하세요.");
    }

    @Override
    public String getExplanation(String gameId) {
        throw new UnsupportedOperationException("이 게임에는 해설이 없습니다.");
    }

    @Override
    public Question nextQuestion(String gameId) {
        throw new UnsupportedOperationException("이 게임에는 다음 문제가 없습니다.");
    }

    @Override
    public synchronized GameResult endGame(String gameId) throws IOException {
        Session s = session(gameId);
        advance(s);
        if (s.status == GameStatus.ABORTED) {
            throw new IllegalStateException("중단된 게임은 정상 종료할 수 없습니다.");
        }
        if (s.status != GameStatus.FINISHED) {
            throw new IllegalStateException("아직 종료되지 않은 게임입니다. 상태: " + s.status);
        }
        GameResult existing = endedResults.get(gameId);
        if (existing != null) {
            return existing;
        }
        GameResult result = buildResult(s, false);
        recorder.save(result); // 실패하면 예외가 전파되고 같은 gameId로 재시도할 수 있다.
        endedResults.put(gameId, result);
        releaseIfActive(gameId);
        return result;
    }

    @Override
    public synchronized GameResult abortGame(String gameId) throws IOException {
        Session s = session(gameId);
        if (s.status == GameStatus.FINISHED) {
            throw new IllegalStateException("정상 종료된 게임은 중단할 수 없습니다.");
        }
        GameResult existing = endedResults.get(gameId);
        if (existing != null) {
            return existing;
        }
        advance(s);
        if (s.status == GameStatus.FINISHED) { // 중단 직전에 이미 끝난 경우는 정상 종료로 본다.
            throw new IllegalStateException("정상 종료된 게임은 중단할 수 없습니다.");
        }
        GameResult result = buildResult(s, true);
        recorder.save(result); // 저장 실패 시 상태를 바꾸지 않아 재시도 가능하다.
        s.status = GameStatus.ABORTED;
        endedResults.put(gameId, result);
        releaseIfActive(gameId);
        return result;
    }

    // ---- 확장 메서드 (실시간 조작) ----

    /** 이동 방향 설정: -1 왼쪽, 0 정지, 1 오른쪽. 키를 누르고/뗄 때 호출한다. */
    public synchronized void setMoveDirection(String gameId, int direction) {
        Session s = session(gameId);
        advance(s); // 방향을 바꾸기 전까지의 시간은 이전 방향으로 반영한다.
        if (s.status != GameStatus.PLAYING) {
            throw new IllegalStateException("진행 중인 게임이 아닙니다. 상태: " + s.status);
        }
        s.direction = Integer.signum(direction);
    }

    /** 화면 그리기용 상태. 화면 타이머(약 16ms)에서 호출한다. */
    public synchronized KeywordFallState getState(String gameId) {
        Session s = session(gameId);
        advance(s);
        List<KeywordFallState.ItemView> views = new ArrayList<>();
        for (Item it : s.active) {
            views.add(new KeywordFallState.ItemView(it.label, it.x, it.y, ITEM_RADIUS));
        }
        KeywordFallState.CatchEvent ev = s.lastEvent == null ? null
                : new KeywordFallState.CatchEvent(s.lastEvent.correct, s.lastEvent.label, s.lastEvent.atMillis);
        return new KeywordFallState(FIELD_WIDTH, FIELD_HEIGHT, s.playerX, playerY(), PLAYER_RADIUS,
                views, s.title, Math.max(0, s.health), MAX_HEALTH,
                s.score, totalScore(), s.caughtCorrect, CORRECT_COUNT,
                s.simMillis, limitMillis, ev);
    }

    // ---- 한 판의 아이템 순서 만들기 ----

    /** 한 판에 나올 아이템(정답 10 + 오답 10)의 순서, 가로 위치, 등장 시각을 시작 시점에 확정한다. */
    static List<PlanEntry> buildPlan(KeywordBank bank, int chapterId, Random rnd) {
        List<PlanEntry> picks = new ArrayList<>();
        for (String w : pick(bank.correctWords(chapterId), CORRECT_COUNT, rnd)) {
            picks.add(new PlanEntry(w, true, 0, 0));
        }
        for (String w : pick(bank.wrongWords(chapterId), WRONG_COUNT, rnd)) {
            picks.add(new PlanEntry(w, false, 0, 0));
        }
        List<PlanEntry> ordered = arrange(picks, rnd);

        List<PlanEntry> plan = new ArrayList<>();
        long at = FIRST_SPAWN_MILLIS;
        double prevX = -1000;
        for (int i = 0; i < ordered.size(); i++) {
            PlanEntry p = ordered.get(i);
            double x = pickX(rnd, prevX, labelHalfWidth(p.label));
            plan.add(new PlanEntry(p.label, p.correct, at, x));
            prevX = x;
            at += spawnInterval(i);
        }
        return plan;
    }

    /**
     * 풀에서 서로 다른 단어 n개를 뽑는다. 한 판에서 같은 단어가 두 번 나오지 않는다.
     * 풀이 n보다 작으면 중복 없이 뽑을 수 없으므로 예외를 던진다(데이터는 KeywordBank.load가 미리 검사한다).
     */
    static List<String> pick(List<String> pool, int n, Random rnd) {
        if (pool.size() < n) {
            throw new IllegalArgumentException("단어가 부족합니다: " + pool.size() + "개 < " + n + "개");
        }
        List<String> deck = new ArrayList<>(pool);
        Collections.shuffle(deck, rnd);
        return new ArrayList<>(deck.subList(0, n));
    }

    /**
     * 아이템 순서를 무작위로 섞되, 같은 단어가 연달아 나오지 않게 한다.
     * 섞은 뒤 검사해서 연속이 있으면 다시 섞고, 여러 번 실패하면 남은 개수가 많은 단어부터 놓는 방식으로 만든다.
     */
    static List<PlanEntry> arrange(List<PlanEntry> picks, Random rnd) {
        for (int attempt = 0; attempt < 100; attempt++) {
            List<PlanEntry> shuffled = new ArrayList<>(picks);
            Collections.shuffle(shuffled, rnd);
            if (!hasAdjacentSameLabel(shuffled)) {
                return shuffled;
            }
        }
        List<PlanEntry> remaining = new ArrayList<>(picks);
        Collections.shuffle(remaining, rnd);
        List<PlanEntry> out = new ArrayList<>();
        String prev = null;
        while (!remaining.isEmpty()) {
            Map<String, Integer> count = new HashMap<>();
            for (PlanEntry p : remaining) {
                count.merge(p.label, 1, Integer::sum);
            }
            PlanEntry best = null;
            int bestCount = -1;
            for (PlanEntry p : remaining) {
                if (!p.label.equals(prev) && count.get(p.label) > bestCount) {
                    best = p;
                    bestCount = count.get(p.label);
                }
            }
            if (best == null) {
                best = remaining.get(0); // 모두 같은 단어뿐인 경우처럼 피할 수 없을 때
            }
            remaining.remove(best);
            out.add(best);
            prev = best.label;
        }
        return out;
    }

    private static boolean hasAdjacentSameLabel(List<PlanEntry> list) {
        for (int i = 1; i < list.size(); i++) {
            if (list.get(i).label.equals(list.get(i - 1).label)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 단어가 화면 좌우로 차지하는 절반 폭(픽셀)의 보수적 추정. 영문/숫자/기호는 글자당
     * {@value #CHAR_WIDTH_ESTIMATE}px, 한글 등 넓은 글자는 {@value #WIDE_CHAR_WIDTH_ESTIMATE}px
     * (16px 고정폭 글꼴 기준)로 계산하고 여백을 더한다. 아이템의 가로 중심은 이 값 이상 가장자리에서 떨어진다.
     */
    static int labelHalfWidth(String label) {
        int width = 0;
        for (int i = 0; i < label.length(); i++) {
            width += label.charAt(i) < 0x80 ? CHAR_WIDTH_ESTIMATE : WIDE_CHAR_WIDTH_ESTIMATE;
        }
        return Math.max(ITEM_RADIUS, width / 2 + LABEL_EDGE_PADDING);
    }

    private static double pickX(Random rnd, double prevX, int halfWidth) {
        double min = halfWidth;
        double max = FIELD_WIDTH - halfWidth;
        double x = min + rnd.nextDouble() * (max - min);
        for (int tries = 0; tries < 8 && Math.abs(x - prevX) < MIN_X_GAP; tries++) {
            x = min + rnd.nextDouble() * (max - min);
        }
        return x;
    }

    /** 뒤로 갈수록 짧아지는 등장 간격(ms). */
    static long spawnInterval(int index) {
        return Math.max(900L, 1600L - 40L * index);
    }

    /**
     * 시간이 지날수록 빨라지는 낙하 속도(초당 픽셀). 단어를 읽을 수 있도록 폭탄 때보다 느리게 시작한다.
     * 기준식(시작 120, 초당 +6, 상한 300)에 SPEED_SCALE을 곱한다. 속도를 조절하려면 SPEED_SCALE만 바꾼다.
     */
    static double itemSpeed(long t) {
        return SPEED_SCALE * Math.min(300.0, 120.0 + 6.0 * t / 1000.0);
    }

    // ---- 시뮬레이션 ----

    static double playerY() {
        return FIELD_HEIGHT - 20.0;
    }

    /** 시계가 흐른 만큼 10ms 단위로 게임을 진행한다. */
    private void advance(Session s) {
        if (s.status != GameStatus.PLAYING) {
            return;
        }
        long target = clock.getAsLong() - s.startMillis;
        while (s.status == GameStatus.PLAYING && s.simMillis + STEP_MILLIS <= target) {
            step(s);
        }
    }

    private void step(Session s) {
        s.simMillis += STEP_MILLIS;
        long t = s.simMillis;

        // 등장할 시각이 된 아이템을 화면에 올린다.
        while (s.nextItem < s.plan.size() && s.plan.get(s.nextItem).spawnAt <= t) {
            PlanEntry p = s.plan.get(s.nextItem++);
            s.active.add(new Item(p.label, p.correct, p.x));
        }

        // 플레이어 이동
        s.playerX += s.direction * PLAYER_SPEED * STEP_MILLIS / 1000.0;
        s.playerX = Math.max(PLAYER_RADIUS, Math.min(FIELD_WIDTH - PLAYER_RADIUS, s.playerX));

        // 아이템 낙하와 충돌
        double fall = itemSpeed(t) * STEP_MILLIS / 1000.0;
        double hitDist = PLAYER_RADIUS + ITEM_RADIUS;
        for (Iterator<Item> it = s.active.iterator(); it.hasNext(); ) {
            Item item = it.next();
            item.y += fall;
            double dx = item.x - s.playerX;
            double dy = item.y - playerY();
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                it.remove();
                if (item.correct) {
                    s.score += POINTS_PER_CATCH;
                    s.caughtCorrect++;
                    s.resolvedCorrect++;
                } else {
                    s.health--;
                }
                s.lastEvent = new Event(item.correct, item.label, t);
            } else if (item.y > FIELD_HEIGHT + ITEM_RADIUS) {
                it.remove();
                if (item.correct) {
                    s.resolvedCorrect++; // 놓친 정답: 벌점은 없고 답변 수에만 포함된다.
                }
            }
        }

        if (s.health <= 0 || (s.nextItem >= s.plan.size() && s.active.isEmpty()) || t >= limitMillis) {
            s.status = GameStatus.FINISHED;
        }
    }

    // ---- 결과/스냅샷 ----

    private static int totalScore() {
        return CORRECT_COUNT * POINTS_PER_CATCH;
    }

    private static int finalScoreOf(Session s) {
        int score = (int) Math.floor(s.score * 100.0 / totalScore());
        return Math.max(0, Math.min(100, score));
    }

    static int starsOf(int finalScore) {
        if (finalScore >= 80) return 3;
        if (finalScore >= 50) return 2;
        if (finalScore >= 30) return 1;
        return 0;
    }

    private GameResult buildResult(Session s, boolean aborted) {
        int finalScore = finalScoreOf(s);
        int stars = aborted ? 0 : starsOf(finalScore);
        boolean cleared = !aborted && stars >= 1;
        return new GameResult(s.gameId, s.userId, s.chapterId, GAME_TYPE,
                cleared, aborted, finalScore,
                s.caughtCorrect, s.resolvedCorrect, CORRECT_COUNT, stars, s.simMillis);
    }

    private Game snapshot(Session s) {
        return new Game(s.gameId, s.userId, s.chapterId, GAME_TYPE, s.status,
                0, null, s.score, totalScore(),
                s.caughtCorrect, s.resolvedCorrect, CORRECT_COUNT);
    }

    private void releaseIfActive(String gameId) {
        if (gameId.equals(activeGameId)) {
            activeGameId = null;
        }
    }

    private Session session(String gameId) {
        Session s = gameId == null ? null : sessions.get(gameId);
        if (s == null) {
            throw new IllegalArgumentException("알 수 없는 gameId입니다: " + gameId);
        }
        return s;
    }

    // ---- 내부 데이터 ----

    /** 시작 시 확정되는 아이템 계획 하나. */
    static final class PlanEntry {
        final String label;
        final boolean correct;
        final long spawnAt;
        final double x;

        PlanEntry(String label, boolean correct, long spawnAt, double x) {
            this.label = label;
            this.correct = correct;
            this.spawnAt = spawnAt;
            this.x = x;
        }
    }

    private static final class Item {
        final String label;
        final boolean correct;
        final double x;
        double y = 0;

        Item(String label, boolean correct, double x) {
            this.label = label;
            this.correct = correct;
            this.x = x;
        }
    }

    private static final class Event {
        final boolean correct;
        final String label;
        final long atMillis;

        Event(boolean correct, String label, long atMillis) {
            this.correct = correct;
            this.label = label;
            this.atMillis = atMillis;
        }
    }

    private static final class Session {
        final String gameId;
        final String userId;
        final int chapterId;
        final String title;
        final List<PlanEntry> plan;
        final long startMillis;
        final List<Item> active = new ArrayList<>();

        GameStatus status = GameStatus.PLAYING;
        double playerX = FIELD_WIDTH / 2.0;
        int direction = 0;
        long simMillis = 0;
        int nextItem = 0;
        int health = MAX_HEALTH;
        int score = 0;
        int caughtCorrect = 0;
        int resolvedCorrect = 0;
        Event lastEvent = null;

        Session(String gameId, String userId, int chapterId, String title,
                List<PlanEntry> plan, long startMillis) {
            this.gameId = gameId;
            this.userId = userId;
            this.chapterId = chapterId;
            this.title = title;
            this.plan = plan;
            this.startMillis = startMillis;
        }
    }
}
