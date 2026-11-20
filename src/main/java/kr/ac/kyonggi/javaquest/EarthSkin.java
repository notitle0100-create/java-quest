package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * 지구(챕터 1) 옷. 월드맵의 지구와 같은 푸른 바다·대기권 빛을 어두운 우주 위에 쓴다.
 * 달·토성·태양 옷과 같은 어두운 유리판 계열이라 네 챕터가 한 세트로 보인다.
 */
final class EarthSkin extends PlanetSkin {
    static final EarthSkin INSTANCE = new EarthSkin();

    private static final Color INK = new Color(240, 246, 255);
    private static final Color MUTED = new Color(180, 198, 226);
    /** 대기권의 푸른 빛(지구 후광과 같은 계열). */
    private static final Color SKY = new Color(139, 188, 255);
    private static final Color SKY_BRIGHT = new Color(207, 228, 255);
    private static final Color LINE = new Color(176, 208, 255, 70);
    private static final Color GLASS = new Color(10, 20, 46, 205);
    private static final Color NIGHT = new Color(18, 30, 60);
    /** 지구 바다색(#4a86cc)을 카드 뒷면에 어둡게 옮긴 색. */
    private static final Color OCEAN = new Color(46, 92, 168);
    private static final Color FACE = new Color(238, 245, 255);
    private static final Color FACE_INK = new Color(28, 42, 74);

    private EarthSkin() {
    }

    @Override int chapter() { return CosmosArt.EARTH; }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return SKY; }
    @Override Color accentText() { return SKY_BRIGHT; }
    @Override Color success() { return new Color(126, 214, 160); }
    @Override Color danger() { return new Color(240, 138, 138); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(12, 22, 48); }
    @Override Color codeInk() { return new Color(234, 243, 255); }

    @Override Color chipSelected() { return new Color(36, 66, 118); }
    @Override Color chipSelectedBorder() { return SKY; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return OCEAN; }
    @Override Color cardBackBorder() { return SKY; }
    @Override Color cardBackInk() { return SKY_BRIGHT; }
    @Override Color cardFace() { return FACE; }
    @Override Color cardFaceInk() { return FACE_INK; }
    @Override Color cardMatched() { return new Color(74, 150, 110); }

    @Override Color arenaSky() { return new Color(14, 24, 52); }
    @Override Color arenaGround() { return new Color(47, 111, 94); }
    @Override Color arenaBorder() { return SKY; }
    @Override Color wordFill() { return new Color(238, 246, 255, 245); }
    @Override Color wordBorder() { return SKY; }
    @Override Color wordInk() { return FACE_INK; }
    @Override Color wordBorderWrong() { return new Color(200, 130, 140); }
    @Override Color arenaCloud() { return new Color(139, 188, 255, 34); }
    @Override Color panelFill() { return new Color(10, 20, 46, 215); }
    @Override Color panelBorder() { return new Color(139, 188, 255, 150); }

    @Override
    JPanel card() {
        return glassCard(GLASS, LINE);
    }

    @Override
    JButton ghostButton(String text) {
        return darkGhostButton(text, INK, NIGHT, LINE);
    }
}
