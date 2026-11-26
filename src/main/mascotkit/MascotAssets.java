package mascotkit;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;

/** 그림을 읽고 표시하는 선택적 UI 보조 클래스. 점수·해금·파일 저장 기능은 없다. */
public final class MascotAssets {
    public enum CharacterId { GIRYONG }
    public enum Expression { NEUTRAL, HAPPY, CRY, HINT }
    private record Key(CharacterId character, int stage, Expression expression) {}
    private final Map<Key, Frame> frames;

    /** 허용하는 성장 단계. 기룡이는 1~4다. (태닝은 이 프로젝트에서 쓰지 않아 제외) */
    private static final int MAX_STAGE = 4;

    private static int minStage(CharacterId character) {
        return 1;
    }

    public MascotAssets() throws IOException {
        Map<Key, Frame> loaded = new HashMap<>();
        Map<String, BufferedImage> sheets = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                resource("/mascot/sprites.txt"), StandardCharsets.UTF_8))) {
            String line;
            int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                // 일부 Windows 편집기가 붙이는 UTF-8 BOM을 첫 줄에서만 허용한다.
                if (number == 1 && line.startsWith("\uFEFF")) line = line.substring(1);
                if (line.isBlank() || line.startsWith("#")) continue;
                try {
                    String[] f = line.split("\t", -1);
                    if (f.length != 12) throw new IllegalArgumentException("필드 수");
                    CharacterId character = CharacterId.valueOf(f[0].toUpperCase(Locale.ROOT));
                    int stage = Integer.parseInt(f[1]);
                    if (stage < minStage(character) || stage > MAX_STAGE)
                        throw new IllegalArgumentException("단계");
                    Expression expression = Expression.valueOf(f[2].toUpperCase(Locale.ROOT));
                    // 명세가 리소스 폴더 밖의 파일을 참조하지 못하도록 이름을 고정한다.
                    String expected = f[0] + "-stage" + stage + "-expressions.png";
                    if (!f[3].equals(expected)) throw new IllegalArgumentException("파일 이름");
                    BufferedImage image = sheets.get(expected);
                    if (image == null) {
                        try (InputStream stream = resource("/mascot/sprites/" + expected)) {
                            image = ImageIO.read(stream);
                        }
                        if (image == null || !image.getColorModel().hasAlpha())
                            throw new IOException("투명 PNG가 아닙니다: " + expected);
                        sheets.put(expected, image);
                    }
                    int x = Integer.parseInt(f[4]), y = Integer.parseInt(f[5]);
                    int w = Integer.parseInt(f[6]), h = Integer.parseInt(f[7]);
                    double ax = Double.parseDouble(f[8]), ay = Double.parseDouble(f[9]);
                    int top = Integer.parseInt(f[10]), bottom = Integer.parseInt(f[11]);
                    if (x < 0 || y < 0 || w <= 0 || h <= 0 || (long)x+w > image.getWidth()
                            || (long)y+h > image.getHeight() || !Double.isFinite(ax)
                            || !Double.isFinite(ay) || ax < 0 || ax > w || ay < 0 || ay >= h
                            || top < 0 || bottom < top || bottom >= h)
                        throw new IllegalArgumentException("좌표 범위");
                    Key key = new Key(character, stage, expression);
                    if (loaded.put(key, new Frame(image, x, y, w, h, ax, ay, top, bottom)) != null)
                        throw new IllegalArgumentException("중복 키");
                } catch (IllegalArgumentException exception) {
                    throw new IOException("sprites.txt " + number + "행 오류: " + exception.getMessage(), exception);
                }
            }
        }
        // 누락된 표정은 다른 그림으로 몰래 대체하지 않고 로딩 시 알려준다.
        for (CharacterId character : CharacterId.values())
            for (int stage = minStage(character); stage <= MAX_STAGE; stage++)
                for (Expression expression : Expression.values())
                    if (!loaded.containsKey(new Key(character, stage, expression)))
                        throw new IOException("누락된 그림: " + character + "/" + stage + "/" + expression);
        frames = Map.copyOf(loaded);
    }

    private static InputStream resource(String name) throws IOException {
        InputStream stream = MascotAssets.class.getResourceAsStream(name);
        // 리소스 폴더가 클래스패스에 없을 때(IDE·javac 직접 실행)는 Theme/Images처럼 소스 폴더에서 읽는다.
        java.nio.file.Path source = java.nio.file.Path.of("src", "main", "resources", name.substring(1));
        if (stream == null && java.nio.file.Files.isRegularFile(source)) return java.nio.file.Files.newInputStream(source);
        if (stream == null) throw new FileNotFoundException("리소스를 찾을 수 없습니다: " + name
                + " (sprites.txt는 여기서 읽힘: " + MascotAssets.class.getResource("/mascot/sprites.txt") + ")");
        return stream;
    }

    /** stage는 게임 번호가 아니라 화면에 표시할 성장 단계다. 기룡이 1~4. */
    public Frame frame(CharacterId character, int stage, Expression expression) {
        Frame frame = frames.get(new Key(Objects.requireNonNull(character), stage,
                Objects.requireNonNull(expression)));
        if (frame == null) throw new IllegalArgumentException(
                "이 캐릭터에 없는 성장 단계입니다: " + character + " " + stage
                + " (기룡이 1~4)");
        return frame;
    }

    /** 원본 시트를 외부로 노출하지 않아 다른 화면이 이미지에 덧그리는 일을 방지한다. */
    public static final class Frame {
        private final BufferedImage sheet;
        private final int x, y, width, height, top, bottom;
        private final double anchorX, anchorY;
        private Frame(BufferedImage sheet, int x, int y, int width, int height,
                      double anchorX, double anchorY, int top, int bottom) {
            this.sheet=sheet; this.x=x; this.y=y; this.width=width; this.height=height;
            this.anchorX=anchorX; this.anchorY=anchorY; this.top=top; this.bottom=bottom;
        }
        public int width() { return width; }
        public int height() { return height; }
        public int visibleHeight() { return bottom-top+1; }
        public double anchorY() { return anchorY; }
        /** anchorScreenY가 발의 기준점이다. 같은 단계에서 표정을 바꿀 때 scale을 유지한다. */
        public void draw(Graphics2D graphics, double anchorScreenX, double anchorScreenY, double scale) {
            if (!Double.isFinite(scale) || scale <= 0 || scale > 20
                    || !Double.isFinite(anchorScreenX) || !Double.isFinite(anchorScreenY))
                throw new IllegalArgumentException("표시 좌표/배율 오류");
            int left=(int)Math.round(anchorScreenX-anchorX*scale);
            int upper=(int)Math.round(anchorScreenY-anchorY*scale);
            graphics.drawImage(sheet,left,upper,left+(int)Math.round(width*scale),
                    upper+(int)Math.round(height*scale),x,y,x+width,y+height,null);
        }
    }
}