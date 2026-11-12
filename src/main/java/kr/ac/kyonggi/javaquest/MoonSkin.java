package kr.ac.kyonggi.javaquest;

/**
 * 달(챕터 2) 옷. 지금은 비어 있어서 기본 화면 모습 그대로다.
 * 이 행성 담당자가 달 느낌의 색과 배경을 만들 때 {@link PlanetSkin}의 메서드를 필요한 만큼 덮어쓴다.
 * 예: {@code @Override Color arenaSky() { ... }}, {@code @Override void paintBackground(...) { ... }}
 * 참고용 완성 예시는 {@link SaturnSkin}.
 */
final class MoonSkin extends PlanetSkin {
    static final MoonSkin INSTANCE = new MoonSkin();

    private MoonSkin() {
    }
}
