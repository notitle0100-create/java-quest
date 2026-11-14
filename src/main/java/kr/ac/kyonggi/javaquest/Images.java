package kr.ac.kyonggi.javaquest;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** 이미지 로딩(캐시)과 cover 방식 그리기를 모아 둔 도우미. */
final class Images {
    private static final String RESOURCE_DIR = "/kr/ac/kyonggi/javaquest/";
    private static final Path SOURCE_DIR = Path.of(
            "src", "main", "resources", "kr", "ac", "kyonggi", "javaquest");
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private Images() { }

    /** 클래스패스에서 먼저 찾고, 없으면 소스 폴더에서 읽는다. */
    static BufferedImage load(String name) {
        return CACHE.computeIfAbsent(name, Images::read);
    }

    private static BufferedImage read(String name) {
        try (InputStream in = Images.class.getResourceAsStream(RESOURCE_DIR + name)) {
            BufferedImage image = in != null
                    ? ImageIO.read(in)
                    : ImageIO.read(SOURCE_DIR.resolve(name).toFile());
            if (image == null) {
                throw new IOException("이미지 형식 오류");
            }
            return image;
        } catch (IOException e) {
            throw new IllegalStateException("이미지를 불러올 수 없습니다: " + name, e);
        }
    }

    /** 비율을 유지하면서 영역을 가득 채워 그린다. */
    static void drawCover(Graphics2D g, BufferedImage image, int width, int height) {
        double scale = Math.max(
                (double) width / image.getWidth(),
                (double) height / image.getHeight());
        int dw = (int) (image.getWidth() * scale);
        int dh = (int) (image.getHeight() * scale);
        g.drawImage(image, (width - dw) / 2, (height - dh) / 2, dw, dh, null);
    }
}