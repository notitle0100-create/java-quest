package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * 행성(챕터)별 게임 화면 옷. 색과 배경 그림만 정하고 게임 규칙과 화면 배치는 건드리지 않는다.
 *
 * <p>행성마다 하위 클래스가 하나씩 있고({@link EarthSkin}, {@link MoonSkin}, {@link SaturnSkin}, {@link SunSkin}),
 * 바꾸고 싶은 색만 덮어쓰면 된다. 덮어쓰지 않은 값은 기본 모습 그대로다. 어떤 챕터가 어떤 옷을 입는지는
 * {@link #forChapter(int)} 한 곳에서 정하고, 게임 화면은 {@link GamePanelBase#skin}으로 받아 쓴다.
 *
 * <p>배경 그림은 네 옷 모두 {@link CosmosArt}가 그린다. 월드맵과 같은 코드로 그리므로 두 화면의 그림체가 같다.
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

    /** 이 옷이 입혀지는 행성 번호(챕터 번호와 같다). 배경 그림을 고르는 데 쓴다. */
    int chapter() {
        return CosmosArt.EARTH;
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

    /**
     * 화면 전체 배경: 이 챕터의 행성이 우상단에 걸린 우주. 그림은 크기별로 한 번만 그려 캐시한다.
     *
     * @param target 새 그림이 준비되면 다시 그리라고 알려 줄 화면 부품(그림을 그리는 바로 그 부품)
     */
    void paintBackground(Graphics2D g, Component target, int width, int height) {
        CosmosArt.drawChapter(g, target, chapter(), width, height);
    }

    /** 낙하 게임판 안쪽 배경(우주 바탕과 바닥 띠). 게임판 크기와 발판 위치는 바뀌지 않는다. */
    void paintArenaBackdrop(Graphics2D g, Component target, int width, int height) {
        CosmosArt.drawArena(g, target, chapter(), width, height);
    }

    // ---- 어두운 유리 옷의 공통 부품 (달·토성·태양·지구가 함께 쓴다) ----

    /** 반투명한 어두운 유리판 카드. 월드맵의 이름 상자와 같은 느낌이다. */
    static JPanel glassCard(Color glass, Color line) {
        return new GlassCard(glass, line);
    }

    /** 어두운 바탕에 맞춘 보조 버튼. */
    static JButton darkGhostButton(String text, Color ink, Color night, Color line) {
        JButton button = Theme.ghostButton(text);
        button.setForeground(ink);
        button.setBackground(night);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(line), BorderFactory.createEmptyBorder(9, 15, 9, 15)));
        return button;
    }

    private static final class GlassCard extends JPanel {
        private final Color glass;
        private final Color line;

        GlassCard(Color glass, Color line) {
            this.glass = glass;
            this.line = line;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(glass);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.setColor(line);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.dispose();
        }
    }
}
