package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import java.awt.Graphics2D;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * 행성(챕터)별 게임 화면 옷. 색과 배경 그림만 정하고 게임 규칙은 건드리지 않는다.
 *
 * <p>이 클래스의 기본값이 지금 main 화면 모습 그대로다(지구). 행성마다 하위 클래스가 하나씩 있고
 * ({@link EarthSkin}, {@link MoonSkin}, {@link SaturnSkin}, {@link SunSkin}), 바꾸고 싶은 색·그림만
 * 덮어쓰면 된다. 덮어쓰지 않은 값은 기본 모습 그대로다. 어떤 챕터가 어떤 옷을 입는지는
 * {@link #forChapter(int)} 한 곳에서 정하고, 게임 화면은 {@link GamePanelBase#skin}으로 받아 쓴다.
 */
class PlanetSkin {
    static PlanetSkin forChapter(int chapterNumber) {
        return switch (chapterNumber) {
            case 1 -> EarthSkin.INSTANCE;
            case 2 -> MoonSkin.INSTANCE;
            case 3 -> SaturnSkin.INSTANCE;
            case 4 -> SunSkin.INSTANCE;
            default -> EarthSkin.INSTANCE;
        };
    }

    // ---- 글자 ----
    /** 본문 글자색. */
    Color ink() { return Theme.INK; }
    /** 설명·보조 글자색. */
    Color muted() { return Theme.MUTED; }
    /** 상단 작은 제목, 진행 표시 같은 포인트 색. */
    Color accent() { return Theme.PURPLE; }
    /** 힌트·소제목처럼 강조하는 글자색. */
    Color accentText() { return Theme.PURPLE_DARK; }
    Color success() { return Theme.GREEN; }
    Color danger() { return Theme.RED; }
    /** 테두리 선 색. */
    Color line() { return Theme.LINE; }

    // ---- 코드 상자 ----
    Color codeBackground() { return new Color(247, 248, 252); }
    Color codeInk() { return Theme.INK; }

    // ---- 난이도 선택 칩 ----
    Color chipSelected() { return new Color(241, 239, 255); }
    Color chipSelectedBorder() { return new Color(202, 194, 245); }
    Color chipIdle() { return Color.WHITE; }

    // ---- 개념 카드 ----
    Color cardBack() { return Theme.PURPLE; }
    Color cardBackBorder() { return Theme.PURPLE_DARK; }
    Color cardBackInk() { return Color.WHITE; }
    Color cardFace() { return Color.WHITE; }
    Color cardFaceInk() { return Theme.INK; }
    Color cardMatched() { return new Color(44, 166, 107); }

    // ---- 낱말 낙하 게임판 ----
    Color arenaSky() { return new Color(225, 245, 255); }
    Color arenaGround() { return new Color(198, 232, 247); }
    Color arenaBorder() { return new Color(116, 199, 232); }
    Color wordFill() { return new Color(255, 255, 255, 245); }
    Color wordBorder() { return new Color(32, 146, 202); }
    Color wordInk() { return Theme.INK; }
    /** 정답 수집 게임에서 지금 받으면 안 되는 카드의 테두리. */
    Color wordBorderWrong() { return new Color(232, 137, 111); }
    /** 게임판 위 배경 장식(구름 등). */
    Color arenaCloud() { return new Color(255, 255, 255, 180); }
    /** 게임판 위에 띄우는 안내 판의 바탕과 테두리. */
    Color panelFill() { return new Color(255, 255, 255, 228); }
    Color panelBorder() { return new Color(139, 186, 211); }

    /** 내용을 담는 카드 패널. */
    JPanel card() {
        return Theme.card();
    }

    /** 월드맵으로 돌아가기 같은 보조 버튼. */
    JButton ghostButton(String text) {
        return Theme.ghostButton(text);
    }

    /** 화면 전체 배경. 기본 옷은 바탕색만 쓰므로 아무것도 그리지 않는다. */
    void paintBackground(Graphics2D g, int width, int height) {
    }
}
