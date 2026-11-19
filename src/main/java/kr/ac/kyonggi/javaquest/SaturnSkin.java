package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JPanel;

/** 토성(챕터 3) 옷. 월드맵의 토성과 같은 크림빛 줄무늬·보랏빛 고리 색을 어두운 우주 위에 쓴다. */
final class SaturnSkin extends PlanetSkin {
    static final SaturnSkin INSTANCE = new SaturnSkin();

    private static final Color INK = new Color(250, 247, 255);
    private static final Color MUTED = new Color(196, 190, 214);
    private static final Color GOLD = new Color(255, 204, 147);
    private static final Color GOLD_TEXT = new Color(255, 218, 166);
    private static final Color AMBER = new Color(232, 180, 126);
    private static final Color LINE = new Color(231, 224, 248, 70);
    private static final Color GLASS = new Color(13, 18, 36, 190);
    private static final Color NIGHT = new Color(24, 26, 50);
    private static final Color PLUM = new Color(88, 66, 91);
    private static final Color CREAM = new Color(247, 238, 226);
    private static final Color CREAM_INK = new Color(44, 34, 56);

    private SaturnSkin() {
    }

    @Override int chapter() { return CosmosArt.SATURN; }

    @Override Color ink() { return INK; }
    @Override Color muted() { return MUTED; }
    @Override Color accent() { return GOLD; }
    @Override Color accentText() { return GOLD_TEXT; }
    @Override Color success() { return new Color(126, 220, 166); }
    @Override Color danger() { return new Color(255, 128, 128); }
    @Override Color line() { return LINE; }

    @Override Color codeBackground() { return new Color(22, 24, 46); }
    @Override Color codeInk() { return new Color(240, 236, 250); }

    @Override Color chipSelected() { return new Color(79, 59, 98); }
    @Override Color chipSelectedBorder() { return AMBER; }
    @Override Color chipIdle() { return NIGHT; }

    @Override Color cardBack() { return PLUM; }
    @Override Color cardBackBorder() { return AMBER; }
    @Override Color cardBackInk() { return GOLD_TEXT; }
    @Override Color cardFace() { return CREAM; }
    @Override Color cardFaceInk() { return CREAM_INK; }
    @Override Color cardMatched() { return new Color(74, 140, 108); }

    @Override Color arenaSky() { return new Color(20, 21, 44); }
    @Override Color arenaGround() { return new Color(122, 93, 108); }
    @Override Color arenaBorder() { return AMBER; }
    @Override Color wordFill() { return new Color(247, 238, 226, 245); }
    @Override Color wordBorder() { return AMBER; }
    @Override Color wordInk() { return CREAM_INK; }
    @Override Color wordBorderWrong() { return new Color(196, 120, 130); }
    @Override Color arenaCloud() { return new Color(236, 181, 129, 38); }
    @Override Color panelFill() { return new Color(13, 18, 36, 215); }
    @Override Color panelBorder() { return new Color(232, 180, 126, 150); }

    @Override
    JPanel card() {
        return glassCard(GLASS, LINE);
    }

    @Override
    JButton ghostButton(String text) {
        return darkGhostButton(text, INK, NIGHT, LINE);
    }
}
