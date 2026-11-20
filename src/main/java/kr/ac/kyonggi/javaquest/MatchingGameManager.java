package kr.ac.kyonggi.javaquest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import teamapi.v1.ChapterService;
import teamapi.v1.Choice;
import teamapi.v1.Game;
import teamapi.v1.GameResult;
import teamapi.v1.GameStatus;
import teamapi.v1.GameType;
import teamapi.v1.Question;
import teamapi.v1.QuestionType;
import teamapi.v1.UserService;

/**
 * 카드 짝 맞추기 게임 백엔드. 카드/힌트 데이터는 txt에서 읽고 결과는 game-results.txt에 추가한다.
 * 정답(카드 짝)과 해설은 이 클래스 안에만 보관하고 Question에는 노출하지 않는다.
 */
public final class MatchingGameManager implements MatchingGameService {
    private static final int EASY_PAIRS = 2;
    private static final int CHALLENGE_PAIRS = 4;
    private static final int PAIR_POINTS = 10;
    private static final int MISS_PENALTY = 2;
    private static final int MIN_PAIR_POINTS = 2;
    private static final String RESULT_HEADER = "gameId\tuserId\tchapterId\tgameType\tcleared\taborted\tfinalScore"
            + "\tcorrectCount\tansweredCount\ttotalQuestionCount\tstars\telapsedMillis";

    /** key: "chapterId/EASY" 또는 "chapterId/CHALLENGE". */
    private final Map<String, List<PairData>> pools = new HashMap<>();
    private final Map<String, Run> runs = new HashMap<>();
    private final Path resultFile;
    private final UserService users;
    private final ChapterService chapters;
    private String activeGameId;

    /**
     * users/chapters가 null이면 로그인·해금 검사를 건너뛴다.
     * shortcut: 회원/챕터 Manager가 아직 없어 null 허용, 구현되면 null 금지로 바꾼다.
     */
    public MatchingGameManager(Path cardFile, Path hintFile, Path resultFile,
                               UserService users, ChapterService chapters) throws IOException {
        this.resultFile = resultFile;
        this.users = users;
        this.chapters = chapters;
        Map<String, String> hints = new HashMap<>();
        for (String[] f : readTsv(hintFile, 2)) {
            hints.put(f[0], f[1]);
        }
        for (String[] f : readTsv(cardFile, 6)) {
            String hint = hints.getOrDefault(f[2], "코드 카드가 어떤 일을 하는지 먼저 떠올려 보세요.");
            pools.computeIfAbsent(f[0] + "/" + f[1], key -> new ArrayList<>())
                    .add(new PairData(f[2], f[3], f[4], f[5], hint));
        }
    }

    // ---------- GameService ----------

    @Override
    public Game startGame(String userId, int chapterId) {
        return startGame(userId, chapterId, false);
    }

    @Override
    public Game startGame(String userId, int chapterId, boolean challenge) {
        List<PairData> pool = pools.get(chapterId + "/" + (challenge ? "CHALLENGE" : "EASY"));
        if (userId == null || pool == null) {
            throw new IllegalArgumentException("알 수 없는 사용자 또는 챕터: " + userId + ", " + chapterId);
        }
        if (activeGameId != null) {
            throw new IllegalStateException("이미 진행 중인 게임이 있습니다: " + activeGameId);
        }
        checkUserAndUnlock(userId, chapterId);

        List<PairData> picked = new ArrayList<>(pool);
        Collections.shuffle(picked);
        picked = picked.subList(0, Math.min(challenge ? CHALLENGE_PAIRS : EASY_PAIRS, picked.size()));
        Run run = new Run(UUID.randomUUID().toString(), userId, chapterId, picked);
        runs.put(run.gameId, run);
        activeGameId = run.gameId;
        return snapshot(run);
    }

    @Override
    public Game getGame(String gameId) {
        return snapshot(run(gameId));
    }

    @Override
    public Question getCurrentQuestion(String gameId) {
        return currentQuestion(run(gameId));
    }

    @Override
    public boolean submitAnswer(String gameId, String questionId, String userInput) {
        Run run = run(gameId);
        if (run.status != GameStatus.PLAYING) {
            throw new IllegalStateException("지금은 제출할 수 없습니다: " + run.status);
        }
        if (!questionId(run).equals(questionId)) {
            throw new IllegalArgumentException("현재 문제가 아닙니다: " + questionId);
        }
        String[] ids = userInput == null ? new String[0] : userInput.split(",");
        if (ids.length != 2) {
            throw new IllegalArgumentException("답안은 \"카드ID,카드ID\" 형식이어야 합니다.");
        }
        Card first = run.cards.get(ids[0].trim());
        Card second = run.cards.get(ids[1].trim());
        if (first == null || second == null || first == second || first.matched || second.matched) {
            throw new IllegalArgumentException("뒤집을 수 없는 카드입니다: " + userInput);
        }
        if (first.pair != second.pair) {
            run.misses++;
            return false;
        }
        first.matched = true;
        second.matched = true;
        run.lastMatched = first.pair;
        run.score += Math.max(MIN_PAIR_POINTS, PAIR_POINTS - MISS_PENALTY * run.misses);
        run.misses = 0;
        run.correct++;
        run.answered++;
        run.status = GameStatus.ANSWERED;
        return true;
    }

    @Override
    public String getExplanation(String gameId) {
        Run run = run(gameId);
        if (run.lastMatched == null || run.status == GameStatus.PLAYING) {
            throw new IllegalStateException("짝을 찾은 뒤에만 해설을 볼 수 있습니다.");
        }
        PairData p = run.lastMatched;
        return p.code + " ↔ " + p.concept + " : " + p.explanation;
    }

    @Override
    public Question nextQuestion(String gameId) {
        Run run = run(gameId);
        if (run.status != GameStatus.ANSWERED) {
            throw new IllegalStateException("짝을 찾은 뒤에만 다음으로 넘어갈 수 있습니다: " + run.status);
        }
        run.index++;
        if (run.index >= run.pairs.size()) {
            run.status = GameStatus.FINISHED;
            run.finishedAt = System.currentTimeMillis();
            return null;
        }
        run.status = GameStatus.PLAYING;
        return currentQuestion(run);
    }

    @Override
    public GameResult endGame(String gameId) throws IOException {
        Run run = run(gameId);
        if (run.result != null && !run.result.aborted()) {
            return run.result;
        }
        if (run.status != GameStatus.FINISHED) {
            throw new IllegalStateException("끝나지 않았거나 중단된 게임입니다: " + run.status);
        }
        return save(run, false);
    }

    @Override
    public GameResult abortGame(String gameId) throws IOException {
        Run run = run(gameId);
        if (run.result != null) {
            if (run.result.aborted()) return run.result;
            throw new IllegalStateException("이미 정상 종료된 게임입니다.");
        }
        if (run.status != GameStatus.FINISHED) {
            run.finishedAt = System.currentTimeMillis();
        }
        run.status = GameStatus.ABORTED;
        return save(run, true);
    }

    // ---------- MatchingGameService ----------

    @Override
    public String getHint(String gameId) {
        Run run = run(gameId);
        for (PairData pair : run.pairs) {
            if (!run.isMatched(pair)) {
                return pair.hint;
            }
        }
        return "모든 짝을 찾았어요! 오늘 배운 개념을 한 번 더 떠올려 보세요.";
    }

    // ---------- 내부 ----------

    private void checkUserAndUnlock(String userId, int chapterId) {
        if (users != null) {
            teamapi.v1.User current = users.getCurrentUser();
            if (current == null || !current.id().equals(userId)) {
                throw new IllegalStateException("로그인한 사용자와 다릅니다.");
            }
        }
        if (chapters != null) {
            try {
                boolean unlocked = chapters.getProgress(userId).stream()
                        .anyMatch(p -> p.chapterId() == chapterId && p.unlocked());
                if (!unlocked) throw new IllegalStateException("잠긴 챕터입니다: " + chapterId);
            } catch (IOException e) {
                throw new UncheckedIOException("진행 정보를 읽지 못했습니다.", e);
            }
        }
    }

    private GameResult save(Run run, boolean aborted) throws IOException {
        int finalScore = Math.min(100, Math.max(0, (int) Math.floor(run.score * 100.0 / run.totalPossible())));
        int stars = aborted ? 0 : finalScore >= 80 ? 3 : finalScore >= 50 ? 2 : finalScore >= 30 ? 1 : 0;
        GameResult result = new GameResult(run.gameId, run.userId, run.chapterId, GameType.CARD_MATCH,
                !aborted && stars >= 1, aborted, finalScore, run.correct, run.answered, run.pairs.size(),
                stars, run.finishedAt - run.startedAt);
        String line = String.join("\t", result.gameId(), result.userId(), Integer.toString(result.chapterId()),
                result.gameType().name(), Boolean.toString(result.cleared()), Boolean.toString(result.aborted()),
                Integer.toString(result.finalScore()), Integer.toString(result.correctCount()),
                Integer.toString(result.answeredCount()), Integer.toString(result.totalQuestionCount()),
                Integer.toString(result.stars()), Long.toString(result.elapsedMillis()));
        List<String> lines = new ArrayList<>();
        if (!Files.exists(resultFile)) {
            if (resultFile.getParent() != null) Files.createDirectories(resultFile.getParent());
            lines.add(RESULT_HEADER);
        }
        lines.add(line);
        // 저장이 성공한 뒤에만 result를 기록해, 실패 시 같은 gameId로 재시도할 수 있다.
        Files.write(resultFile, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        run.result = result;
        if (run.gameId.equals(activeGameId)) activeGameId = null;
        return result;
    }

    private Run run(String gameId) {
        Run run = gameId == null ? null : runs.get(gameId);
        if (run == null) throw new IllegalArgumentException("알 수 없는 gameId: " + gameId);
        return run;
    }

    private static String questionId(Run run) {
        return run.gameId + "-q" + (run.index + 1);
    }

    private static Question currentQuestion(Run run) {
        if (run.status == GameStatus.FINISHED || run.status == GameStatus.ABORTED) return null;
        List<Choice> board = new ArrayList<>();
        for (Map.Entry<String, Card> e : run.cards.entrySet()) {
            board.add(new Choice(e.getKey(), e.getValue().text));
        }
        String prompt = "짝 " + (run.index + 1) + " / " + run.pairs.size() + " — 코드 카드와 뜻 카드를 짝지어 보세요.";
        return new Question(questionId(run), QuestionType.CARD_MATCH, prompt, "", board);
    }

    private static Game snapshot(Run run) {
        return new Game(run.gameId, run.userId, run.chapterId, GameType.CARD_MATCH, run.status, run.index,
                currentQuestion(run), run.score, run.totalPossible(), run.correct, run.answered, run.pairs.size());
    }

    /** UTF-8 탭 구분 파일. '#'으로 시작하는 줄과 빈 줄은 건너뛴다. */
    private static List<String[]> readTsv(Path file, int fieldCount) throws IOException {
        List<String[]> rows = new ArrayList<>();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] fields = line.split("\t", -1);
            if (fields.length != fieldCount) {
                throw new IOException(file.getFileName() + " " + (i + 1) + "번째 줄: 필드 " + fieldCount + "개가 필요합니다.");
            }
            for (int f = 0; f < fields.length; f++) fields[f] = unescape(fields[f]);
            rows.add(fields);
        }
        return rows;
    }

    /** 필드 안의 \t, \n, \\ 이스케이프를 실제 문자로 바꾼다. */
    private static String unescape(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                char n = value.charAt(++i);
                out.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private record PairData(String pairId, String code, String concept, String explanation, String hint) { }

    private static final class Card {
        final PairData pair;
        final String text;
        final boolean isCode;
        boolean matched;

        Card(PairData pair, String text, boolean isCode) {
            this.isCode = isCode;
            this.pair = pair;
            this.text = text;
        }
    }

    /** 한 번의 플레이 상태. 카드 순서는 시작 시 섞어 고정한다. */
    private static final class Run {
        final String gameId;
        final String userId;
        final int chapterId;
        final List<PairData> pairs;
        final Map<String, Card> cards = new LinkedHashMap<>();
        final long startedAt = System.currentTimeMillis();
        GameStatus status = GameStatus.PLAYING;
        int index;
        int score;
        int correct;
        int answered;
        int misses;
        long finishedAt;
        PairData lastMatched;
        GameResult result;

        Run(String gameId, String userId, int chapterId, List<PairData> pairs) {
            this.gameId = gameId;
            this.userId = userId;
            this.chapterId = chapterId;
            this.pairs = List.copyOf(pairs);
            List<Card> deck = new ArrayList<>();
            for (PairData pair : pairs) {
                deck.add(new Card(pair, pair.code, true));
                deck.add(new Card(pair, pair.concept, false));
            }
            Collections.shuffle(deck);
            int codeNo = 0;
            int conceptNo = 0;
            for (Card card : deck) {
                // 번호는 종류별 판 위 순서라 짝 정보를 드러내지 않는다.
                String id = card.isCode ? "code-" + (++codeNo) : "concept-" + (++conceptNo);
                cards.put(id, card);
            }
        }

        int totalPossible() {
            return pairs.size() * PAIR_POINTS;
        }

        boolean isMatched(PairData pair) {
            for (Card card : cards.values()) {
                if (card.pair == pair) return card.matched;
            }
            return false;
        }
    }
}
