package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 태양(챕터 4) 옷. 월드맵의 태양과 같은 코랄·테라코타 빛을 어두운 우주 위에 쓴다. */
final class SunSkin extends PlanetSkin {
    static final SunSkin INSTANCE = new SunSkin();

    private static final Color INK = new Color(253, 244, 238);
    private static final Color MUTED = new Color(214, 185, 172);
    private static final Color ORANGE = new Color(255, 138, 75);
    private static final Color ORANGE_BRIGHT = new Color(255, 183, 107);
    private static final Color LINE = new Color(255, 200, 160, 70);
    private static final Color GLASS = new Color(30, 14, 22, 207);
    private static final Color NIGHT = new Color(40, 20, 30);
    private static final Color EMBER = new Color(116, 50, 54);
    private static final Color CREAM = new Color(247, 238, 226);
    private static final Color CREAM_INK = new Color(56, 32, 30);

    private SunSkin() {
    }

    @Override int chapter() { return CosmosArt.SUN; }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return ORANGE; }
    @Override Color accentText() { return ORANGE_BRIGHT; }
    @Override Color success() { return new Color(136, 204, 150); }
    @Override Color danger() { return new Color(255, 128, 118); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(34, 18, 26); }
    @Override Color codeInk() { return new Color(250, 238, 230); }

    @Override Color chipSelected() { return new Color(96, 44, 48); }
    @Override Color chipSelectedBorder() { return ORANGE; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return EMBER; }
    @Override Color cardBackBorder() { return ORANGE; }
    @Override Color cardBackInk() { return ORANGE_BRIGHT; }
    @Override Color cardFace() { return CREAM; }
    @Override Color cardFaceInk() { return CREAM_INK; }
    @Override Color cardMatched() { return new Color(74, 140, 108); }

    @Override Color arenaSky() { return new Color(30, 18, 30); }
    @Override Color arenaGround() { return new Color(138, 63, 72); }
    @Override Color arenaBorder() { return ORANGE; }
    @Override Color wordFill() { return new Color(247, 238, 226, 245); }
    @Override Color wordBorder() { return ORANGE; }
    @Override Color wordInk() { return CREAM_INK; }
    @Override Color wordBorderWrong() { return new Color(196, 120, 110); }
    @Override Color arenaCloud() { return new Color(255, 160, 100, 36); }
    @Override Color panelFill() { return new Color(30, 14, 22, 215); }
    @Override Color panelBorder() { return new Color(255, 160, 100, 150); }

    @Override
    JPanel card() {
        return glassCard(GLASS, LINE);
    }

    @Override
    JButton ghostButton(String text) {
        return darkGhostButton(text, INK, NIGHT, LINE);
    }
}
