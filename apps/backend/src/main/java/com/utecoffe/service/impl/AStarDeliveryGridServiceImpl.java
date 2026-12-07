package com.utecoffe.service.impl;

import com.utecoffe.dto.response.AStarStreetRouteDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.AStarDeliveryGridService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Admissible Heuristic A* (A-Star) Grid Street Pathfinding Engine for Courier Routing.
 *
 * Plans minimum-transit urban courier paths over a weighted street grid with blocked roadworks
 * and heavy-traffic cells, minimizing f(n) = g(n) + h(n) with Manhattan admissible heuristic.
 */
@Service
public class AStarDeliveryGridServiceImpl implements AStarDeliveryGridService {

    private final StoreRepository storeRepository;

    public AStarDeliveryGridServiceImpl(StoreRepository storeRepository) {
        this.storeRepository = storeRepository;
    }

    public record AStarOutcome(double totalCost, int nodesExpanded, List<int[]> pathCoords, List<Double> cumCosts) {}

    public static AStarOutcome findOptimalGridPath(double[][] stepWeights, int startR, int startC,
                                                   int goalR, int goalC) {
        int rows = stepWeights != null ? stepWeights.length : 0;
        int cols = rows > 0 ? stepWeights[0].length : 0;
        if (rows == 0 || cols == 0) {
            return new AStarOutcome(0.0, 0, List.of(), List.of());
        }

        double minStep = 1.0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (stepWeights[r][c] > 0 && stepWeights[r][c] < Double.POSITIVE_INFINITY) {
                    minStep = Math.min(minStep, stepWeights[r][c]);
                }
            }
        }

        double[][] gScore = new double[rows][cols];
        for (double[] row : gScore) Arrays.fill(row, Double.POSITIVE_INFINITY);
        gScore[startR][startC] = 0.0;

        int[][][] parent = new int[rows][cols][2];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) parent[r][c] = new int[]{-1, -1};
        }

        final double hScale = minStep;
        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[2]));
        pq.offer(new double[]{startR, startC, manhattan(startR, startC, goalR, goalC) * hScale});

        boolean[][] closed = new boolean[rows][cols];
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        int expanded = 0;

        while (!pq.isEmpty()) {
            double[] cur = pq.poll();
            int r = (int) cur[0], c = (int) cur[1];
            if (closed[r][c]) continue;
            closed[r][c] = true;
            expanded++;

            if (r == goalR && c == goalC) {
                break;
            }

            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || closed[nr][nc]) continue;
                double w = stepWeights[nr][nc];
                if (Double.isInfinite(w) || w < 0) continue; // road closure obstacle

                double tentG = gScore[r][c] + w;
                if (tentG + 1e-9 < gScore[nr][nc]) {
                    gScore[nr][nc] = tentG;
                    parent[nr][nc] = new int[]{r, c};
                    double f = tentG + manhattan(nr, nc, goalR, goalC) * hScale;
                    pq.offer(new double[]{nr, nc, f});
                }
            }
        }

        if (Double.isInfinite(gScore[goalR][goalC])) {
            return new AStarOutcome(Double.POSITIVE_INFINITY, expanded, List.of(), List.of());
        }

        List<int[]> path = new ArrayList<>();
        List<Double> cum = new ArrayList<>();
        int cr = goalR, cc = goalC;
        while (cr != -1 && cc != -1) {
            path.add(new int[]{cr, cc});
            cum.add(Math.round(gScore[cr][cc] * 100.0) / 100.0);
            int[] p = parent[cr][cc];
            cr = p[0];
            cc = p[1];
        }
        Collections.reverse(path);
        Collections.reverse(cum);

        return new AStarOutcome(Math.round(gScore[goalR][goalC] * 100.0) / 100.0, expanded, path, cum);
    }

    private static double manhattan(int r1, int c1, int r2, int c2) {
        return Math.abs(r1 - r2) + Math.abs(c1 - c2);
    }

    @Override
    public AStarStreetRouteDto routeWithObstacles(Long storeId) {
        Store store = (storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);

        Long resolvedStoreId = store != null ? store.getId() : (storeId != null ? storeId : 1L);
        String storeName = store != null ? store.getName() : "UTECoffe Flagship";

        int n = 6;
        double[][] grid = {
                {1.0, 1.0, 1.0, 2.5, 1.0, 1.0},
                {1.0, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 1.5, 1.0},
                {1.0, 1.2, 1.0, Double.POSITIVE_INFINITY, 1.2, 1.0},
                {1.0, 3.0, 1.0, 1.0, 1.0, 1.0},
                {1.0, 1.0, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 2.2, 1.0},
                {1.0, 1.0, 1.0, 1.0, 1.0, 1.0}
        };

        AStarOutcome res = findOptimalGridPath(grid, 0, 0, 5, 5);
        List<AStarStreetRouteDto.GridCoordinate> coords = new ArrayList<>();
        for (int i = 0; i < res.pathCoords().size(); i++) {
            int[] rc = res.pathCoords().get(i);
            coords.add(AStarStreetRouteDto.GridCoordinate.builder()
                    .row(rc[0]).col(rc[1]).cumulativeMinutes(res.cumCosts().get(i)).build());
        }

        return AStarStreetRouteDto.builder()
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .algorithm("A* (A-Star) Admissible Manhattan Heuristic Urban Street Router")
                .gridSize(n)
                .nodesExpanded(res.nodesExpanded())
                .optimalPathCostMinutes(res.totalCost())
                .manhattanLowerBoundMinutes(10.0)
                .pathStepsCount(coords.size())
                .optimalPath(coords)
                .build();
    }
}
