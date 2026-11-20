package keywordfall;

import java.util.List;

/**
 * 화면이 그릴 수 있는 게임 상태 스냅샷(읽기 전용). 좌표 단위는 픽셀, 원점은 왼쪽 위.
 * 아이템이 정답인지 여부는 일부러 담지 않는다. 화면은 글자만 보고, 판정은 백엔드가 한다.
 */
public record KeywordFallState(int fieldWidth, int fieldHeight,
                               double playerX, double playerY, int playerRadius,
                               List<ItemView> items,
                               String topicName,
                               int health, int maxHealth,
                               int score, int totalScore,
                               int caughtCorrect, int totalCorrect,
                               long elapsedMillis, long limitMillis,
                               CatchEvent lastEvent) {

    public KeywordFallState {
        items = List.copyOf(items);
    }

    /** 떨어지는 키워드 하나. (x, y)는 중심 좌표. */
    public record ItemView(String label, double x, double y, int radius) {}

    /** 가장 최근에 닿은 아이템. 화면의 효과 표시용이며 아직 없으면 lastEvent는 null. */
    public record CatchEvent(boolean correct, String label, long atMillis) {}
}
