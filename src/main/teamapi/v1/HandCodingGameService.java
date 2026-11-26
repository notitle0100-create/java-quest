package teamapi.v1;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class HandCodingGameService implements GameService {
    private Map<String, GameSession> activeSessions = new HashMap<>();
    private List<Question> questionBank;
    private static final int TIME_LIMIT_SECONDS = 180;
    private static final int COMPILE_TIMEOUT_SECONDS = 5;
    private static final String TEMP_DIR = "temp_code";

    static class GameSession {
        String gameId;
        String userId;
        int chapterId;
        GameType gameType;
        GameStatus status;
        List<Question> questions;
        int currentIndex;
        int gauge;      // 내 HP (0~100)
        int bossGauge;  // 보스 HP (정답 공격으로만 깎인다)
        int correctCount;
        int answeredCount;
        boolean lastCorrect;  // 직전 제출이 정답이었는지(정답이면 재채점 막음)
        long startTime;
        long lastActivityTime;
        long questionStartTime;  // 현재 문제 시작 시간
        Map<String, String> explanations;

        GameSession(String gameId, String userId, int chapterId,
                   GameType gameType, List<Question> questions) {
            this.gameId = gameId;
            this.userId = userId;
            this.chapterId = chapterId;
            this.gameType = gameType;
            this.questions = questions;
            this.status = GameStatus.PLAYING;
            this.currentIndex = 0;
            this.gauge = 50;
            this.bossGauge = 50;
            this.correctCount = 0;
            this.answeredCount = 0;
            this.startTime = System.currentTimeMillis();
            this.questionStartTime = startTime;  // 첫 번째 문제 시작 시간
            this.lastActivityTime = startTime;
            this.explanations = new HashMap<>();
        }

        Game toGame() {
            Question current = currentIndex < questions.size()
                ? questions.get(currentIndex)
                : null;
            return new Game(
                gameId, userId, chapterId, gameType, status,
                currentIndex, current, gauge, 100,
                correctCount, answeredCount, questions.size()
            );
        }

        long getElapsedMillis() {
            return System.currentTimeMillis() - startTime;
        }

        boolean isTimedOut() {
            return getElapsedMillis() > TIME_LIMIT_SECONDS * 1000;
        }

        // 현재 문제의 남은 시간 (초)
        long getQuestionTimeRemaining() {
            int questionId = Integer.parseInt(questions.get(currentIndex).questionId());
            int timeLimitSeconds = (questionId <= 102) ? 600 : 900;  // 1,2번: 10분, 3,4번: 15분
            long elapsedSeconds = (System.currentTimeMillis() - questionStartTime) / 1000;
            return Math.max(0, timeLimitSeconds - elapsedSeconds);
        }

        // 현재 문제의 시간 초과 여부
        boolean isQuestionTimedOut() {
            return getQuestionTimeRemaining() <= 0;
        }
    }

    public HandCodingGameService(List<Question> questionBank) {
        this.questionBank = questionBank;
        createTempDirectory();
    }

    private void createTempDirectory() {
        try {
            Path tempPath = Paths.get(TEMP_DIR).toAbsolutePath();
            Files.createDirectories(tempPath);
            System.out.println("임시 디렉토리 생성: " + tempPath);
        } catch (IOException e) {
            System.err.println("임시 디렉토리 생성 실패: " + e.getMessage());
        }
    }

    @Override
    public Game startGame(String userId, int chapterId) {
        String gameId = UUID.randomUUID().toString();
        List<Question> chapterQuestions = getQuestionsByChapter(chapterId);
        if (chapterQuestions.isEmpty()) {
            throw new IllegalArgumentException("챕터를 찾을 수 없습니다: " + chapterId);
        }

        GameSession session = new GameSession(
            gameId, userId, chapterId, GameType.HAND_CODING, chapterQuestions
        );
        activeSessions.put(gameId, session);
        return session.toGame();
    }

    @Override
    public Game getGame(String gameId) {
        GameSession session = getSession(gameId);
        if (session.status == GameStatus.PLAYING && session.isTimedOut()) {
            session.status = GameStatus.FINISHED;
        }
        return session.toGame();
    }

    @Override
    public Question getCurrentQuestion(String gameId) {
        GameSession session = getSession(gameId);

        if (session.currentIndex >= session.questions.size()) {
            return null;
        }

        return session.questions.get(session.currentIndex);
    }

    @Override
    public synchronized boolean submitAnswer(String gameId, String questionId, String userCode) {
        return submitAnswerImpl(gameId, questionId, userCode, "");
    }

    public synchronized boolean submitAnswer(String gameId, String questionId, String userCode, String userInput) {
        return submitAnswerImpl(gameId, questionId, userCode, userInput);
    }

    private synchronized boolean submitAnswerImpl(String gameId, String questionId, String userCode, String userInput) {
        GameSession session = getSession(gameId);
        if (session.status != GameStatus.PLAYING && session.status != GameStatus.ANSWERED) {
            throw new IllegalStateException("게임이 진행 중이지 않습니다");
        }
        // 이미 정답을 맞힌 상태면 중복 제출 무시(다음 문제로 넘어가야 함).
        // 오답 뒤에는 코드를 고쳐 다시 도전할 수 있어야 하므로 재채점을 허용한다.
        if (session.status == GameStatus.ANSWERED && session.lastCorrect) {
            return true;
        }

        Question currentQuestion = getCurrentQuestion(gameId);
        if (currentQuestion == null || !currentQuestion.questionId().equals(questionId)) {
            throw new IllegalArgumentException("현재 문제와 다릅니다");
        }

        boolean isCorrect = executeAndVerify(gameId, currentQuestion, userCode, userInput);

        // 대결: 정답이면 내 HP +25 & 보스 -25. 오답이면 내 HP -10 & 보스 +5.
        if (isCorrect) {
            session.gauge = Math.min(100, session.gauge + 25);
            session.bossGauge = Math.max(0, session.bossGauge - 25);
            session.correctCount++;
        } else {
            session.gauge = Math.max(0, session.gauge - 10);
            session.bossGauge = Math.min(100, session.bossGauge + 5);
        }
        session.answeredCount++;

        session.lastCorrect = isCorrect;
        session.status = GameStatus.ANSWERED;
        session.lastActivityTime = System.currentTimeMillis();
        return isCorrect;
    }

    @Override
    public String getExplanation(String gameId) {
        GameSession session = getSession(gameId);
        if (session.status != GameStatus.ANSWERED) {
            throw new IllegalStateException("제출 후에만 해설을 볼 수 있습니다");
        }

        Question currentQuestion = getCurrentQuestion(gameId);
        if (currentQuestion == null) {
            return "";
        }
        return session.explanations.getOrDefault(currentQuestion.questionId(), "해설이 없습니다");
    }

    @Override
    public Question nextQuestion(String gameId) {
        GameSession session = getSession(gameId);
        if (session.status != GameStatus.ANSWERED) {
            throw new IllegalStateException("답변 후에만 다음 문제로 이동할 수 있습니다");
        }

        session.currentIndex++;
        session.status = GameStatus.PLAYING;
        session.questionStartTime = System.currentTimeMillis();  // 새 문제 시작 시간 기록

        if (session.currentIndex >= session.questions.size()) {
            session.status = GameStatus.FINISHED;
            return null;
        }
        return session.questions.get(session.currentIndex);
    }

    @Override
    public GameResult endGame(String gameId) throws IOException {
        GameSession session = getSession(gameId);
        if (session.status != GameStatus.FINISHED) {
            throw new IllegalStateException("게임이 완료되지 않았습니다");
        }

        int finalScore = session.gauge;
        int stars = calculateStars(finalScore);

        GameResult result = new GameResult(
            gameId, session.userId, session.chapterId, GameType.HAND_CODING,
            stars >= 1, false, finalScore, session.correctCount,
            session.answeredCount, session.questions.size(), stars, session.getElapsedMillis()
        );

        activeSessions.remove(gameId);
        cleanupTempFiles(gameId);
        return result;
    }

    @Override
    public GameResult abortGame(String gameId) throws IOException {
        GameSession session = getSession(gameId);
        int finalScore = session.gauge;

        GameResult result = new GameResult(
            gameId, session.userId, session.chapterId, GameType.HAND_CODING,
            false, true, finalScore, session.correctCount,
            session.answeredCount, session.questions.size(), 0, session.getElapsedMillis()
        );

        activeSessions.remove(gameId);
        cleanupTempFiles(gameId);
        return result;
    }

    private GameSession getSession(String gameId) {
        GameSession session = activeSessions.get(gameId);
        if (session == null) {
            throw new IllegalArgumentException("게임을 찾을 수 없습니다: " + gameId);
        }
        return session;
    }

    private List<Question> getQuestionsByChapter(int chapterId) {
        List<Question> result = new ArrayList<>();
        for (Question q : questionBank) {
            try {
                int questionId = Integer.parseInt(q.questionId());
                if ((questionId / 100) == chapterId) {
                    result.add(q);
                }
            } catch (NumberFormatException e) {
                continue;
            }
        }
        return result;
    }

    /** 문제별 필수 조건(키워드) 검사. 모두 만족하면 null, 어기면 안내 메시지를 돌려준다. */
    private String checkConditions(String questionId, String userCode) {
        String noSpace = userCode.replaceAll("\\s+", "");
        String lower = userCode.toLowerCase();
        // 공통: 모든 문제는 public class Main 과 main 메소드를 포함한 전체 코드로 작성해야 한다.
        if (!noSpace.contains("publicclassMain")) return "public class Main 으로 전체 코드를 작성해야 합니다.";
        if (!noSpace.contains("publicstaticvoidmain")) return "public static void main(String[] args) 메소드가 있어야 합니다.";
        switch (questionId) {
            case "101":  // 지구 A: 1~10 짝수 합
                if (!lower.contains("for")) return "반드시 for 문을 사용해야 합니다.";
                if (!noSpace.contains("i%2==0")) return "짝수 판별은 i % 2 == 0 을 사용해야 합니다.";
                if (!userCode.contains("sum")) return "합을 저장할 변수명은 sum 으로 해야 합니다.";
                if (!noSpace.contains("System.out.println(sum)")) return "System.out.println(sum); 형태로 출력해야 합니다.";
                // 정답값 30은 반복문으로 계산되어야 하며, 코드에 리터럴로 쓰면 하드코딩이다(정상 풀이엔 30이 없음).
                if (noSpace.contains("30")) return "정답 값(30)을 코드에 직접 쓰지 말고 반복문으로 계산해야 합니다.";
                return null;
            case "102":  // 지구 B: 배열 최댓값
                if (!lower.contains("for")) return "for 문으로 배열을 순회해야 합니다.";
                if (lower.contains("math.max")) return "Math.max() 를 쓰지 말고 직접 비교해야 합니다.";
                if (!userCode.contains("max")) return "최댓값을 저장할 변수명은 max 로 해야 합니다.";
                if (!noSpace.contains("System.out.println(max)")) return "System.out.println(max); 형태로 출력해야 합니다.";
                // 배열에 9가 들어있어 리터럴 9 전체는 막을 수 없으므로, max에 정답을 직접 대입하는 것만 막는다.
                if (noSpace.contains("max=9")) return "정답 값(9)을 max 에 직접 대입하지 말고 배열을 순회해 찾아야 합니다.";
                return null;
            case "201":  // 달 A: Circle 넓이
                if (!noSpace.contains("classCircle")) return "클래스 이름은 Circle 로 해야 합니다.";
                if (!userCode.contains("radius")) return "반지름 필드명은 radius 로 해야 합니다.";
                if (!userCode.contains("getArea")) return "넓이 메소드명은 getArea 로 해야 합니다.";
                return null;
            case "202":  // 달 B: Student 평균
                if (!noSpace.contains("classStudent")) return "클래스 이름은 Student 로 해야 합니다.";
                if (!userCode.contains("getAverage")) return "평균 메소드명은 getAverage 로 해야 합니다.";
                return null;
            case "301":  // 토성 A: Car has-a Engine
                if (!noSpace.contains("classCar")) return "Car 클래스를 만들어야 합니다.";
                if (!noSpace.contains("classEngine")) return "Engine 클래스를 만들어야 합니다.";
                if (!userCode.contains("start")) return "start() 메소드가 있어야 합니다.";
                return null;
            case "302":  // 토성 B: Library-Book
                if (!noSpace.contains("classLibrary")) return "Library 클래스를 만들어야 합니다.";
                if (!noSpace.contains("classBook")) return "Book 클래스를 만들어야 합니다.";
                return null;
            case "401":  // 태양 A: Animal 상속
                if (!lower.contains("extends")) return "extends 로 Animal 을 상속해야 합니다.";
                if (!noSpace.contains("classDog")) return "Dog 클래스를 만들어야 합니다.";
                if (!noSpace.contains("classCat")) return "Cat 클래스를 만들어야 합니다.";
                if (!userCode.contains("sound")) return "sound() 메소드를 오버라이드해야 합니다.";
                return null;
            case "402":  // 태양 B: Shape 인터페이스
                if (!lower.contains("interface")) return "Shape 인터페이스를 선언해야 합니다.";
                if (!lower.contains("implements")) return "implements 로 Shape 를 구현해야 합니다.";
                if (!userCode.contains("area")) return "area() 메소드를 구현해야 합니다.";
                return null;
            default:
                return null;
        }
    }

    private boolean executeAndVerify(String gameId, Question question, String userCode, String userInput) {
        try {
            // 문제별 필수 조건(키워드)을 먼저 확인한다. 하나라도 어기면 바로 오답.
            String conditionError = checkConditions(question.questionId(), userCode);
            if (conditionError != null) {
                saveExplanation(gameId, question.questionId(), "❌ 오답\n" + conditionError);
                return false;
            }

            // Scanner 입력을 쓰는데 입력칸이 비면 nextLine()에서 멈춰 타임아웃 → 미리 안내
            boolean needsInput = userCode.contains("Scanner")
                || userCode.contains("nextLine") || userCode.contains("nextInt");
            if (needsInput && userInput.isEmpty()) {
                saveExplanation(gameId, question.questionId(),
                    "입력이 필요한 문제예요.\n가운데 입력칸에 입력값을 넣고 다시 제출하세요.");
                return false;
            }

            // 유저가 public class Main 을 포함한 전체 코드를 쓰므로 그대로 Main.java 로 컴파일한다.
            // 게임별 폴더를 써서 Main.java 파일명이 동시 제출 간 충돌하지 않게 한다.
            Path tempDir = Paths.get(TEMP_DIR).toAbsolutePath();
            Path gameDir = tempDir.resolve("g" + gameId.replace("-", ""));
            Files.createDirectories(gameDir);
            Path javaPath = gameDir.resolve("Main.java");

            Files.write(javaPath, userCode.getBytes());

            ProcessBuilder compileBuilder = new ProcessBuilder(
                "javac", "-encoding", "UTF-8", javaPath.toString()
            );
            compileBuilder.directory(gameDir.toFile());

            Process compileProcess = compileBuilder.start();
            if (!compileProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                compileProcess.destroyForcibly();
                saveExplanation(gameId, question.questionId(),
                    "컴파일 타임아웃: 코드가 너무 오래 걸립니다");
                return false;
            }

            if (compileProcess.exitValue() != 0) {
                String error = readError(compileProcess);
                saveExplanation(gameId, question.questionId(),
                    "컴파일 오류:\n" + error);
                return false;
            }

            ProcessBuilder runBuilder = new ProcessBuilder(
                "java", "-cp", gameDir.toString(), "Main"
            );
            runBuilder.directory(gameDir.toFile());
            runBuilder.redirectErrorStream(true);

            Process runProcess = runBuilder.start();

            // userInput을 stdin으로 제공 (비어도 스트림을 닫아 입력 대기 멈춤 방지)
            try (OutputStream os = runProcess.getOutputStream()) {
                if (!userInput.isEmpty()) {
                    os.write((userInput + "\n").getBytes());
                    os.flush();
                }
            }

            if (!runProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                runProcess.destroyForcibly();
                saveExplanation(gameId, question.questionId(),
                    "타임아웃: 무한 루프 의심");
                return false;
            }

            if (runProcess.exitValue() != 0) {
                String error = readError(runProcess);
                saveExplanation(gameId, question.questionId(),
                    "실행 오류:\n" + error);
                return false;
            }

            String output = readOutput(runProcess);

            // 출력값 비교 (104는 자동 입력 "buddy" 기준 예상 출력과 대조)
            String expectedOutput = question.code().trim();
            String normalizedOutput = normalizeOutput(output);
            String normalizedExpected = normalizeOutput(expectedOutput);
            boolean isCorrect = normalizedOutput.equals(normalizedExpected);

            if (isCorrect) {
                saveExplanation(gameId, question.questionId(),
                    "✅ 정답입니다!\n" + question.prompt());
            } else {
                saveExplanation(gameId, question.questionId(),
                    String.format("오답\n예상값: [%s]\n실제값: [%s]",
                        normalizedExpected, normalizedOutput));
            }
            return isCorrect;
        } catch (Exception e) {
            saveExplanation(gameId, question.questionId(),
                "오류: " + e.getMessage());
            return false;
        }
    }

    public String wrapUserCode(String className, String userCode) {
        String code = userCode.trim();

        // import 문과 클래스 정의 vs 실행 코드 분리
        StringBuilder imports = new StringBuilder();
        StringBuilder classDefinitions = new StringBuilder();
        StringBuilder executionCode = new StringBuilder();

        String[] lines = code.split("\n");
        int braceDepth = 0;
        boolean inClassDefinition = false;

        for (String line : lines) {
            String trimmed = line.trim();

            // import 문 처리
            if (trimmed.startsWith("import ")) {
                imports.append(line).append("\n");
                continue;
            }

            // 클래스/인터페이스/추상클래스/열거형 정의 시작 감지
            if (trimmed.startsWith("class ") || trimmed.startsWith("public class ")
                    || trimmed.startsWith("interface ") || trimmed.startsWith("abstract class ")
                    || trimmed.startsWith("enum ")) {
                inClassDefinition = true;
                braceDepth = 0;
            }

            // 클래스 정의 범위 추적
            if (inClassDefinition) {
                classDefinitions.append(line).append("\n");
                braceDepth += (int) line.chars().filter(ch -> ch == '{').count();
                braceDepth -= (int) line.chars().filter(ch -> ch == '}').count();
                if (braceDepth == 0 && line.contains("}")) {
                    inClassDefinition = false;
                }
            } else {
                executionCode.append(line).append("\n");
            }
        }

        String classes = classDefinitions.toString().trim();
        String execution = executionCode.toString().trim();

        // public class 확인 (명시적인 public class만 감싸지 않음)
        if (execution.isEmpty() && classes.startsWith("public class")) {
            // public class만 있으면 클래스명 변경
            classes = classes.replaceFirst("public class \\w+", "public class " + className);
            return imports.toString() + classes;
        } else if (!execution.isEmpty()) {
            // 클래스 + 실행 코드: 클래스는 위에, 실행은 main 안에
            return imports.toString() + classes + "\n\n" +
                String.format(
                "public class %s {\n" +
                "    public static void main(String[] args) {\n" +
                "        %s\n" +
                "    }\n" +
                "}\n",
                className,
                execution.replace("\n", "\n        ")
            );
        } else {
            // 클래스 정의만 있음
            return imports.toString() + classes;
        }
    }

    public String readOutput(Process process) throws IOException {
        BufferedReader reader = new BufferedReader(
            new InputStreamReader(process.getInputStream())
        );
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            if (output.length() > 0) output.append("\n");
            output.append(line);
        }
        return output.toString();
    }

    public String readError(Process process) throws IOException {
        BufferedReader reader = new BufferedReader(
            new InputStreamReader(process.getErrorStream())
        );
        StringBuilder error = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            if (error.length() > 0) error.append("\n");
            error.append(line);
        }
        return error.toString();
    }

    private String normalizeOutput(String str) {
        return str.trim().replaceAll("\\s+", " ");
    }

    private int calculateFinalScore(int currentScore, int totalPossible) {
        if (totalPossible == 0) return 0;
        return Math.min(100, (currentScore * 100) / totalPossible);
    }

    private int calculateStars(int gauge) {
        // 별 계산: 81~100(3개), 51~80(2개), 0~50(1개)
        if (gauge >= 81) return 3;
        if (gauge >= 51) return 2;
        return 1;  // 0~50은 항상 1개 별
    }

    private void saveExplanation(String gameId, String questionId, String explanation) {
        GameSession session = activeSessions.get(gameId);
        if (session != null) {
            session.explanations.put(questionId, explanation);
        }
    }

    private void cleanupTempFiles(String gameId) {
        String prefix = "UserCode_" + gameId.replace("-", "");
        try {
            Files.list(Paths.get(TEMP_DIR))
                .filter(p -> p.getFileName().toString().startsWith(prefix))
                .forEach(p -> {
                    try {
                        Files.delete(p);
                    } catch (IOException e) {
                        System.err.println("파일 삭제 실패: " + p);
                    }
                });
        } catch (IOException e) {
            System.err.println("임시 파일 정리 실패: " + e.getMessage());
        }
    }

    public void applySkipPenalty(String gameId) {
        GameSession session = getSession(gameId);
        if (session.status == GameStatus.PLAYING || session.status == GameStatus.ANSWERED) {
            session.gauge = Math.max(0, session.gauge - 15);     // 내 HP -15
            session.bossGauge = Math.min(100, session.bossGauge + 15);  // 보스 HP +15
        }
    }

    // 현재 문제의 남은 시간 (초) 조회
    public long getSessionQuestionTimeRemaining(String gameId) {
        GameSession session = getSession(gameId);
        return session.getQuestionTimeRemaining();
    }

    // 현재 내 HP 조회
    public int getSessionGauge(String gameId) {
        GameSession session = getSession(gameId);
        return session.gauge;
    }

    // 현재 보스 HP 조회
    public int getSessionBossGauge(String gameId) {
        GameSession session = getSession(gameId);
        return session.bossGauge;
    }

    public String compileAndExecute(String userCode) throws Exception {
        return compileAndExecute(userCode, "");
    }

    /** 컴파일 버튼: 유저가 쓴 전체 코드(public class Main)를 그대로 컴파일·실행해 출력을 돌려준다. */
    public String compileAndExecute(String userCode, String userInput) throws Exception {
        Path tempDir = Paths.get(TEMP_DIR).toAbsolutePath();
        Path runDir = tempDir.resolve("run" + System.currentTimeMillis());
        Files.createDirectories(runDir);
        Path javaPath = runDir.resolve("Main.java");
        Files.write(javaPath, userCode.getBytes());

        ProcessBuilder compileBuilder = new ProcessBuilder(
            "javac", "-encoding", "UTF-8", javaPath.toString()
        );
        compileBuilder.directory(runDir.toFile());

        Process compileProcess = compileBuilder.start();
        if (!compileProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            compileProcess.destroyForcibly();
            throw new Exception("컴파일 타임아웃");
        }
        if (compileProcess.exitValue() != 0) {
            throw new Exception(readError(compileProcess));
        }

        ProcessBuilder runBuilder = new ProcessBuilder(
            "java", "-cp", runDir.toString(), "Main"
        );
        runBuilder.directory(runDir.toFile());

        Process runProcess = runBuilder.start();
        try (OutputStream os = runProcess.getOutputStream()) {
            if (!userInput.isEmpty()) {
                os.write((userInput + "\n").getBytes());
                os.flush();
            }
        }

        if (!runProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            runProcess.destroyForcibly();
            return "타임아웃: 무한 루프 의심";
        }
        if (runProcess.exitValue() != 0) {
            return "실행 오류:\n" + readError(runProcess);
        }

        String output = readOutput(runProcess);
        return output.isEmpty() ? "(출력 없음)" : output;
    }

    public String compileCode(String userCode) {
        try {
            String className = "TempCode_" + System.currentTimeMillis();
            Path tempDir = Paths.get(TEMP_DIR).toAbsolutePath();
            Path javaPath = tempDir.resolve(className + ".java");

            String wrappedCode = wrapUserCode(className, userCode);
            Files.write(javaPath, wrappedCode.getBytes());

            ProcessBuilder compileBuilder = new ProcessBuilder(
                "javac", "-encoding", "UTF-8", javaPath.toString()
            );
            compileBuilder.directory(tempDir.toFile());

            Process compileProcess = compileBuilder.start();
            if (!compileProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                compileProcess.destroyForcibly();
                return "컴파일 타임아웃";
            }

            if (compileProcess.exitValue() != 0) {
                return readError(compileProcess);
            }

            try {
                Files.deleteIfExists(javaPath);
                Files.deleteIfExists(tempDir.resolve(className + ".class"));
            } catch (IOException e) {
                // 삭제 실패는 무시
            }

            return null;
        } catch (Exception e) {
            return "오류: " + e.getMessage();
        }
    }

    public String executeCode(String userCode) {
        try {
            String className = "TempCode_" + System.currentTimeMillis();
            Path tempDir = Paths.get(TEMP_DIR).toAbsolutePath();
            Path javaPath = tempDir.resolve(className + ".java");

            String wrappedCode = wrapUserCode(className, userCode);
            Files.write(javaPath, wrappedCode.getBytes());

            ProcessBuilder compileBuilder = new ProcessBuilder(
                "javac", "-encoding", "UTF-8", javaPath.toString()
            );
            compileBuilder.directory(tempDir.toFile());

            Process compileProcess = compileBuilder.start();
            if (!compileProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                compileProcess.destroyForcibly();
                return "❌ 컴파일 타임아웃";
            }

            if (compileProcess.exitValue() != 0) {
                return "❌ 컴파일 오류:\n" + readError(compileProcess);
            }

            ProcessBuilder runBuilder = new ProcessBuilder(
                "java", "-cp", tempDir.toString(), className
            );
            runBuilder.directory(tempDir.toFile());

            Process runProcess = runBuilder.start();
            if (!runProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                runProcess.destroyForcibly();
                return "❌ 타임아웃: 무한 루프 의심";
            }

            if (runProcess.exitValue() != 0) {
                return "❌ 실행 오류:\n" + readError(runProcess);
            }

            String output = readOutput(runProcess);
            try {
                Files.deleteIfExists(javaPath);
                Files.deleteIfExists(tempDir.resolve(className + ".class"));
            } catch (IOException e) {
                // 삭제 실패는 무시
            }

            return output.isEmpty() ? "(출력 없음)" : output;
        } catch (Exception e) {
            return "❌ 오류: " + e.getMessage();
        }
    }
}
