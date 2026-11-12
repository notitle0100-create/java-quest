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
        int gauge;  // 게이지 (50~100)
        int correctCount;
        int answeredCount;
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

    public synchronized boolean submitAnswer(String gameId, String questionId, String userCode, String userInput) {
        return submitAnswerImpl(gameId, questionId, userCode, userInput);
    }

    private synchronized boolean submitAnswerImpl(String gameId, String questionId, String userCode, String userInput) {
        GameSession session = getSession(gameId);
        // ANSWERED 상태에서도 재제출 허용 (double-click 방지)
        if (session.status != GameStatus.PLAYING && session.status != GameStatus.ANSWERED) {
            throw new IllegalStateException("게임이 진행 중이지 않습니다");
        }
        // 이미 ANSWERED 상태면 재제출 무시
        if (session.status == GameStatus.ANSWERED) {
            return false;  // 오류 대신 false 반환
        }

        Question currentQuestion = getCurrentQuestion(gameId);
        if (currentQuestion == null || !currentQuestion.questionId().equals(questionId)) {
            throw new IllegalArgumentException("현재 문제와 다릅니다");
        }

        boolean isCorrect = executeAndVerify(gameId, currentQuestion, userCode, userInput);

        // 매번 제출할 때마다 게이지 업데이트
        if (isCorrect) {
            session.gauge = Math.min(100, session.gauge + 10);
            session.correctCount++;
        } else {
            session.gauge = Math.max(0, session.gauge - 10);
        }
        session.answeredCount++;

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

    private boolean executeAndVerify(String gameId, Question question, String userCode, String userInput) {
        try {
            // 문제 101: for 문, sum 변수, System.out.println(sum) 형태 검증
            if (question.questionId().equals("101")) {
                String upperCode = userCode.toUpperCase();
                String noSpaceCode = userCode.replaceAll("\\s+", "");  // 모든 공백 제거

                // 1. for 문 사용 확인
                if (!upperCode.contains("FOR")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\n반드시 for 문을 사용해야 합니다");
                    return false;
                }

                // 2. sum 변수 사용 확인
                if (!userCode.contains("sum")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\n합을 저장할 변수명은 sum으로 해야 합니다");
                    return false;
                }

                // 3. System.out.println(sum); 형태 확인 (공백 무시)
                if (!noSpaceCode.contains("System.out.println(sum)")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\n반드시 System.out.println(sum); 형태로 출력해야 합니다");
                    return false;
                }
            }

            // 문제 103: Scanner, for 문 필수 & StringBuilder 금지
            if (question.questionId().equals("103")) {
                String upperCode = userCode.toUpperCase();
                if (!upperCode.contains("SCANNER")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\nScanner를 사용해야 합니다");
                    return false;
                }
                if (!upperCode.contains("FOR")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\n반복문(for)을 사용해야 합니다");
                    return false;
                }
                if (upperCode.contains("STRINGBUILDER")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\nStringBuilder를 사용하면 안 됩니다");
                    return false;
                }
                // 코드 검증만 통과했으면 정답
                saveExplanation(gameId, question.questionId(),
                    "✅ 정답입니다!\nScanner, for 루프, StringBuilder 금지 조건을 모두 만족합니다.");
                return true;
            }

            // 문제 104: extends, super, Scanner 입력 필수 (코드 검증)
            if (question.questionId().equals("104")) {
                String lowerCode = userCode.toLowerCase();
                if (!lowerCode.contains("extends")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\nextends 키워드를 사용하여 상속해야 합니다");
                    return false;
                }
                if (!lowerCode.contains("super(")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\nsuper()를 사용하여 부모 생성자를 호출해야 합니다");
                    return false;
                }
                if (!lowerCode.contains("scanner")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\nScanner를 사용해야 합니다");
                    return false;
                }
                if (!lowerCode.contains("nextline()")) {
                    saveExplanation(gameId, question.questionId(),
                        "❌ 오답\nScanner.nextLine()을 사용하여 입력받아야 합니다");
                    return false;
                }
                // 모든 코드 검증 통과 후 계속 진행 (컴파일+실행+출력 검증)
            }

            String className = "UserCode_" + gameId.replace("-", "");
            Path tempDir = Paths.get(TEMP_DIR).toAbsolutePath();
            Path javaPath = tempDir.resolve(className + ".java");

            String wrappedCode;

            // 문제 104: 특별 처리 (클래스들 + 실행 코드를 main으로 감싸기)
            if (question.questionId().equals("104")) {
                wrappedCode = wrapProblem104(userCode, userInput);
            } else {
                wrappedCode = wrapUserCode(className, userCode);
            }

            Files.write(javaPath, wrappedCode.getBytes());

            ProcessBuilder compileBuilder = new ProcessBuilder(
                "javac", "-encoding", "UTF-8", javaPath.toString()
            );
            compileBuilder.directory(tempDir.toFile());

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
                "java", "-cp", tempDir.toString(), className
            );
            runBuilder.directory(tempDir.toFile());
            runBuilder.redirectErrorStream(true);

            Process runProcess = runBuilder.start();

            // userInput을 stdin으로 제공
            if (!userInput.isEmpty()) {
                try (OutputStream os = runProcess.getOutputStream()) {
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


            // 문제 104: 코드 검증 + 컴파일 성공 = 정답
            if (question.questionId().equals("104")) {
                saveExplanation(gameId, question.questionId(),
                    "✅ 정답입니다!\nextends, super(), Scanner, nextLine() 조건을 모두 만족하고 컴파일 성공!");
                return true;
            }

            // 문제 101, 102: 출력값 비교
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

    private String wrapProblem104(String userCode, String userInput) {
        String code = userCode.trim();
        StringBuilder result = new StringBuilder();
        StringBuilder classes = new StringBuilder();
        StringBuilder execution = new StringBuilder();

        String[] lines = code.split("\n");
        int braceDepth = 0;
        boolean inClass = false;

        for (String line : lines) {
            String trimmed = line.trim();

            // import는 그대로
            if (trimmed.startsWith("import ")) {
                result.append(line).append("\n");
                continue;
            }

            // 클래스 감지
            if (trimmed.startsWith("class ")) {
                inClass = true;
                braceDepth = 0;
                classes.append(line).append("\n");
                continue;
            }

            if (inClass) {
                classes.append(line).append("\n");
                // 문자열 리터럴 제외하고 괄호만 세기
                int openBraces = countBracesOutsideStrings(line, '{');
                int closeBraces = countBracesOutsideStrings(line, '}');
                braceDepth += openBraces;
                braceDepth -= closeBraces;
                if (braceDepth == 0 && trimmed.endsWith("}")) {
                    inClass = false;
                }
            } else if (!trimmed.isEmpty()) {
                execution.append(line).append("\n");
            }
        }

        result.append(classes.toString());
        result.append("\nclass MainRunner {\n");
        result.append("    public static void main(String[] args) {\n");
        String execCode = execution.toString().replace("\n", "\n        ").trim();
        result.append("        ").append(execCode).append("\n");
        result.append("    }\n}\n");

        return result.toString();
    }

    private int countBracesOutsideStrings(String line, char braceChar) {
        int count = 0;
        boolean inString = false;
        boolean inCharLiteral = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"' && (i == 0 || line.charAt(i - 1) != '\\')) {
                inString = !inString;
            } else if (c == '\'' && (i == 0 || line.charAt(i - 1) != '\\')) {
                inCharLiteral = !inCharLiteral;
            } else if (c == braceChar && !inString && !inCharLiteral) {
                count++;
            }
        }
        return count;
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

            // 클래스 정의 시작 감지
            if (trimmed.startsWith("class ") || trimmed.startsWith("public class ")) {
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
            session.gauge = Math.max(0, session.gauge - 15);
        }
    }

    // 현재 문제의 남은 시간 (초) 조회
    public long getSessionQuestionTimeRemaining(String gameId) {
        GameSession session = getSession(gameId);
        return session.getQuestionTimeRemaining();
    }

    // 현재 게이지 값 조회
    public int getSessionGauge(String gameId) {
        GameSession session = getSession(gameId);
        return session.gauge;
    }

    public String compileAndExecute(String userCode, String userInput) throws Exception {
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
            throw new Exception("컴파일 타임아웃");
        }

        if (compileProcess.exitValue() != 0) {
            throw new Exception(readError(compileProcess));
        }

        ProcessBuilder runBuilder = new ProcessBuilder(
            "java", "-cp", tempDir.toString(), className
        );
        runBuilder.directory(tempDir.toFile());

        Process runProcess = runBuilder.start();

        // userInput을 stdin으로 제공
        if (!userInput.isEmpty()) {
            try (OutputStream os = runProcess.getOutputStream()) {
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
        try {
            Files.deleteIfExists(javaPath);
            Files.deleteIfExists(tempDir.resolve(className + ".class"));
        } catch (IOException e) {
            // 삭제 실패는 무시
        }

        return output.isEmpty() ? "(출력 없음)" : output;
    }

    public String compileAndExecute(String userCode) throws Exception {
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
            throw new Exception("컴파일 타임아웃");
        }

        if (compileProcess.exitValue() != 0) {
            throw new Exception(readError(compileProcess));
        }

        ProcessBuilder runBuilder = new ProcessBuilder(
            "java", "-cp", tempDir.toString(), className
        );
        runBuilder.directory(tempDir.toFile());

        Process runProcess = runBuilder.start();
        if (!runProcess.waitFor(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            runProcess.destroyForcibly();
            return "타임아웃: 무한 루프 의심";
        }

        if (runProcess.exitValue() != 0) {
            return "실행 오류:\n" + readError(runProcess);
        }

        String output = readOutput(runProcess);
        try {
            Files.deleteIfExists(javaPath);
            Files.deleteIfExists(tempDir.resolve(className + ".class"));
        } catch (IOException e) {
            // 삭제 실패는 무시
        }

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
