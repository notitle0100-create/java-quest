package keywordfall;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 낙하 게임 데이터(단어 그룹, 단어, 챕터별 규칙)를 txt에서 읽어 메모리에 보관한다. DB는 쓰지 않는다.
 *
 * <p>파일 형식(팀 규격과 동일): UTF-8, 구분자는 실제 탭, 첫 줄은 헤더.
 * 빈 줄과 '#'로 시작하는 줄은 무시한다. 필드 안에 탭이나 줄바꿈은 넣지 않는다.
 * <ul>
 *   <li>falling-topics.txt: topicId, name. 단어 그룹 목록.</li>
 *   <li>falling-keywords.txt: topicId, keyword. 그룹별 단어.</li>
 *   <li>falling-chapters.txt: chapterId, title, correctTopics, wrongTopics.
 *       챕터마다 받아야 할 그룹(정답)과 피해야 할 그룹(오답). 그룹은 쉼표로 여러 개를 쓸 수 있고,
 *       wrongTopics의 {@code *}는 정답 그룹을 뺀 나머지 전부를 뜻한다.</li>
 * </ul>
 * 규칙: 한 단어는 한 그룹에만 속한다. 한 챕터의 정답 그룹과 오답 그룹은 겹치지 않는다.
 * 형식이 틀리면 파일명과 줄 번호가 담긴 IOException을 던진다.
 */
public final class KeywordBank {

    public static final String TOPICS_FILE = "falling-topics.txt";
    public static final String KEYWORDS_FILE = "falling-keywords.txt";
    public static final String CHAPTERS_FILE = "falling-chapters.txt";

    /** 한 챕터의 규칙. 화면에 표시할 이름과 정답/오답 그룹. */
    public record ChapterRule(int chapterId, String title,
                              List<String> correctTopics, List<String> wrongTopics) {}

    private final Map<String, String> topicNames;            // topicId -> 표시 이름
    private final Map<String, List<String>> keywordsByTopic; // topicId -> 단어들
    private final Map<Integer, ChapterRule> rules;           // chapterId -> 규칙 (번호순)

    /** 이미 검증된 데이터로 만든다. 테스트와 load에서 쓴다. */
    KeywordBank(Map<String, String> topicNames, Map<String, List<String>> keywordsByTopic,
                Map<Integer, ChapterRule> rules) {
        this.topicNames = Map.copyOf(topicNames);
        Map<String, List<String>> copy = new LinkedHashMap<>();
        keywordsByTopic.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        this.keywordsByTopic = copy;
        this.rules = new TreeMap<>(rules);
    }

    /** dir 폴더에서 세 파일을 읽는다. */
    public static KeywordBank load(Path dir) throws IOException {
        Map<String, String> topicNames = new LinkedHashMap<>();
        for (Row r : readTable(dir.resolve(TOPICS_FILE), "topicId", "name")) {
            if (topicNames.put(r.cols[0], r.cols[1]) != null) {
                throw r.error("주제 ID가 중복됩니다: " + r.cols[0]);
            }
        }
        if (topicNames.size() < 2) {
            throw new IOException(TOPICS_FILE + ": 그룹이 2개 이상 필요합니다(피해야 할 단어를 만들기 위해).");
        }

        Map<String, List<String>> keywords = new LinkedHashMap<>();
        topicNames.keySet().forEach(id -> keywords.put(id, new ArrayList<>()));
        Map<String, String> ownerOf = new LinkedHashMap<>(); // 단어 -> 소속 그룹(중복 소속 검사)
        for (Row r : readTable(dir.resolve(KEYWORDS_FILE), "topicId", "keyword")) {
            List<String> list = keywords.get(r.cols[0]);
            if (list == null) {
                throw r.error("알 수 없는 주제 ID입니다: " + r.cols[0]);
            }
            String previous = ownerOf.put(r.cols[1], r.cols[0]);
            if (previous != null) {
                throw r.error("단어 '" + r.cols[1] + "'가 두 그룹(" + previous + ", " + r.cols[0]
                        + ")에 있습니다. 한 단어는 한 그룹에만 속해야 합니다.");
            }
            list.add(r.cols[1]);
        }
        for (Map.Entry<String, List<String>> e : keywords.entrySet()) {
            if (e.getValue().isEmpty()) {
                throw new IOException(KEYWORDS_FILE + ": 주제 " + e.getKey() + "에 단어가 없습니다.");
            }
        }

        Map<Integer, ChapterRule> rules = new LinkedHashMap<>();
        for (Row r : readTable(dir.resolve(CHAPTERS_FILE), "chapterId", "title", "correctTopics", "wrongTopics")) {
            int chapterId;
            try {
                chapterId = Integer.parseInt(r.cols[0]);
            } catch (NumberFormatException ex) {
                throw r.error("챕터 번호가 정수가 아닙니다: " + r.cols[0]);
            }
            List<String> correct = parseTopicList(r, r.cols[2], topicNames.keySet());
            List<String> wrong;
            if (r.cols[3].equals("*")) {
                wrong = new ArrayList<>(topicNames.keySet());
                wrong.removeAll(correct);
            } else {
                wrong = parseTopicList(r, r.cols[3], topicNames.keySet());
            }
            if (wrong.isEmpty()) {
                throw r.error("피해야 할 그룹이 비어 있습니다.");
            }
            for (String t : correct) {
                if (wrong.contains(t)) {
                    throw r.error("그룹 " + t + "가 정답과 오답 양쪽에 있습니다.");
                }
            }
            // 한 판에 나오는 개수보다 후보 단어가 적으면 같은 단어가 반복되므로 데이터를 읽을 때 막는다.
            int goodCount = 0;
            for (String t : correct) {
                goodCount += keywords.get(t).size();
            }
            int badCount = 0;
            for (String t : wrong) {
                badCount += keywords.get(t).size();
            }
            if (goodCount < KeywordFallManager.CORRECT_COUNT) {
                throw r.error("정답 단어가 " + goodCount + "개뿐입니다. 한 판에 " + KeywordFallManager.CORRECT_COUNT
                        + "개가 나오는데 같은 단어가 반복되면 안 되므로 최소 " + KeywordFallManager.CORRECT_COUNT
                        + "개가 필요합니다.");
            }
            if (badCount < KeywordFallManager.WRONG_COUNT) {
                throw r.error("오답 단어가 " + badCount + "개뿐입니다. 한 판에 " + KeywordFallManager.WRONG_COUNT
                        + "개가 나오는데 같은 단어가 반복되면 안 되므로 최소 " + KeywordFallManager.WRONG_COUNT
                        + "개가 필요합니다.");
            }
            if (rules.put(chapterId, new ChapterRule(chapterId, r.cols[1], correct, wrong)) != null) {
                throw r.error("챕터 번호가 중복됩니다: " + chapterId);
            }
        }
        if (rules.isEmpty()) {
            throw new IOException(CHAPTERS_FILE + ": 챕터 규칙이 하나도 없습니다.");
        }
        return new KeywordBank(topicNames, keywords, rules);
    }

    private static List<String> parseTopicList(Row r, String text, Set<String> knownTopics) throws IOException {
        Set<String> result = new LinkedHashSet<>();
        for (String part : text.split(",", -1)) {
            String id = part.strip();
            if (id.isEmpty()) {
                throw r.error("그룹 목록에 빈 항목이 있습니다: " + text);
            }
            if (id.equals("*")) {
                throw r.error("*는 오답 그룹 칸에서만 단독으로 쓸 수 있습니다.");
            }
            if (!knownTopics.contains(id)) {
                throw r.error("알 수 없는 주제 ID입니다: " + id);
            }
            if (!result.add(id)) {
                throw r.error("그룹이 중복되어 있습니다: " + id);
            }
        }
        return new ArrayList<>(result);
    }

    /** 데이터에 있는 챕터 번호들(오름차순). */
    public List<Integer> chapterIds() {
        return List.copyOf(rules.keySet());
    }

    /** 챕터의 표시 이름(주제). 규칙이 없는 챕터는 IllegalArgumentException. */
    public String chapterTitle(int chapterId) {
        return rule(chapterId).title();
    }

    /** 챕터에서 받아야 하는 단어들(정답 후보). */
    public List<String> correctWords(int chapterId) {
        return wordsOf(rule(chapterId).correctTopics());
    }

    /** 챕터에서 피해야 하는 단어들(오답 후보). */
    public List<String> wrongWords(int chapterId) {
        return wordsOf(rule(chapterId).wrongTopics());
    }

    /** 그룹 하나의 단어들. */
    public List<String> keywordsOf(String topicId) {
        topicName(topicId);
        return keywordsByTopic.get(topicId);
    }

    public String topicName(String topicId) {
        String name = topicNames.get(topicId);
        if (name == null) {
            throw new IllegalArgumentException("알 수 없는 주제 ID입니다: " + topicId);
        }
        return name;
    }

    private ChapterRule rule(int chapterId) {
        ChapterRule rule = rules.get(chapterId);
        if (rule == null) {
            throw new IllegalArgumentException("낙하 게임 규칙이 없는 챕터입니다: " + chapterId);
        }
        return rule;
    }

    private List<String> wordsOf(List<String> topicIds) {
        List<String> words = new ArrayList<>();
        for (String id : topicIds) {
            words.addAll(keywordsByTopic.get(id));
        }
        return words;
    }

    // ---- txt 읽기 ----

    private record Row(Path file, int lineNo, String[] cols) {
        IOException error(String message) {
            return new IOException(file.getFileName() + ":" + lineNo + " " + message);
        }
    }

    private static List<Row> readTable(Path file, String... header) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8); // UTF-8이 아니면 IOException
        List<Row> rows = new ArrayList<>();
        boolean headerSeen = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i == 0 && line.startsWith("﻿")) {
                line = line.substring(1); // 메모장이 붙이는 BOM 제거
            }
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] cols = line.split("\t", -1);
            if (cols.length != header.length) {
                throw new IOException(file.getFileName() + ":" + (i + 1) + " 열이 " + header.length
                        + "개여야 합니다(탭으로 구분). 실제: " + cols.length + "개");
            }
            for (int c = 0; c < cols.length; c++) {
                cols[c] = cols[c].strip();
            }
            if (!headerSeen) {
                if (!String.join("\t", cols).equals(String.join("\t", header))) {
                    throw new IOException(file.getFileName() + ":" + (i + 1) + " 첫 줄은 헤더("
                            + String.join(", ", header) + ")여야 합니다.");
                }
                headerSeen = true;
                continue;
            }
            for (String col : cols) {
                if (col.isEmpty()) {
                    throw new IOException(file.getFileName() + ":" + (i + 1) + " 비어 있는 칸이 있습니다.");
                }
            }
            rows.add(new Row(file, i + 1, cols));
        }
        if (!headerSeen) {
            throw new IOException(file.getFileName() + ": 헤더 줄이 없습니다.");
        }
        return rows;
    }
}
