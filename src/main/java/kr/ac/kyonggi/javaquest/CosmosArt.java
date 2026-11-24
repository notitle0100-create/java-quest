package kr.ac.kyonggi.javaquest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;

/**
 * 월드맵과 게임 화면이 함께 쓰는 우주 배경 그림 모듈 (2D 평면 셀 셰이딩).
 *
 * <p>같은 행성 그리기 코드를 월드맵(네 행성이 한 화면에), 게임 화면(챕터 행성 하나를 크게),
 * 낙하 게임판(행성 없이 우주 바탕)이 모두 쓴다. 그래서 색과 모양이 서로 어긋날 수 없다.
 * 게임 규칙과 화면 배치는 건드리지 않고 배경 그림만 책임진다.
 *
 * <ul>
 *   <li>깔끔한 벡터 도형과 셀 셰이딩만 쓴다. 사진 같은 질감 노이즈, 난수, 불꽃 입자, 지형 표현은 쓰지 않는다.
 *       같은 입력이면 항상 같은 그림이 나온다.</li>
 *   <li>행성 안의 구름(알약 RoundRectangle2D), 대륙·반점(베지에 Path2D), 크레이터·줄무늬(Ellipse2D·알약)는
 *       모두 도형으로 그린 뒤 행성 원에 {@link Area#intersect}로 잘라 가장자리가 칼같이 떨어진다.</li>
 *   <li>입체감은 그라데이션 대신 행성 원에서 빛 쪽으로 어긋난 원을 {@link Area#subtract}로 뺀
 *       초승달 그림자 3단(+ 빛 받는 가장자리 초승달)으로 표현한다.</li>
 *   <li>그림은 크기·화면 배율별로 한 번만 그려 캐시한다. 창 크기가 바뀌면 낡은 그림을 늘려 쓰면서
 *       백그라운드에서 다시 그려, 크기를 끄는 동안에도 화면이 끊기지 않는다.</li>
 * </ul>
 */
final class CosmosArt {
    private CosmosArt() {
    }

    /** 행성 번호. 챕터 번호와 같다(1 지구, 2 달, 3 토성, 4 태양). */
    static final int EARTH = 1, MOON = 2, SATURN = 3, SUN = 4;

    // ================================================================
    //  배치
    // ================================================================
    /**
     * 월드맵 배치의 기준 가로세로비. 월드맵은 상단 바와 하단 메뉴가 남아 있어서 실제 영역이 약 1.9~2.0 : 1이다.
     * 행성 크기의 기준 길이는 U = min(너비 / WORLD_ASPECT, 높이)이다.
     */
    static final double WORLD_ASPECT = 1.9;

    /**
     * 월드맵 행성 배치 {x(너비 비율), y(높이 비율), 반지름(U 비율)}.
     * 지구(위) → 달(아래) → 토성(위) → 태양(아래)로 엇갈려 놓아, 길이 왼쪽에서 오른쪽으로 물결치며 이어지게 한다.
     * 이웃한 행성 사이 간격이 어느 곳이나 비슷하게 좁아서(약 40~52px) 길 위 스테이지 카드가 각자 행성 위에 걸친다.
     * 네 행성의 몸통 크기를 거의 같게 두고(토성은 고리가 있어 몸통을 조금 작게), 화면을 가득 채우도록 크게 잡았다.
     */
    private static final double[][] WORLD = {
        {0.172, 0.290, 0.281},   // 지구: 좌상단
        {0.395, 0.712, 0.271},   // 달: 지구 오른쪽 아래
        {0.600, 0.280, 0.258},   // 토성: 위쪽 가운데 오른쪽 (고리는 반지름의 약 1.8배까지)
        {0.835, 0.672, 0.274}};  // 태양: 우하단 (코로나 링은 반지름의 약 1.9배까지)

    /**
     * 행성들이 퍼질 수 있는 최대 폭·높이(U 배수). 창이 이보다 더 넓거나 높으면 행성 무리는 가운데에 두고
     * 남는 부분은 우주 바탕으로 둔다. 아주 넓거나 아주 높은 창에서 행성 사이가 멀어져
     * 카드가 행성 밖으로 밀려나는 것을 막는다.
     */
    private static final double WORLD_MAX_SPREAD = 2.1, WORLD_MAX_HEIGHT = 1.12;

    /** 토성 고리의 바깥 끝(토성 반지름 배수). 고리가 너무 커 보이지 않도록 작게 둔다. */
    static final double SATURN_RING_REACH = 1.78;

    /** 게임 화면 행성 배치 {x(너비 비율), y(높이 비율), 반지름(min(너비, 높이) 비율)}. 우상단에 크게 걸친다. */
    private static final double[][] CHAPTER = {
        {0.80, 0.24, 0.29},   // 지구
        {0.80, 0.24, 0.285},  // 달
        {0.78, 0.24, 0.27},   // 토성 (고리가 있어 몸통을 조금 작게)
        {0.80, 0.25, 0.29}};  // 태양

    /** 낙하 게임판 맨 아래 바닥 띠의 높이. CatchGamePanel의 발판 위치와 같은 값이라 바꾸지 않는다. */
    static final int ARENA_GROUND = 29;

    /** 빛이 오는 방향(왼쪽 위, 길이 1). 그림자는 반대쪽(오른쪽 아래)에 생긴다. */
    private static final double LX = -0.62, LY = -0.785;

    // 우주 바탕: 딥 네이비 → 다크 퍼플. 인게임 챕터 배경처럼 어둡고 채도를 낮췄다.
    private static final int BG_TOP = 0x0d1328, BG_BOTTOM = 0x1c1230;

    /** 구역별 바탕 광채 색과 세기(지구 딥 블루, 달 미드나잇 네이비, 토성 다크 퍼플, 태양 딥 버건디). */
    private static final int[] ZONE_HEX = {0x15307a, 0x13204a, 0x321f58, 0x4e1634};
    private static final double[] ZONE_ALPHA = {0.30, 0.30, 0.38, 0.38};
    /** 바탕 광채가 퍼지는 범위(행성 반지름 배수). */
    private static final double ZONE_REACH = 3.6;

    /** 낙하 게임판 바닥 띠 색 {본체, 윗면 밝은 선}. 행성의 땅 색(풀빛 / 은회색 / 크림 갈색 / 테라코타). */
    private static final int[] GROUND_HEX = {0x2f6f5e, 0x4b5282, 0x7a5d6c, 0x8a3f48};
    private static final int[] GROUND_LIGHT_HEX = {0x72c78a, 0xb3b9d8, 0xe3c08f, 0xf08a63};

    private record Zone(double cx, double cy, double radius, int hex, double alpha) {
    }

    static int clampChapter(int chapter) {
        return Math.max(EARTH, Math.min(SUN, chapter));
    }

    /** 월드맵에서 네 행성(지구, 달, 토성, 태양 순)의 위치와 크기. 월드맵 경로·노드 배치도 이것을 기준으로 한다. */
    static Orb[] worldOrbs(int w, int h) {
        final double u = worldUnit(w, h);
        final double spread = Math.min(w, WORLD_MAX_SPREAD * u), height = Math.min(h, WORLD_MAX_HEIGHT * u);
        final double left = (w - spread) / 2, top = (h - height) / 2;
        Orb[] orbs = new Orb[4];
        for (int i = 0; i < 4; i++) {
            orbs[i] = new Orb(left + WORLD[i][0] * spread, top + WORLD[i][1] * height, WORLD[i][2] * u);
        }
        return orbs;
    }

    /** 월드맵 크기의 기준 길이 U */
    static double worldUnit(int w, int h) {
        return Math.min(w / WORLD_ASPECT, h);
    }

    // ================================================================
    //  그리기 진입점 (캐시됨)
    // ================================================================
    /** 월드맵 배경(네 행성)을 (0,0)~(w,h)에 그린다. */
    static void drawWorld(Graphics2D g, Component target, int w, int h) {
        drawWorld(g, target, w, h, 0);
    }

    /**
     * 월드맵 배경을 그린다. lockedMask의 i번째 비트(0=지구 … 3=태양)가 1이면 그 행성은 아직 못 가는 곳이라
     * 회색 그림자 형체와 "?"로 그린다.
     */
    static void drawWorld(Graphics2D g, Component target, int w, int h, int lockedMask) {
        final int mask = lockedMask & 0xF;
        drawCached(g, target, "world" + mask, w, h, (ww, hh, sc) -> renderWorld(ww, hh, sc, mask));
    }

    /** 게임 화면 배경(챕터 행성 하나)을 (0,0)~(w,h)에 그린다. */
    static void drawChapter(Graphics2D g, Component target, int chapter, int w, int h) {
        final int c = clampChapter(chapter);
        drawCached(g, target, "chapter" + c, w, h, (ww, hh, sc) -> renderChapter(c, ww, hh, sc));
    }

    /** 낙하 게임판 안쪽 배경(우주 바탕 + 바닥 띠)을 (0,0)~(w,h)에 그린다. */
    static void drawArena(Graphics2D g, Component target, int chapter, int w, int h) {
        final int c = clampChapter(chapter);
        drawCached(g, target, "arena" + c, w, h, (ww, hh, sc) -> renderArena(c, ww, hh, sc));
    }

    // ================================================================
    //  렌더링 (논리 크기 w x h 를 scale 배 해상도로 그린다)
    // ================================================================
    /** 월드맵 배경: 하나의 우주에 지구·달·토성·태양이 함께 떠 있다. */
    static BufferedImage renderWorld(int width, int height, double scale) {
        return renderWorld(width, height, scale, 0);
    }

    /** 월드맵 배경. lockedMask의 비트가 1인 행성은 광채·색 없이 회색 그림자 형체와 "?"로 그린다. */
    static BufferedImage renderWorld(int width, int height, double scale, int lockedMask) {
        final Scene s = new Scene(width, height, scale);
        BufferedImage image = new BufferedImage(s.pw, s.ph, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = open(image, s);
        Orb[] orbs = worldOrbs(s.w, s.h);
        List<Zone> zones = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            zones.add(isLocked(lockedMask, i)
                    ? new Zone(orbs[i].cx, orbs[i].cy, ZONE_REACH * orbs[i].r, LOCKED_ZONE_HEX, LOCKED_ZONE_ALPHA)
                    : new Zone(orbs[i].cx, orbs[i].cy, ZONE_REACH * orbs[i].r, ZONE_HEX[i], ZONE_ALPHA[i]));
        }
        paintCosmos(g, s, zones, 0);
        // 광채·후광·링은 몸통보다 먼저 모두 깔아 둔다. 행성이 가까워도 이웃 행성의 광채가 얼굴을 덮지 않는다.
        for (int i = 0; i < 4; i++) {
            if (!isLocked(lockedMask, i)) paintAura(g, i, orbs[i], true);
        }
        for (int i = 0; i < 4; i++) {
            if (isLocked(lockedMask, i)) paintLockedSilhouette(g, i, orbs[i]);
            else paintBody(g, i, orbs[i]);
        }
        g.dispose();
        return image;
    }

    private static boolean isLocked(int lockedMask, int planet) {
        return (lockedMask >> planet & 1) != 0;
    }

    /** 못 가는 행성 주변의 바탕 광채: 색 없이 어두운 청회색으로 은은하게 */
    private static final int LOCKED_ZONE_HEX = 0x262b52;
    private static final double LOCKED_ZONE_ALPHA = 0.20;

    /**
     * 아직 못 간 행성: 회색 그림자 같은 형체만 남기고 아래쪽에 큼직한 "?"를 올린다(길과 카드가 지나는 윗부분을 피해서).
     * 토성은 고리 실루엣도 남겨 어느 행성인지 짐작되게 한다.
     */
    private static void paintLockedSilhouette(Graphics2D g, int planet, Orb o) {
        final int body = 0x383d6a, ringTone = 0x40467a, rim = 0x7078b4;
        final double tilt = -14, flat = 0.30;
        final AffineTransform rot = AffineTransform.getRotateInstance(Math.toRadians(tilt), o.cx, o.cy);
        if (planet == 2) fill(g, ringBand(o, 1.18, SATURN_RING_REACH, flat, rot), ringTone, 0.95);
        fill(g, o.disc, body, 1.0);
        if (planet == 2) {                                   // 고리의 앞쪽 반이 몸통을 가로지르는 띠
            Area lower = new Area(rot.createTransformedShape(new Rectangle2D.Double(o.cx - 5 * o.r, o.cy, 10 * o.r, 5 * o.r)));
            Area front = ringBand(o, 1.18, SATURN_RING_REACH, flat, rot);
            front.intersect(lower);
            front.intersect(o.disc);
            fill(g, front, ringTone, 0.9);
        }
        outline(g, o, rim, 0.60);
        rimLight(g, o, 0xa7aee0, 0.20);
        g.setFont(new java.awt.Font("Malgun Gothic", java.awt.Font.BOLD, (int) Math.round(o.r * 0.70)));
        final java.awt.FontMetrics metrics = g.getFontMetrics();
        final double tx = o.cx - metrics.stringWidth("?") / 2.0, ty = o.cy + o.r * 0.68;
        g.setColor(rgb(0x1f2347, 0.55));
        g.drawString("?", (float) tx + 3, (float) ty + 4);
        g.setColor(rgb(0x9aa2d8, 0.70));
        g.drawString("?", (float) tx, (float) ty);
    }

    /** 게임 화면 배경: 해당 챕터 행성 하나가 우상단에 크게 걸려 있다. */
    static BufferedImage renderChapter(int chapter, int width, int height, double scale) {
        final int idx = clampChapter(chapter) - 1;
        final Scene s = new Scene(width, height, scale);
        BufferedImage image = new BufferedImage(s.pw, s.ph, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = open(image, s);
        double[] c = CHAPTER[idx];
        Orb o = new Orb(c[0] * s.w, c[1] * s.h, c[2] * Math.min(s.w, s.h));
        paintCosmos(g, s, List.of(new Zone(o.cx, o.cy, 3.8 * o.r, ZONE_HEX[idx], ZONE_ALPHA[idx])), idx + 1);
        paintAura(g, idx, o, false);
        paintBody(g, idx, o);
        g.dispose();
        return image;
    }

    /** 낙하 게임판 배경: 행성 없이 우주 바탕만 깔고 카드가 잘 보이도록 한 겹 어둡게 눌러 준다. 맨 아래에 바닥 띠. */
    static BufferedImage renderArena(int chapter, int width, int height, double scale) {
        final int idx = clampChapter(chapter) - 1;
        final Scene s = new Scene(width, height, scale);
        BufferedImage image = new BufferedImage(s.pw, s.ph, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = open(image, s);
        paintCosmos(g, s, List.of(new Zone(0.5 * s.w, 0.15 * s.h, 0.9 * s.w, ZONE_HEX[idx], ZONE_ALPHA[idx])), 8 + idx);
        fill(g, new Rectangle2D.Double(0, 0, s.w, s.h), 0x080c1c, 0.34);
        final double top = s.h - ARENA_GROUND;
        fill(g, new Rectangle2D.Double(0, top, s.w, ARENA_GROUND), GROUND_HEX[idx], 1.0);
        fill(g, new Rectangle2D.Double(0, top, s.w, 3), GROUND_LIGHT_HEX[idx], 0.60);
        g.dispose();
        return image;
    }

    /**
     * 행성 번호(0~3)별 광채·후광·고리.
     * compact가 true(월드맵)이면 행성들이 서로 가까워 후광이 겹쳐 어수선해지므로 얇은 고리선은 흐리게, 태양의 곡선 줄무늬는 빼고 그린다.
     */
    private static void paintAura(Graphics2D g, int planet, Orb o, boolean compact) {
        switch (planet) {
            case 0 -> paintEarthAura(g, o, compact);
            case 1 -> paintMoonAura(g, o, compact);
            case 2 -> paintSaturnAura(g, o);
            default -> paintSunAura(g, o, compact);
        }
    }

    /** 행성 번호(0~3)별 몸통 */
    private static void paintBody(Graphics2D g, int planet, Orb o) {
        switch (planet) {
            case 0 -> paintEarth(g, o);
            case 1 -> paintMoon(g, o);
            case 2 -> paintSaturn(g, o);
            default -> paintSun(g, o);
        }
    }

    private static Graphics2D open(BufferedImage image, Scene s) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(s.sx, s.sy);                       // 이후에는 논리 좌표로 그린다.
        return g;
    }

    /** 논리 좌표(화면 크기)와 실제 픽셀 좌표 사이의 변환 정보 */
    private static final class Scene {
        final int w, h, pw, ph;
        final double sx, sy, u;

        Scene(int width, int height, double scale) {
            this.w = Math.max(64, width);
            this.h = Math.max(64, height);
            final double sc = Math.max(0.5, scale);
            this.pw = (int) Math.ceil(w * sc);
            this.ph = (int) Math.ceil(h * sc);
            this.sx = pw / (double) w;
            this.sy = ph / (double) h;
            this.u = Math.min(w / WORLD_ASPECT, h);
        }
    }

    // ================================================================
    //  캐시: 같은 크기는 한 번만 그리고, 크기가 바뀌면 낡은 그림을 늘려 쓰면서 백그라운드에서 다시 그린다.
    // ================================================================
    private interface Maker {
        BufferedImage make(int w, int h, double scale);
    }

    private record Request(Component target, String family, String key, int w, int h, double scale, Maker maker) {
    }

    private static final Map<String, BufferedImage> CACHE = new LinkedHashMap<>(8, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
            return size() > 6;
        }
    };
    /** 가족(world, chapter1 ...)별로 가장 최근에 그린 그림. 크기가 안 맞을 때 임시로 늘려 쓴다. */
    private static final Map<String, BufferedImage> LATEST = new HashMap<>();
    /** 가족별로 아직 처리하지 않은 가장 최근 요청 하나만 남긴다(창을 끄는 동안 쌓인 요청은 버린다). */
    private static final Map<String, Request> PENDING = new HashMap<>();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "cosmos-art");
        thread.setDaemon(true);
        return thread;
    });

    private static void drawCached(Graphics2D g, Component target, String family, int w, int h, Maker maker) {
        if (w < 2 || h < 2) return;
        // 고해상도(배율 150% 등) 화면에서는 실제 픽셀 크기로 그려야 선명하다.
        final double sc = Math.round(Math.max(1.0, Math.abs(g.getTransform().getScaleX())) * 100) / 100.0;
        final String key = family + ":" + w + "x" + h + "@" + sc;
        BufferedImage image;
        BufferedImage stale = null;
        synchronized (CosmosArt.class) {
            image = CACHE.get(key);
            if (image == null) stale = LATEST.get(family);
        }
        if (image == null) {
            if (stale == null) {
                image = maker.make(w, h, sc);                          // 처음 한 장은 바로 그린다.
                store(family, key, image);
            } else {
                request(new Request(target, family, key, w, h, sc, maker));
                image = stale;                                         // 새 그림이 올 때까지 낡은 그림을 늘려 쓴다.
            }
        }
        // 그림 크기가 화면 픽셀과 정확히 같으면 보간 없이 그대로 찍는다(매 프레임 보간하면 낙하 게임처럼 자주 그릴 때 매우 느리다).
        boolean exact = image.getWidth() == (int) Math.round(w * sc) && image.getHeight() == (int) Math.round(h * sc);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, exact
                ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, w, h, null);
    }

    private static void store(String family, String key, BufferedImage image) {
        synchronized (CosmosArt.class) {
            CACHE.put(key, image);
            LATEST.put(family, image);
        }
    }

    private static void request(Request request) {
        synchronized (CosmosArt.class) {
            PENDING.put(request.family(), request);
        }
        WORKER.execute(() -> {
            Request next;
            synchronized (CosmosArt.class) {
                next = PENDING.remove(request.family());
            }
            if (next == null) return;                                  // 더 최근 요청이 이미 처리했다.
            final BufferedImage made;
            try {
                made = next.maker().make(next.w(), next.h(), next.scale());
            } catch (RuntimeException failure) {
                return;
            }
            SwingUtilities.invokeLater(() -> {
                store(next.family(), next.key(), made);
                if (next.target() != null) next.target().repaint();
            });
        });
    }

    // ================================================================
    //  도우미
    // ================================================================
    private static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private static double smoothstep(double e0, double e1, double x) {
        double t = clamp01((x - e0) / (e1 - e0));
        return t * t * (3 - 2 * t);
    }

    /** 0xRRGGBB 색과 0~1 투명도로 Color를 만든다. */
    private static Color rgb(int hex, double alpha) {
        return new Color((hex >> 16) & 255, (hex >> 8) & 255, hex & 255, (int) Math.round(clamp01(alpha) * 255));
    }

    private static void fill(Graphics2D g, Shape shape, int hex, double alpha) {
        g.setColor(rgb(hex, alpha));
        g.fill(shape);
    }

    /** 단위 좌표의 타원 (중심, 가로·세로 반지름, 기울기 도) */
    private static Shape ellipse(double cx, double cy, double rx, double ry, double deg) {
        Shape e = new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2);
        return deg == 0 ? e : AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy).createTransformedShape(e);
    }

    /** 단위 좌표의 알약(양 끝이 완전히 둥근 RoundRectangle2D) (중심, 길이, 두께, 기울기 도) */
    private static Shape pill(double cx, double cy, double length, double thick, double deg) {
        Shape p = new RoundRectangle2D.Double(cx - length / 2, cy - thick / 2, length, thick, thick, thick);
        return deg == 0 ? p : AffineTransform.getRotateInstance(Math.toRadians(deg), cx, cy).createTransformedShape(p);
    }

    /** 원점을 중심으로 deg도 돌린다. (토성의 줄무늬를 고리 기울기에 맞출 때) */
    private static Shape rotated(Shape s, double deg) {
        return AffineTransform.getRotateInstance(Math.toRadians(deg)).createTransformedShape(s);
    }

    /** 도형 중심을 기준으로 k배 줄이고 (dx, dy)만큼 옮긴 복사본. (대륙 안쪽의 밝은 면 등) */
    private static Shape scaledAbout(Shape s, double k, double dx, double dy) {
        Rectangle2D b = s.getBounds2D();
        double bx = b.getCenterX(), by = b.getCenterY();
        AffineTransform t = new AffineTransform();
        t.translate(bx + dx, by + dy);
        t.scale(k, k);
        t.translate(-bx, -by);
        return t.createTransformedShape(s);
    }

    /** 점들을 부드럽게 지나는 닫힌 곡선(Catmull-Rom을 3차 베지에 Path2D로 바꾼 것). 점은 x, y, x, y ... 순서 */
    private static Path2D.Double blob(double... xy) {
        int n = xy.length / 2;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(xy[0], xy[1]);
        for (int i = 0; i < n; i++) {
            int i0 = (i + n - 1) % n, i1 = i, i2 = (i + 1) % n, i3 = (i + 2) % n;
            double x0 = xy[2 * i0], y0 = xy[2 * i0 + 1], x1 = xy[2 * i1], y1 = xy[2 * i1 + 1];
            double x2 = xy[2 * i2], y2 = xy[2 * i2 + 1], x3 = xy[2 * i3], y3 = xy[2 * i3 + 1];
            path.curveTo(x1 + (x2 - x0) / 6, y1 + (y2 - y0) / 6, x2 - (x3 - x1) / 6, y2 - (y3 - y1) / 6, x2, y2);
        }
        path.closePath();
        return path;
    }

    // ================================================================
    //  행성 도형: 원 하나와 그 위에 올라가는 도형들을 Area로 다룬다.
    // ================================================================
    static final class Orb {
        final double cx, cy, r;
        final Area disc;
        private final AffineTransform toScreen;

        Orb(double cx, double cy, double r) {
            this.cx = cx;
            this.cy = cy;
            this.r = r;
            this.disc = new Area(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            this.toScreen = new AffineTransform(r, 0, 0, r, cx, cy);        // 단위 좌표 → 화면 좌표
        }

        /** 단위 좌표(반지름 1, 중심 0,0)의 도형을 화면 좌표로 옮긴다. */
        Shape place(Shape unit) {
            return toScreen.createTransformedShape(unit);
        }

        /** 화면 좌표의 도형을 행성 원 안으로만 잘라낸다(Area.intersect). */
        Area clip(Shape screen) {
            Area a = new Area(screen);
            a.intersect(disc);
            return a;
        }

        Area clipUnit(Shape unit) {
            return clip(place(unit));
        }

        /** 행성 원을 (dx, dy)만큼 옮긴 복사본 */
        Area shifted(double dx, double dy) {
            Area a = new Area(disc);
            a.transform(AffineTransform.getTranslateInstance(dx, dy));
            return a;
        }

        /** 그림자 초승달: 원에서 '빛 쪽으로 shift*r 옮긴 원'을 뺀 모양이라 빛의 반대쪽(오른쪽 아래)에 생긴다. */
        Area shadowCrescent(double shift) {
            Area a = new Area(disc);
            a.subtract(shifted(LX * shift * r, LY * shift * r));
            return a;
        }

        /** 빛 받는 가장자리 초승달(왼쪽 위) */
        Area rimCrescent(double shift) {
            Area a = new Area(disc);
            a.subtract(shifted(-LX * shift * r, -LY * shift * r));
            return a;
        }

        /** 도형의 가장자리 중 빛의 반대쪽(오른쪽 아래)에 생기는 초승달: 크레이터의 빛 받는 안쪽 벽, 대륙의 그늘진 가장자리 등 */
        Area edgeCrescent(Shape unitShape, double shift) {
            Area a = new Area(place(unitShape));
            Area moved = new Area(a);
            moved.transform(AffineTransform.getTranslateInstance(LX * shift * r, LY * shift * r));
            a.subtract(moved);
            a.intersect(disc);
            return a;
        }
    }

    /** 행성 뒤의 부드러운 광채 한 겹과 평면 후광(반투명 원 2겹). 네 행성이 같은 비중을 갖도록 세기를 같게 둔다. */
    private static void aura(Graphics2D g, Orb o, int glowHex, int haloHex) {
        glow(g, o.cx, o.cy, o.r * 2.0, o.r * 2.0, 0, glowHex, 0.22, 1.5);
        flatDisc(g, o, 1.13, haloHex, 0.16);
        flatDisc(g, o, 1.27, haloHex, 0.09);
    }

    private static void flatDisc(Graphics2D g, Orb o, double k, int hex, double alpha) {
        fill(g, new Ellipse2D.Double(o.cx - o.r * k, o.cy - o.r * k, o.r * k * 2, o.r * k * 2), hex, alpha);
    }

    /** 초승달 그림자 3단(큰 것부터 겹쳐 가장자리로 갈수록 한 톤씩 진해진다) */
    private static void shade(Graphics2D g, Orb o, int hex, double a1, double a2, double a3) {
        shade(g, o, hex, a1, a2, a3, 1.0);
    }

    /** @param reach 그림자가 퍼지는 범위 배수(1이 기본, 작을수록 그림자가 얇다) */
    private static void shade(Graphics2D g, Orb o, int hex, double a1, double a2, double a3, double reach) {
        fill(g, o.shadowCrescent(0.84 * reach), hex, a1);
        fill(g, o.shadowCrescent(0.58 * reach), hex, a2);
        fill(g, o.shadowCrescent(0.32 * reach), hex, a3);
    }

    /**
     * 수식(사인 곡선 겹치기)으로 만든 부드러운 덩어리 모양. 대륙처럼 굴곡 있는 윤곽이 나오며 난수 없이 늘 같은 모양이다.
     *
     * @param p1 위상 3개(윤곽의 굴곡이 달라진다)
     */
    private static Path2D.Double landmass(double cx, double cy, double rx, double ry, double deg,
                                          double p1, double p2, double p3) {
        final int n = 30;
        double[] pts = new double[n * 2];
        double rot = Math.toRadians(deg), cr = Math.cos(rot), sr = Math.sin(rot);
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n;
            double k = 1 + 0.24 * Math.sin(2 * a + p1) + 0.16 * Math.sin(3 * a + p2) + 0.10 * Math.sin(5 * a + p3);
            double x = Math.cos(a) * rx * k, y = Math.sin(a) * ry * k;
            pts[2 * i] = cx + x * cr - y * sr;
            pts[2 * i + 1] = cy + x * sr + y * cr;
        }
        return blob(pts);
    }

    /** 빛 받는 쪽 가장자리의 밝은 초승달과 안쪽의 얇은 하이라이트 호(애니메이션 풍 반짝임) */
    private static void rimLight(Graphics2D g, Orb o, int hex, double alpha) {
        fill(g, o.rimCrescent(0.075), hex, alpha);
        g.setColor(rgb(0xffffff, 0.55));
        g.setStroke(new BasicStroke((float) (o.r * 0.05), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(o.cx - o.r * 0.85, o.cy - o.r * 0.85, o.r * 1.7, o.r * 1.7, 116, 38, Arc2D.OPEN));
    }

    /** 기룡이 일러스트의 진한 외곽선처럼 행성 가장자리를 또렷하게 잡아 주는 얇은 선 */
    private static void outline(Graphics2D g, Orb o, int hex, double alpha) {
        g.setColor(rgb(hex, alpha));
        g.setStroke(new BasicStroke((float) (o.r * 0.028)));
        g.draw(new Ellipse2D.Double(o.cx - o.r, o.cy - o.r, o.r * 2, o.r * 2));
    }

    /**
     * 타원형 RadialGradientPaint 광채. 중심에서 알파가 부드럽게 줄어 0이 된다(경계가 보이지 않는다).
     *
     * @param rx  가로 반지름, ry 세로 반지름, rot 기울기(라디안)
     */
    private static void glow(Graphics2D g, double cx, double cy, double rx, double ry, double rot,
                             int hex, double alpha, double power) {
        glow(g, cx, cy, rx, ry, rot, hex, alpha, 0, power);
    }

    /** @param plateau 중심에서 이 비율(0~1)까지는 같은 투명도를 유지한 뒤 가장자리로 사라진다(구름 덩어리 모양용). */
    private static void glow(Graphics2D g, double cx, double cy, double rx, double ry, double rot,
                             int hex, double alpha, double plateau, double power) {
        final int n = 14;
        float[] fractions = new float[n];
        Color[] colors = new Color[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            fractions[i] = (float) t;
            colors[i] = rgb(hex, i == n - 1 ? 0 : alpha * Math.pow(1 - smoothstep(plateau, 1, t), power));
        }
        AffineTransform ellipse = new AffineTransform();
        ellipse.translate(cx, cy);
        ellipse.rotate(rot);
        ellipse.scale(rx / ry, 1);
        ellipse.translate(-cx, -cy);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) ry, new Point2D.Double(cx, cy),
                fractions, colors, MultipleGradientPaint.CycleMethod.NO_CYCLE,
                MultipleGradientPaint.ColorSpaceType.SRGB, ellipse));
        double big = Math.max(rx, ry);
        g.fill(new Rectangle2D.Double(cx - big, cy - big, big * 2, big * 2));
    }

    // ================================================================
    //  우주 바탕: 딥 네이비·다크 퍼플·미드나잇 블루 위에 낮은 투명도의 성운과 둥근 별빛
    // ================================================================
    /** 성운 덩어리 하나를 이루는 부드러운 타원 5개 {가로 위치, 세로 위치, 크기} (덩어리 크기에 대한 비율) */
    private static final double[][] PUFFS = {
        {-0.62, 0.08, 0.62}, {-0.20, -0.16, 0.86}, {0.30, 0.02, 0.74}, {0.00, 0.26, 0.70}, {0.72, -0.10, 0.50}};

    /** 성운 덩어리 {x, y, 크기(U), 기울기 도, 투명도}. 구역 사이(스케치의 경계 부근)에 놓아 구역을 잇는다. 투명도는 0.12~0.20 */
    private static final double[][] NEBULAE = {
        {0.290, 0.340, 0.78, -20, 0.17}, {0.470, 0.100, 0.70, 12, 0.15}, {0.640, 0.440, 0.80, -35, 0.18},
        {0.910, 0.460, 0.66, 25, 0.16}, {0.600, 0.820, 0.74, 8, 0.17}, {0.120, 0.650, 0.66, 30, 0.16},
        {0.500, 0.960, 0.70, -10, 0.14}, {0.970, 0.070, 0.58, 15, 0.14}, {0.190, 0.950, 0.64, -25, 0.14},
        {0.690, 0.180, 0.64, 20, 0.14}, {0.420, 0.570, 0.62, 40, 0.14}};
    private static final int[] NEBULA_COLOR = {
        0x3c4cb0, 0x4a52b8, 0x6a4ab0, 0x7a3a98, 0x8a3a80, 0x3a62b0,
        0x5a449a, 0x3a4aa0, 0x3a40a0, 0x3a58b0, 0x5a46a8};

    /**
     * 우주 바탕을 그린다.
     *
     * @param zones   구역별 바탕 광채(월드맵은 행성마다 하나, 게임 화면은 챕터 행성 하나)
     * @param variant 화면마다 별·성운 배치를 조금씩 달리하는 번호(같은 번호면 늘 같은 그림)
     */
    private static void paintCosmos(Graphics2D g, Scene s, List<Zone> zones, int variant) {
        final double w = s.w, h = s.h, u = s.u;
        g.setPaint(new GradientPaint(0, 0, new Color(BG_TOP), (float) w, (float) h, new Color(BG_BOTTOM)));
        g.fill(new Rectangle2D.Double(0, 0, w, h));
        // 구역마다 고유 배경색을 알파 0으로 서서히 빠지게 겹쳐 경계선 없이 섞는다.
        for (Zone z : zones) {
            glow(g, z.cx(), z.cy(), z.radius(), z.radius(), 0, z.hex(), z.alpha(), 1.2);
        }
        for (int i = 0; i < NEBULAE.length; i++) {
            double[] n = NEBULAE[i];
            nebula(g, frac(n[0] + variant * 0.137) * w, n[1] * h, n[2] * u, n[3], NEBULA_COLOR[i], n[4]);
        }
        paintStars(g, s, variant);
    }

    private static void nebula(Graphics2D g, double cx, double cy, double size, double rotDeg, int hex, double alpha) {
        double rot = Math.toRadians(rotDeg), cr = Math.cos(rot), sr = Math.sin(rot);
        for (double[] p : PUFFS) {
            double px = cx + (p[0] * cr - p[1] * sr) * size, py = cy + (p[0] * sr + p[1] * cr) * size;
            // 조각 하나는 아주 옅게(alpha의 약 30%) 두어, 조각이 겹친 덩어리 안쪽이 0.12~0.20 투명도를 넘지 않게 한다.
            glow(g, px, py, p[2] * size * 1.25, p[2] * size * 0.78, rot, hex, alpha * 0.30, 0.40, 1.2);
        }
    }

    /**
     * 둥근 별빛. 위치는 난수가 아니라 R2 수열(규칙적으로 고르게 퍼지는 수열)로 정해서
     * 같은 크기에서는 늘 같은 별자리가 나온다.
     */
    private static void paintStars(Graphics2D g, Scene s, int variant) {
        final double a1 = 0.7548776662466927, a2 = 0.5698402909980532;
        final int count = (int) clamp(s.w * s.h / 5200.0, 110, 420);
        final int[] tints = {0xffffff, 0xffffff, 0xd6e4ff, 0xfff0c8, 0xffffff, 0xe2d8ff};
        for (int i = 1; i <= count; i++) {
            double x = frac(0.5 + (i + variant * 37) * a1) * s.w, y = frac(0.5 + (i + variant * 37) * a2) * s.h;
            double t = frac(i * 0.6180339887);
            int tint = tints[i % tints.length];
            double radius, alpha;
            if (i % 23 == 0) {                                   // 큰 별: 둥근 후광을 두른다.
                radius = 2.4;
                alpha = 0.95;
                fill(g, new Ellipse2D.Double(x - radius * 2.6, y - radius * 2.6, radius * 5.2, radius * 5.2), tint, 0.10);
            } else if (i % 7 == 0) {
                radius = 1.6;
                alpha = 0.55 + 0.35 * t;
            } else {
                radius = 0.75 + 0.5 * t;
                alpha = 0.35 + 0.5 * frac(i * 0.381966);
            }
            fill(g, new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2), tint, alpha);
        }
    }

    // ================================================================
    //  지구 (좌상단): 바다, 대륙, 구름 알약, 북극
    // ================================================================
    private static void paintEarthAura(Graphics2D g, Orb o, boolean compact) {
        aura(g, o, 0x6aa5ff, 0x8bbcff);
        g.setColor(rgb(0x8bbcff, compact ? 0.07 : 0.16));                                  // 대기권 고리(달무리와 같은 역할)
        g.setStroke(new BasicStroke((float) (o.r * 0.045)));
        g.draw(new Ellipse2D.Double(o.cx - o.r * 1.5, o.cy - o.r * 1.5, o.r * 3.0, o.r * 3.0));
    }

    private static void paintEarth(Graphics2D g, Orb o) {
        fill(g, o.disc, 0x4a86cc, 1.0);
        fill(g, o.clipUnit(ellipse(-0.40, -0.46, 0.80, 0.66, -20)), 0x68a0de, 0.55);       // 빛 받는 쪽 바다
        fill(g, o.clipUnit(ellipse(0.0, -1.04, 0.64, 0.26, 0)), 0xeaf3ff, 0.95);           // 북극
        Shape[] lands = {
            landmass(-0.42, -0.30, 0.40, 0.27, -18, 0.6, 1.9, 4.1),
            landmass(0.52, -0.10, 0.28, 0.36, 12, 2.4, 0.5, 1.2),
            landmass(-0.30, 0.56, 0.32, 0.20, -8, 4.0, 3.1, 0.3),
            landmass(0.24, 0.58, 0.16, 0.10, 20, 1.0, 2.0, 3.0)};
        for (Shape land : lands) {
            fill(g, o.clipUnit(land), 0x72c78a, 1.0);                                       // 인게임 언덕(#88d08f)과 같은 파스텔 초록
            fill(g, o.clipUnit(scaledAbout(land, 0.58, -0.05, -0.06)), 0x9ee0ae, 0.60);   // 안쪽의 밝은 면
            fill(g, o.edgeCrescent(land, 0.07), 0x469e68, 0.75);                            // 빛 반대쪽 가장자리의 짙은 초록
        }
        fill(g, o.clipUnit(ellipse(-0.88, 0.26, 0.06, 0.09, 10)), 0x72c78a, 1.0);
        // 구름 알약 {중심 x, y, 길이, 두께, 기울기}: 알약 두 개를 포개 한 덩어리로 만든다.
        // 표면에 드리운 그림자를 먼저, 구름 본체를 나중에 그린다.
        double[][] clouds = {
            {-0.20, -0.22, 0.76, 0.18, -14}, {0.06, -0.35, 0.42, 0.13, -14},
            {0.34, 0.14, 0.68, 0.17, -12}, {0.58, 0.03, 0.34, 0.12, -12},
            {-0.34, 0.54, 0.64, 0.16, -10}, {-0.08, 0.67, 0.36, 0.12, -10},
            {0.52, -0.62, 0.42, 0.12, -18}, {-0.66, -0.58, 0.30, 0.10, -20}};
        for (double[] c : clouds) fill(g, o.clipUnit(pill(c[0] + 0.035, c[1] + 0.06, c[2], c[3], c[4])), 0x1a3a86, 0.20);
        for (double[] c : clouds) fill(g, o.clipUnit(pill(c[0], c[1], c[2], c[3], c[4])), 0xf4f8ff, 0.95);
        shade(g, o, 0x141f66, 0.20, 0.22, 0.24);
        rimLight(g, o, 0xcfe4ff, 0.30);
        outline(g, o, 0x16256e, 0.55);
    }

    // ================================================================
    //  달: 라벤더빛 은회색 본체, 어두운 바다, 크레이터(어두운 바닥 + 빛 받는 벽), 달무리
    // ================================================================
    private static void paintMoonAura(Graphics2D g, Orb o, boolean compact) {
        aura(g, o, 0xcdd5ff, 0xdfe5ff);
        g.setColor(rgb(0xdfe5ff, compact ? 0.07 : 0.18));                                  // 달무리 고리
        g.setStroke(new BasicStroke((float) (o.r * 0.05)));
        g.draw(new Ellipse2D.Double(o.cx - o.r * 1.6, o.cy - o.r * 1.6, o.r * 3.2, o.r * 3.2));
    }

    private static void paintMoon(Graphics2D g, Orb o) {
        fill(g, o.disc, 0xcdd1e8, 1.0);
        fill(g, o.clipUnit(blob(-0.62, -0.30, -0.40, -0.52, -0.08, -0.46, 0.02, -0.22, -0.14, 0.00,
                -0.42, 0.06, -0.60, -0.06)), 0xb3b9d8, 1.0);
        fill(g, o.clipUnit(blob(0.30, 0.12, 0.52, 0.04, 0.70, 0.18, 0.62, 0.38, 0.40, 0.42, 0.26, 0.30)), 0xb3b9d8, 1.0);
        // 크레이터 {중심 x, y, 반지름}
        double[][] craters = {
            {0.38, -0.38, 0.20}, {-0.10, 0.40, 0.16}, {0.55, 0.28, 0.12}, {-0.58, 0.30, 0.10},
            {0.12, -0.02, 0.08}, {-0.30, -0.62, 0.07}, {0.70, -0.05, 0.07}, {0.05, 0.72, 0.07}};
        for (double[] c : craters) {
            Shape crater = ellipse(c[0], c[1], c[2], c[2], 0);
            fill(g, o.clipUnit(crater), 0x979ec8, 1.0);                                    // 그림자진 바닥
            fill(g, o.edgeCrescent(crater, 0.50 * c[2]), 0xe6e9f6, 0.92);                  // 빛 받는 안쪽 벽
        }
        shade(g, o, 0x353b80, 0.16, 0.18, 0.20, 0.92);
        rimLight(g, o, 0xffffff, 0.34);
        outline(g, o, 0x3a4080, 0.50);
    }

    // ================================================================
    //  토성: 크림빛 줄무늬 알약, 보랏빛 극지, 앞뒤로 감기는 반투명 고리
    // ================================================================
    private static void paintSaturnAura(Graphics2D g, Orb o) {
        aura(g, o, 0xb79bf0, 0xc9b3f5);
    }

    private static void paintSaturn(Graphics2D g, Orb o) {
        final double tilt = -14, flat = 0.30;                       // 고리의 기울기(도)와 납작한 정도

        // 고리 띠 {안쪽, 바깥쪽 반지름(행성 반지름 배수)}와 색. 고리 평면의 아래쪽 반이 행성 앞을 지나간다.
        double[][] bands = {{1.18, 1.38}, {1.46, 1.64}, {1.70, SATURN_RING_REACH}};
        int[] bandColor = {0xb49be8, 0xf3d3c9, 0xa68be0};
        double[] bandAlpha = {0.92, 0.94, 0.80};
        AffineTransform rot = AffineTransform.getRotateInstance(Math.toRadians(tilt), o.cx, o.cy);
        Area lower = new Area(rot.createTransformedShape(new Rectangle2D.Double(o.cx - 5 * o.r, o.cy, 10 * o.r, 5 * o.r)));
        Area[] full = new Area[bands.length], front = new Area[bands.length];
        Area frontAll = new Area();
        for (int i = 0; i < bands.length; i++) {
            full[i] = ringBand(o, bands[i][0], bands[i][1], flat, rot);
            front[i] = new Area(full[i]);
            front[i].intersect(lower);
            frontAll.add(front[i]);
        }
        // 1) 고리 전체를 먼저 깐다. 행성에 가려지는 뒤쪽 반은 이어서 그리는 행성이 덮는다.
        //    (반쪽씩 따로 그리면 맞닿는 선이 비쳐 보이므로 한 번에 그린다)
        for (int i = 0; i < bands.length; i++) fill(g, full[i], bandColor[i], bandAlpha[i]);

        // 2) 행성 본체: 줄무늬 알약을 고리와 같은 기울기로 깔고 원으로 자른다.
        fill(g, o.disc, 0xd9b58a, 1.0);                       // 인게임 토성(#d6b088)과 같은 황토빛
        double[][] stripes = {        // {세로 위치, 두께, 색}
            {-0.88, 0.34, 0xb9a3cf}, {-0.56, 0.16, 0xe8c995}, {-0.34, 0.10, 0xc49a73}, {-0.14, 0.20, 0xeccf9f},
            {0.10, 0.12, 0xbd926d}, {0.30, 0.16, 0xe3c08f}, {0.52, 0.10, 0xb0856a}, {0.72, 0.18, 0xd9b484},
            {0.94, 0.26, 0xbf9a84}};
        for (double[] st : stripes) {
            fill(g, o.clipUnit(rotated(pill(0, st[0], 3.2, st[1], 0), tilt)), (int) st[2], 1.0);
        }
        // 고리가 행성에 드리운 그림자(고리 바로 아래쪽의 어두운 띠)
        Area ringShadow = new Area(frontAll);
        ringShadow.transform(AffineTransform.getTranslateInstance(-LX * 0.22 * o.r, -LY * 0.22 * o.r));
        ringShadow.intersect(o.disc);
        fill(g, ringShadow, 0x4a2c4c, 0.28);
        shade(g, o, 0x5a3848, 0.26, 0.28, 0.30, 0.90);         // 인게임 토성의 그늘(#85645a)처럼 따뜻한 갈색 그림자
        rimLight(g, o, 0xfff0d8, 0.32);
        outline(g, o, 0x3a2a63, 0.50);

        // 3) 행성 앞을 지나가는 고리: 행성과 겹치는 부분만 다시 그린다(외곽선까지 덮도록 아주 살짝 크게 잘라서).
        Area cover = new Area(new Ellipse2D.Double(o.cx - o.r * 1.015, o.cy - o.r * 1.015, o.r * 2.03, o.r * 2.03));
        for (int i = 0; i < bands.length; i++) {
            Area piece = new Area(front[i]);
            piece.intersect(cover);
            fill(g, piece, bandColor[i], bandAlpha[i]);
        }
        // 행성이 고리에 드리운 그림자(2단)
        Area onRing = new Area(frontAll);
        onRing.intersect(o.shifted(-LX * 1.05 * o.r, -LY * 1.05 * o.r));
        fill(g, onRing, 0x2a1c55, 0.24);
        Area onRingCore = new Area(frontAll);
        onRingCore.intersect(o.shifted(-LX * 0.80 * o.r, -LY * 0.80 * o.r));
        fill(g, onRingCore, 0x2a1c55, 0.14);
    }

    /** 고리 한 띠: 바깥 타원에서 안쪽 타원을 뺀 모양을 고리 기울기만큼 돌린다. */
    private static Area ringBand(Orb o, double inner, double outer, double flat, AffineTransform rot) {
        Area band = new Area(new Ellipse2D.Double(o.cx - outer * o.r, o.cy - outer * o.r * flat,
                outer * o.r * 2, outer * o.r * flat * 2));
        band.subtract(new Area(new Ellipse2D.Double(o.cx - inner * o.r, o.cy - inner * o.r * flat,
                inner * o.r * 2, inner * o.r * flat * 2)));
        band.transform(rot);
        return band;
    }

    // ================================================================
    //  태양 (우하단, 최종 보스 챕터)
    //  코랄·테라코타·앰버·딥 버건디의 차분한 팔레트, 반투명 동심원 코로나 링과 부드러운 광채 3겹
    // ================================================================
    private static void paintSunAura(Graphics2D g, Orb o, boolean compact) {
        // 부드러운 광채 3겹(바깥쪽일수록 깊은 버건디)
        glow(g, o.cx, o.cy, o.r * 3.0, o.r * 3.0, 0, 0x8e2c58, 0.16, 1.5);
        glow(g, o.cx, o.cy, o.r * 2.3, o.r * 2.3, 0, 0xd9606a, 0.17, 1.4);
        glow(g, o.cx, o.cy, o.r * 1.75, o.r * 1.75, 0, 0xf79a7e, 0.26, 1.5);
        flatDisc(g, o, 1.13, 0xffbf94, 0.22);
        flatDisc(g, o, 1.27, 0xffbf94, 0.12);
        // 깔끔한 반투명 동심원 코로나 링(띠) {안쪽, 바깥쪽 반지름 배수, 색, 투명도}: 이웃 행성을 덮지 않게 1.9배 안쪽에 모았다.
        // 보랏빛 우주 위에서 탁해 보이지 않도록 호박색 대신 피치~로즈 코랄 계열을 쓴다.
        double[][] rings = {{1.30, 1.39, 0xffcfa4, 0.42}, {1.52, 1.59, 0xffae92, 0.34},
            {1.72, 1.78, 0xf48a88, 0.26}, {1.88, 1.93, 0xd96f86, 0.19}};
        final int ringCount = compact ? 3 : rings.length;                                  // 월드맵: 가장 바깥 띠는 빼고 나머지는 흐리게
        for (int i = 0; i < ringCount; i++) {
            fill(g, annulus(o, rings[i][0], rings[i][1]), (int) rings[i][2], rings[i][3] * (compact ? 0.6 : 1.0));
        }
        if (compact) return;                                                               // 곡선 줄무늬도 월드맵에서는 뺀다.
        // 곡선 광채 {반지름 배수, 시작 각도, 펼친 각도, 두께, 색, 투명도}: 반투명한 번짐 위에 선명한 호를 얹는다.
        double[][] waves = {{1.45, 98, 84, 0.055, 0xffdcc0, 0.42}, {1.66, 122, 58, 0.046, 0xffc2a0, 0.34},
            {1.83, 148, 38, 0.040, 0xf79f92, 0.28}};
        for (double[] wave : waves) {
            double rr = o.r * wave[0];
            Arc2D.Double arc = new Arc2D.Double(o.cx - rr, o.cy - rr, rr * 2, rr * 2, wave[1], wave[2], Arc2D.OPEN);
            g.setStroke(new BasicStroke((float) (o.r * wave[3] * 2.4), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(rgb((int) wave[4], wave[5] * 0.35));
            g.draw(arc);
            g.setStroke(new BasicStroke((float) (o.r * wave[3]), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(rgb((int) wave[4], wave[5]));
            g.draw(arc);
        }
    }

    private static void paintSun(Graphics2D g, Orb o) {
        fill(g, o.disc, 0xf39a68, 1.0);
        fill(g, o.clipUnit(ellipse(-0.35, -0.40, 0.78, 0.66, -25)), 0xf9b27c, 0.55);      // 빛 받는 쪽
        Shape[] spots = {                                                                   // 테라코타 반점
            blob(-0.46, 0.02, -0.30, -0.16, -0.08, -0.12, 0.04, 0.08, -0.10, 0.28, -0.34, 0.30),
            blob(0.28, -0.50, 0.50, -0.56, 0.62, -0.38, 0.46, -0.26, 0.30, -0.32),
            blob(0.18, 0.40, 0.44, 0.32, 0.62, 0.46, 0.48, 0.66, 0.24, 0.62)};
        for (Shape spot : spots) fill(g, o.clipUnit(spot), 0xe07a54, 0.80);
        Shape[] lights = {ellipse(-0.42, -0.46, 0.20, 0.12, -30), ellipse(-0.12, -0.64, 0.10, 0.06, -10),
            ellipse(0.62, 0.08, 0.12, 0.07, 20), ellipse(-0.68, -0.14, 0.05, 0.05, 0)};
        for (Shape light : lights) fill(g, o.clipUnit(light), 0xfcd29b, 0.85);             // 소프트 앰버 하이라이트
        shade(g, o, 0xb5483f, 0.30, 0.32, 0.36, 0.92);
        fill(g, o.shadowCrescent(0.30), 0x6a2040, 0.26);                                   // 가장 안쪽은 딥 버건디
        rimLight(g, o, 0xffe9c4, 0.40);
        outline(g, o, 0x8a3a45, 0.45);
    }

    /** 태양 코로나 링 한 띠: 반지름 배수 inner ~ outer 사이의 동심원 고리 */
    private static Area annulus(Orb o, double inner, double outer) {
        Area a = new Area(new Ellipse2D.Double(o.cx - o.r * outer, o.cy - o.r * outer, o.r * outer * 2, o.r * outer * 2));
        a.subtract(new Area(new Ellipse2D.Double(o.cx - o.r * inner, o.cy - o.r * inner, o.r * inner * 2, o.r * inner * 2)));
        return a;
    }
}
