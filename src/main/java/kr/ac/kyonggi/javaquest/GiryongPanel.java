package kr.ac.kyonggi.javaquest;

import java.awt.*;
import javax.swing.*;

import mascotkit.MascotAssets;

/**
 * 게임 패널들이 함께 쓰는 기룡이 표시 패널.
 * 행성에 맞는 성장 단계의 기룡이를 그리고, 표정만 바꾼다.
 * 정답/점수 판정은 하지 않는다. 상태 변경은 Swing EDT에서 호출한다.
 */
final class GiryongPanel extends JPanel {
    private static final int MAX_STAGE = 4;

    /** 크기 조절은 이 값들만 바꾸면 된다. */
    private static final double DEFAULT_SCALE = 0.2;
    private static final int FACE_MILLIS = 1200;

    /** 에셋은 한 번만 읽어 모든 화면이 공유한다. 실패하면 null. */
    private static final class AssetsHolder {
        static final MascotAssets ASSETS = load();

        private static MascotAssets load() {
            try {
                return new MascotAssets();
            } catch (Exception | Error e) {
                System.err.println("[Mascot] 스프라이트 로딩 실패: " + e);
                return null;
            }
        }
    }

    /** 공유 스프라이트 에셋 (로딩 실패 시 null). */
    static MascotAssets assets() {
        return AssetsHolder.ASSETS;
    }

    /** 이 미션이 속한 행성 번호(0~3). 지금은 챕터 번호 - 1 을 사용한다. */
    static int planetIndex(Mission mission) {
        return Math.max(0, Math.min(MAX_STAGE - 1, mission.chapterNumber() - 1));
    }

    private final int stage;
    private double scale;
    private MascotAssets.Expression expression = MascotAssets.Expression.NEUTRAL;
    /** 오답 표정 뒤에 돌아갈 표정 (기본은 NEUTRAL) */
    private MascotAssets.Expression restExpression = MascotAssets.Expression.NEUTRAL;
    private final Timer resetTimer;
    /** 스프라이트 그리기 실패 로그를 한 번만 남기기 위한 플래그 */
    private boolean drawFailureLogged;

    GiryongPanel(Mission mission) {
        this(mission, DEFAULT_SCALE);
    }

    /** FIT: 고정 배율 대신 패널에 들어가는 가장 큰 크기로 그린다. */
    static final double FIT = 0;

    /** scale: 스프라이트 배율. 패널 크기도 이 값에 맞춰 정해진다. FIT이면 기본 크기를 최소로 두고 늘어난 만큼 키운다. */
    GiryongPanel(Mission mission, double scale) {
        this.stage = planetIndex(mission) + 1;
        this.scale = scale;

        setOpaque(false);
        double sizeScale = scale == FIT ? DEFAULT_SCALE : scale;
        Dimension size = new Dimension((int) Math.round(450 * sizeScale), (int) Math.round(880 * sizeScale));
        setPreferredSize(size);
        setMinimumSize(size);

        resetTimer = new Timer(FACE_MILLIS, event -> show(restExpression));
        resetTimer.setRepeats(false);
    }

    /** 정답 표정. 잠깐 보여준 뒤 기본(또는 지정한) 표정으로 돌아간다. */
    void showHappy() {
        show(MascotAssets.Expression.HAPPY);
        resetTimer.restart();
    }

    /** 오답 표정. 잠깐 보여준 뒤 기본(또는 지정한) 표정으로 돌아간다. */
    void showCry() {
        show(MascotAssets.Expression.CRY);
        resetTimer.restart();
    }

    /** 기본 표정을 바꾼다. 예: 힌트가 열리면 HINT. */
    void setRestExpression(MascotAssets.Expression next) {
        restExpression = next;
        if (!resetTimer.isRunning()) show(next);
    }

    /** 화면을 떠날 때 호출한다. */
    void stop() {
        resetTimer.stop();
    }

    private void show(MascotAssets.Expression next) {
        if (expression == next) return;
        expression = next;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            if (!drawSprite(g2)) {
                // 스프라이트를 쓸 수 없을 때만 기존 기룡이로 대신한다.
                Theme.drawGiryong(g2, (getWidth() - 76) / 2, getHeight() - 125, 76, 125);
            }
        } finally {
            g2.dispose();
        }
    }

    /** 창 크기에 맞춰 스프라이트 배율과 패널 크기를 바꾼다. */
    void setScale(double value) {
        scale = value;
        double sizeScale = scale == FIT ? DEFAULT_SCALE : scale;
        Dimension size = new Dimension((int) Math.round(450 * sizeScale), (int) Math.round(880 * sizeScale));
        setPreferredSize(size);
        setMinimumSize(size);
        repaint();
    }

    private boolean drawSprite(Graphics2D g2) {
        MascotAssets assets = AssetsHolder.ASSETS;
        if (assets == null) return false;

        try {
            // 가로 중심, 발 기준점. 표정이 바뀌어도 이 값은 고정한다.
            MascotAssets.Frame frame = assets.frame(MascotAssets.CharacterId.GIRYONG, stage, expression);
            // FIT: 보이는 부분(발~머리)이 패널 높이, 프레임 폭이 패널 폭을 넘지 않는 가장 큰 배율.
            double drawScale = scale != FIT ? scale
                    : Math.min(getWidth() / (double) frame.width(), (getHeight() - 3) / (double) frame.visibleHeight());
            if (drawScale <= 0) return true;
            frame.draw(g2, getWidth() / 2, getHeight() - 3, drawScale);
            return true;
        } catch (RuntimeException e) {
            if (!drawFailureLogged) {
                drawFailureLogged = true;
                System.err.println("[Giryong] stage " + stage + " 스프라이트를 그리지 못함: " + e);
            }
            return false;
        }
    }
}