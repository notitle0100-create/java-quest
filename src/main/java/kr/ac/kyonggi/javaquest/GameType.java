package kr.ac.kyonggi.javaquest;

public enum GameType {
    MATCHING("코드 짝 맞추기", "코드와 개념을 연결해 문법 구조를 익혀요"),
    TYPING("코드 밀어내기", "정확한 타이핑으로 상대를 밀어내요"),
    STACK("정답 담기", "기룡이를 좌우로 움직여 정답 카드를 받아요"),
    BUG_HUNTER("버그 헌터", "정상 코드와 비교해 오류를 찾아요");

    private final String title;
    private final String description;

    GameType(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
