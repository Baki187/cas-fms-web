package com.casfms.route;

import static com.casfms.route.RouteConstants.CELL_SIZE_NM;

import com.casfms.route.LocalProjection.PlanePoint;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Tek bir bacak için ızgara üzerinde A* (REQ-ROUTE-01) ve ardından görüş hattı düzeltmesi.
 *
 * <p>Izgara, iki ucu kapsayan alanın her yönde
 * {@code 2 × (en büyük yarıçap + güvenlik payı) + 10} NM genişletilmiş hâlidir. Bu alanın
 * dışına taşan bir dolambaç aranmaz.
 */
class GridPathFinder {

    private static final double GRID_PADDING_NM = 10.0;

    /** Gerçek başlangıç/bitiş noktasının bağlanabileceği hücre komşuluğu. */
    private static final int ENDPOINT_REACH_CELLS = 2;

    private static final int[][] MOVES = {
            {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}
    };

    /** Kuyruk kaydı. Eşit maliyette küçük h, sonra küçük indeks önce gelir (deterministik). */
    private record Node(double f, double h, int index) {
    }

    private static final Comparator<Node> ORDER = Comparator
            .comparingDouble(Node::f)
            .thenComparingDouble(Node::h)
            .thenComparingInt(Node::index);

    private final PlanePoint start;
    private final PlanePoint goal;
    private final List<PlaneZone> zones;
    private final double minX;
    private final double minY;
    private final int columns;
    private final int rows;

    GridPathFinder(PlanePoint start, PlanePoint goal, List<PlaneZone> zones) {
        this.start = start;
        this.goal = goal;
        this.zones = zones;

        double maxLimit = zones.stream().mapToDouble(PlaneZone::limit).max().orElse(0);
        double padding = 2 * maxLimit + GRID_PADDING_NM;
        this.minX = Math.min(start.x(), goal.x()) - padding;
        this.minY = Math.min(start.y(), goal.y()) - padding;
        double maxX = Math.max(start.x(), goal.x()) + padding;
        double maxY = Math.max(start.y(), goal.y()) + padding;
        this.columns = (int) Math.ceil((maxX - minX) / CELL_SIZE_NM) + 1;
        this.rows = (int) Math.ceil((maxY - minY) / CELL_SIZE_NM) + 1;
    }

    /** Başlangıçtan bitişe düzeltilmiş yol; yol yoksa boş liste. */
    List<PlanePoint> findPath() {
        // Düz çizgi açıksa en kısa yol odur; ızgara aramasına gerek yoktur.
        if (isClear(start, goal)) {
            return List.of(start, goal);
        }
        List<PlanePoint> gridPath = search();
        return gridPath.isEmpty() ? gridPath : smooth(gridPath);
    }

    private List<PlanePoint> search() {
        int cellCount = columns * rows;
        int goalIndex = cellCount; // gerçek bitiş noktası için sanal düğüm
        double[] cost = new double[cellCount + 1];
        int[] parent = new int[cellCount + 1];
        boolean[] visited = new boolean[cellCount + 1];
        Arrays.fill(cost, Double.POSITIVE_INFINITY);
        Arrays.fill(parent, -1);
        boolean[] closed = closedCells();
        PriorityQueue<Node> queue = new PriorityQueue<>(ORDER);

        // Gerçek başlangıç noktasından görülebilen yakın hücreler
        for (int index = 0; index < cellCount; index++) {
            if (!closed[index] && isNear(index, start) && isClear(start, center(index))) {
                cost[index] = distance(start, center(index));
                double h = distance(center(index), goal);
                queue.add(new Node(cost[index] + h, h, index));
            }
        }

        while (!queue.isEmpty()) {
            int current = queue.poll().index();
            if (current == goalIndex) {
                return reconstruct(parent, parent[goalIndex]);
            }
            if (visited[current]) {
                continue;
            }
            visited[current] = true;
            PlanePoint from = center(current);
            int column = current % columns;
            int row = current / columns;

            if (isNear(current, goal) && isClear(from, goal)) {
                double total = cost[current] + distance(from, goal);
                if (total < cost[goalIndex]) {
                    cost[goalIndex] = total;
                    parent[goalIndex] = current;
                    queue.add(new Node(total, 0, goalIndex));
                }
            }

            for (int[] move : MOVES) {
                int nextColumn = column + move[0];
                int nextRow = row + move[1];
                if (nextColumn < 0 || nextColumn >= columns || nextRow < 0 || nextRow >= rows) {
                    continue;
                }
                int next = nextRow * columns + nextColumn;
                if (visited[next] || closed[next]) {
                    continue;
                }
                PlanePoint to = center(next);
                double total = cost[current] + distance(from, to);
                // İki ucu açık bir adım da dairenin kenarını kırpabilir; parça ayrıca denetlenir.
                if (total < cost[next] && isClear(from, to)) {
                    cost[next] = total;
                    parent[next] = current;
                    double h = distance(to, goal);
                    queue.add(new Node(total + h, h, next));
                }
            }
        }
        return List.of();
    }

    /** Merkezi herhangi bir bölgenin içinde kalan hücreler kapalıdır. */
    private boolean[] closedCells() {
        boolean[] closed = new boolean[columns * rows];
        for (int index = 0; index < closed.length; index++) {
            PlanePoint cell = center(index);
            closed[index] = zones.stream().anyMatch(zone -> zone.contains(cell));
        }
        return closed;
    }

    private List<PlanePoint> reconstruct(int[] parent, int last) {
        List<PlanePoint> path = new ArrayList<>();
        path.add(goal);
        for (int index = last; index != -1; index = parent[index]) {
            path.add(center(index));
        }
        path.add(start);
        Collections.reverse(path);
        return path;
    }

    /** Her noktadan, doğrudan görülebilen en ileri noktaya atlar. */
    private List<PlanePoint> smooth(List<PlanePoint> path) {
        List<PlanePoint> result = new ArrayList<>();
        result.add(path.get(0));
        int current = 0;
        while (current < path.size() - 1) {
            int next = path.size() - 1;
            while (next > current + 1 && !isClear(path.get(current), path.get(next))) {
                next--;
            }
            result.add(path.get(next));
            current = next;
        }
        return result;
    }

    private boolean isClear(PlanePoint a, PlanePoint b) {
        for (PlaneZone zone : zones) {
            if (zone.intersects(a, b)) {
                return false;
            }
        }
        return true;
    }

    /** Hücre, noktaya en yakın hücrenin komşuluğunda mı. */
    private boolean isNear(int index, PlanePoint point) {
        long pointColumn = Math.round((point.x() - minX) / CELL_SIZE_NM);
        long pointRow = Math.round((point.y() - minY) / CELL_SIZE_NM);
        return Math.abs(index % columns - pointColumn) <= ENDPOINT_REACH_CELLS
                && Math.abs(index / columns - pointRow) <= ENDPOINT_REACH_CELLS;
    }

    private PlanePoint center(int index) {
        return new PlanePoint(
                minX + (index % columns) * CELL_SIZE_NM,
                minY + (index / columns) * CELL_SIZE_NM);
    }

    private static double distance(PlanePoint a, PlanePoint b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }
}
