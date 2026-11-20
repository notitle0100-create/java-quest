package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 달(챕터 2) 옷. 월드맵의 달과 같은 은회색·라벤더 빛을 어두운 우주 위에 쓴다. */
final class MoonSkin extends PlanetSkin {
    static final MoonSkin INSTANCE = new MoonSkin();

    private static final Color INK = new Color(242, 244, 251);
    private static final Color MUTED = new Color(185, 191, 212);
    private static final Color SILVER = new Color(174, 194, 230);
    private static final Color SILVER_BRIGHT = new Color(214, 226, 246);
    private static final Color LINE = new Color(214, 226, 246, 70);
    private static final Color GLASS = new Color(13, 17, 34, 209);
    private static final Color NIGHT = new Color(24, 27, 50);
    private static final Color SLATE = new Color(74, 78, 116);
    private static final Color ICE_FACE = new Color(237, 241, 250);
    private static final Color FACE_INK = new Color(42, 46, 66);

    private MoonSkin() {
    }

    @Override int chapter() { return CosmosArt.MOON; }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return SILVER; }
    @Override Color accentText() { return SILVER_BRIGHT; }
    @Override Color success() { return new Color(138, 214, 170); }
    @Override Color danger() { return new Color(240, 138, 138); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(24, 27, 50); }
    @Override Color codeInk() { return new Color(240, 236, 250); }

    @Override Color chipSelected() { return new Color(79, 75, 98); }
    @Override Color chipSelectedBorder() { return SILVER; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return SLATE; }
    @Override Color cardBackBorder() { return SILVER; }
    @Override Color cardBackInk() { return SILVER_BRIGHT; }
    @Override Color cardFace() { return ICE_FACE; }
    @Override Color cardFaceInk() { return FACE_INK; }
    @Override Color cardMatched() { return new Color(74, 140, 108); }

    @Override Color arenaSky() { return new Color(26, 28, 48); }
    @Override Color arenaGround() { return new Color(75, 82, 130); }
    @Override Color arenaBorder() { return SILVER; }
    @Override Color wordFill() { return new Color(237, 241, 250, 245); }
    @Override Color wordBorder() { return SILVER; }
    @Override Color wordInk() { return FACE_INK; }
    @Override Color wordBorderWrong() { return new Color(196, 130, 140); }
    @Override Color arenaCloud() { return new Color(174, 194, 230, 34); }
    @Override Color panelFill() { return new Color(13, 17, 34, 215); }
    @Override Color panelBorder() { return new Color(174, 194, 230, 150); }

    @Override
    JPanel card() {
        return glassCard(GLASS, LINE);
    }

    @Override
    JButton ghostButton(String text) {
        return darkGhostButton(text, INK, NIGHT, LINE);
    }
}
