
package kr.ac.kyonggi.javaquest;

import javax.swing.*;
import javax.imageio.ImageIO;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

final class TravelPanel extends JPanel {

    private final BufferedImage background;
    private final BufferedImage spaceship;

    private Timer timer;
    private final Runnable onComplete;

    private long startTime;

    private static final int DURATION = 3800;
    private static final String RESOURCE_PATH =
        "src/main/resources/kr/ac/kyonggi/javaquest/";

    private double progress = 0;
    private boolean completed = false;

    TravelPanel(Runnable onComplete) {
        this.onComplete = onComplete;

        setLayout(new BorderLayout());
        setBackground(Color.BLACK);

        // 이미지 로딩
        background = loadImage("space-background.png");
        spaceship = loadImage("spaceship-giryong.png");

        // 애니메이션 타이머
        timer = new Timer(30, e -> updateAnimation());

        startTime = System.currentTimeMillis();
        timer.start();
    }

    // 이미지 로딩
    private BufferedImage loadImage(String fileName) {

        File file = new File(RESOURCE_PATH, fileName);

        try {
            if (!file.exists()) {
                throw new IllegalStateException(
                    "이미지를 찾을 수 없습니다: "
                    + file.getAbsolutePath()
                );
            }

            BufferedImage image = ImageIO.read(file);

            if (image == null) {
                throw new IllegalStateException(
                    "이미지 형식을 확인할 수 없습니다: "
                    + file.getAbsolutePath()
                );
            }

            return image;

        } catch (IOException ex) {
            throw new IllegalStateException(
                "이미지를 불러올 수 없습니다: "
                + file.getAbsolutePath(),
                ex
            );
        }
    }

    // 애니메이션 진행
    private void updateAnimation() {

        progress = Math.min(
            1.0,
            (double) (System.currentTimeMillis() - startTime)
                / DURATION
        );

        repaint();

        if (progress >= 1.0 && !completed) {
            completed = true;
            timer.stop();

            onComplete.run();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int w = getWidth();
        int h = getHeight();

        // 배경은 고정
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        drawCover(g2, background, 0, 0, w, h);

        g2.dispose();

        // 우주선 애니메이션
        Graphics2D shipGraphics =
            (Graphics2D) g.create();

        shipGraphics.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        // 부드러운 이동 곡선
        double eased = progress * progress
            * (3 - 2 * progress);

        // 출발 및 도착 위치
        // 화면 오른쪽 아래 -> 지구 오른쪽 위 표면
        double startCenterX = w * 0.86;
        double startCenterY = h * 0.82;

        double endCenterX = w * 0.22;
        double endCenterY = h * 0.76;

        // 우주선 크기
        int shipWidth = (int) (55 + eased * 250);

        int shipHeight = (int) (
            shipWidth * (double) spaceship.getHeight()
            / spaceship.getWidth()
        );

        // 우주선 중심 좌표 계산
        double centerX = startCenterX
            + (endCenterX - startCenterX) * eased;

        double centerY = startCenterY
            + (endCenterY - startCenterY) * eased;

        // 이미지 중심에 맞춰 그리기
        int shipX = (int) (
            centerX - shipWidth / 2.0
        );

        int shipY = (int) (
            centerY - shipHeight / 2.0
        );

        shipGraphics.drawImage(
            spaceship,
            shipX,
            shipY,
            shipWidth,
            shipHeight,
            null
        );

        // 마지막 흰색 페이드 효과
        if (progress > 0.82) {

            float alpha = (float) (
                (progress - 0.82) / 0.18
            );

            shipGraphics.setComposite(
                AlphaComposite.SrcOver.derive(alpha)
            );

            shipGraphics.setColor(Color.WHITE);
            shipGraphics.fillRect(0, 0, w, h);
        }

        shipGraphics.dispose();
    }

    // 배경 이미지 비율 유지
    private void drawCover(
        Graphics2D g2,
        BufferedImage image,
        int x,
        int y,
        int width,
        int height
    ) {

        double scale = Math.max(
            (double) width / image.getWidth(),
            (double) height / image.getHeight()
        );

        int drawWidth = (int) (
            image.getWidth() * scale
        );

        int drawHeight = (int) (
            image.getHeight() * scale
        );

        int drawX = x + (width - drawWidth) / 2;
        int drawY = y + (height - drawHeight) / 2;

        g2.drawImage(
            image,
            drawX,
            drawY,
            drawWidth,
            drawHeight,
            null
        );
    }

    // 화면에서 제거되면 애니메이션 정지
    @Override
    public void removeNotify() {

        if (timer != null) {
            timer.stop();
        }

        super.removeNotify();
    }
}
