package kr.ac.kyonggi.javaquest;

public enum GameType {
    MATCHING("개념 카드", "용어와 설명 카드를 뒤집어 짝을 맞춰요"),
    TYPING("오류 수정", "Java 코드의 오류를 찾아 고쳐요"),
    STACK("정답 수집", "기룡이를 움직여 Java 코드 줄을 순서대로 받아요"),
    BUG_HUNTER("코딩 보스", "조건을 충족하는 코드를 작성해 보스를 공략해요");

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
