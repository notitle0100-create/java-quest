package kr.ac.kyonggi.javaquest;

import java.awt.geom.FlatteningPathIterator;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/**
 * 월드맵 한 화면의 배치: 네 행성(그림은 {@link CosmosArt}), 스테이지 노드 16개, 그 사이를 잇는 하나의 길.
 *
 * <p>행성은 지구(위) → 달(아래) → 토성(위) → 태양(아래)로 엇갈려 있고, 길은 그 사이를 왼쪽에서 오른쪽으로
 * 물결(∿)처럼 지나간다. 길은 행성의 둘레만 도는 게 아니라 <b>행성 한가운데를 지난다</b>:
 * 지구는 대각선으로 살짝 휘어 가로지르고, 달은 ∪자로 중심 바닥을 지나고, 토성은 ∩자로 꼭대기가 중심을 지나고,
 * 태양은 다시 ∪자로 중심을 지난다. 노드 16개는 이 길 위에 <b>같은 간격(길이 기준)</b>으로 놓는다.
 * 길의 앞뒤에는 반 칸짜리 꼬리가 있다.
 *
 * <p>길의 꺾이는 점은 화면 좌표가 아니라 <b>행성 중심에서 반지름 단위로 잰 위치</b>로 정한다.
 * 그래서 창 크기나 가로세로비가 바뀌어 행성이 커지고 작아져도 길이 같은 모양으로 행성을 지난다.
 */
final class WorldMapLayout {
    /** 노드 번호 0~15 = 행성 {0 지구, 1 달, 2 토성, 3 태양} x 단계 {0~3}. */
    static final int NODE_COUNT = 16;

    // 길이 지나는 점 {행성 번호, 가로(행성 반지름 단위, 오른쪽이 +), 세로(아래쪽이 +)}. 중심 (0,0)에서 1이면 행성 가장자리다.
    // 맨 앞과 맨 뒤는 길의 꼬리 끝이고, 그 사이 16개는 노드가 앉을 자리(이웃과의 간격이 모두 같게 잡았다).
    // 이웃한 행성 사이의 두 노드는 각자 행성 안쪽 반지름의 0.8배쯤에 있어서 카드의 70% 넘게 행성 위에 걸친다.
    private static final double[][] WAY = {
        {0, -0.863, -0.727},                                                      // 꼬리(시작)
        // 지구: 왼쪽 위에서 들어와 오른쪽 위로 살짝 부푸는 호를 그리며 한가운데 가까이를 지나 오른쪽 아래(달 쪽)로 내려간다
        {0, -0.620, -0.580}, {0, -0.125, -0.281}, {0, 0.285, 0.099}, {0, 0.605, 0.568},
        // 달: 위쪽 왼쪽에서 들어와 ∪자로 중심 바닥을 돌아 위쪽 오른쪽(토성 쪽)으로 올라간다
        {1, -0.600, -0.563}, {1, -0.293, -0.067}, {1, 0.271, -0.067}, {1, 0.577, -0.604},
        // 토성: 아래쪽 왼쪽에서 들어와 ∩자로 꼭대기가 중심을 지나고 아래쪽 오른쪽(태양 쪽)으로 내려간다
        {2, -0.570, 0.596}, {2, -0.250, 0.031}, {2, 0.337, 0.031}, {2, 0.656, 0.543},
        // 태양: 위쪽 왼쪽에서 들어와 ∪자로 중심 바닥을 돌아 오른쪽 위에서 마무리한다
        {3, -0.662, -0.548}, {3, -0.312, -0.083}, {3, 0.250, -0.083}, {3, 0.600, -0.500},
        {3, 0.664, -0.786}};                                                      // 꼬리(끝)

    final int w, h;
    final double u;
    final CosmosArt.Orb[] orbs;
    /** 스테이지 노드 중심 16개 */
    final Point2D.Double[] nodes = new Point2D.Double[NODE_COUNT];
    /** 노드 한 변 길이(px) */
    final double nodeSize;
    /** 처음부터 끝까지 이어지는 매끄러운 길 */
    final Path2D.Double path;
    /** 길을 잘게 편 점들 {x, y, 시작부터의 누적 길이} */
    final double[][] polyline;
    /** 각 노드가 놓인 길 위의 누적 길이 (이웃 노드와 늘 같은 간격) */
    final double[] nodeAt = new double[NODE_COUNT];
    /** 이웃 노드 사이의 길이(px) */
    final double spacing;

    WorldMapLayout(int w, int h) {
        this.w = Math.max(64, w);
        this.h = Math.max(64, h);
        this.u = CosmosArt.worldUnit(this.w, this.h);
        this.orbs = CosmosArt.worldOrbs(this.w, this.h);
        this.nodeSize = Math.max(44, Math.min(66, 0.092 * u));

        // 노드(와 위아래 그림자)가 화면 밖으로 잘리지 않도록 길의 위아래 한계를 둔다. 왼쪽·오른쪽 끝은 길의 꼬리가 나가도 된다.
        final double top = nodeSize / 2 + 8, bottom = this.h - nodeSize / 2 - 14;
        List<Point2D.Double> anchors = new ArrayList<>();
        for (double[] way : WAY) {
            CosmosArt.Orb o = orbs[(int) way[0]];
            double x = o.cx + way[1] * o.r, y = o.cy + way[2] * o.r;
            anchors.add(new Point2D.Double(Math.max(-nodeSize, Math.min(this.w + nodeSize, x)),
                    Math.max(top, Math.min(bottom, y))));
        }
        this.path = smooth(anchors);
        this.polyline = flatten(path);
        final double total = polyline[polyline.length - 1][2];
        this.spacing = total / NODE_COUNT;                       // 앞뒤에 반 칸씩 꼬리를 남긴다.
        for (int i = 0; i < NODE_COUNT; i++) {
            nodeAt[i] = (i + 0.5) * spacing;
            nodes[i] = pointAt(nodeAt[i]);
        }
    }

    /** 행성 번호 → 그 행성의 노드 4개 중 stage(1~4)번째의 노드 번호 */
    static int nodeIndex(int world, int stage) {
        return (world - 1) * 4 + (stage - 1);
    }

    /** 길 위 길이 s(0~길이)의 점 */
    Point2D.Double pointAt(double s) {
        double[][] pl = polyline;
        if (s <= 0) return new Point2D.Double(pl[0][0], pl[0][1]);
        for (int i = 1; i < pl.length; i++) {
            if (pl[i][2] >= s) {
                double span = pl[i][2] - pl[i - 1][2];
                double t = span <= 0 ? 0 : (s - pl[i - 1][2]) / span;
                return new Point2D.Double(pl[i - 1][0] + (pl[i][0] - pl[i - 1][0]) * t,
                        pl[i - 1][1] + (pl[i][1] - pl[i - 1][1]) * t);
            }
        }
        double[] last = pl[pl.length - 1];
        return new Point2D.Double(last[0], last[1]);
    }

    double totalLength() {
        return polyline[polyline.length - 1][2];
    }

    /**
     * 점들을 부드럽게 지나는 열린 곡선(구심형 Catmull-Rom을 3차 베지에로 바꾼 것).
     * 점 간격이 고르지 않아도 꼬이거나 튀어나가지 않는다.
     */
    private static Path2D.Double smooth(List<Point2D.Double> pts) {
        Path2D.Double path = new Path2D.Double();
        final int n = pts.size();
        path.moveTo(pts.get(0).x, pts.get(0).y);
        for (int i = 0; i < n - 1; i++) {
            Point2D.Double p1 = pts.get(i), p2 = pts.get(i + 1);
            Point2D.Double p0 = i == 0 ? new Point2D.Double(2 * p1.x - p2.x, 2 * p1.y - p2.y) : pts.get(i - 1);
            Point2D.Double p3 = i + 2 >= n ? new Point2D.Double(2 * p2.x - p1.x, 2 * p2.y - p1.y) : pts.get(i + 2);
            double d1 = Math.sqrt(Math.max(1e-6, p1.distance(p0))), d2 = Math.sqrt(Math.max(1e-6, p2.distance(p1)));
            double d3 = Math.sqrt(Math.max(1e-6, p3.distance(p2)));
            double a1 = 3 * d1 * (d1 + d2), a2 = 3 * d3 * (d3 + d2);
            double c1x = (d1 * d1 * p2.x - d2 * d2 * p0.x + (2 * d1 * d1 + 3 * d1 * d2 + d2 * d2) * p1.x) / a1;
            double c1y = (d1 * d1 * p2.y - d2 * d2 * p0.y + (2 * d1 * d1 + 3 * d1 * d2 + d2 * d2) * p1.y) / a1;
            double c2x = (d3 * d3 * p1.x - d2 * d2 * p3.x + (2 * d3 * d3 + 3 * d3 * d2 + d2 * d2) * p2.x) / a2;
            double c2y = (d3 * d3 * p1.y - d2 * d2 * p3.y + (2 * d3 * d3 + 3 * d3 * d2 + d2 * d2) * p2.y) / a2;
            path.curveTo(c1x, c1y, c2x, c2y, p2.x, p2.y);
        }
        return path;
    }

    private static double[][] flatten(Path2D.Double path) {
        List<double[]> out = new ArrayList<>();
        double[] c = new double[6];
        double length = 0, lx = 0, ly = 0;
        for (PathIterator it = new FlatteningPathIterator(path.getPathIterator(null), 0.4, 12); !it.isDone(); it.next()) {
            int type = it.currentSegment(c);
            if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO) {
                if (!out.isEmpty()) length += Math.hypot(c[0] - lx, c[1] - ly);
                out.add(new double[]{c[0], c[1], length});
                lx = c[0];
                ly = c[1];
            }
        }
        return out.toArray(new double[0][]);
    }
}
