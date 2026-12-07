package com.utecoffe.service.impl;

import com.utecoffe.dto.response.JacobiCovarianceSpectrumDto;
import com.utecoffe.service.JacobiMenuCorrelationService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact Cyclic Jacobi Eigenvalue Solver (Symmetric Givens Orthogonal Rotations).
 *
 * Diagonalizes a symmetric category co-consumption covariance matrix A = V * Lambda * V^T
 * until residual off-diagonal Frobenius norm < 1e-8, yielding exact eigenvalues and condition number kappa.
 */
@Service
public class JacobiMenuCorrelationServiceImpl implements JacobiMenuCorrelationService {

    private static final List<String> CATEGORIES = List.of(
            "EspressoCore", "MilkSignatures", "ColdBrewFruit", "ArtisanTea", "BakeryPastry");

    public record JacobiOutcome(double[] eigenvalues, double[][] eigenvectors, double offDiagNorm, int sweeps) {}

    public static JacobiOutcome solveJacobiEigen(double[][] symmetricMatrix, int maxSweeps) {
        int n = symmetricMatrix != null ? symmetricMatrix.length : 0;
        if (n == 0) {
            return new JacobiOutcome(new double[0], new double[0][0], 0.0, 0);
        }

        double[][] a = new double[n][n];
        double[][] v = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(symmetricMatrix[i], 0, a[i], 0, n);
            v[i][i] = 1.0;
        }

        int sweepsUsed = 0;
        double offNorm = offDiagonalNorm(a);
        for (int sweep = 1; sweep <= maxSweeps && offNorm > 1e-8; sweep++) {
            sweepsUsed = sweep;
            for (int p = 0; p < n - 1; p++) {
                for (int q = p + 1; q < n; q++) {
                    double apq = a[p][q];
                    if (Math.abs(apq) < 1e-10) continue;

                    double tau = (a[q][q] - a[p][p]) / (2.0 * apq);
                    double t = (tau >= 0.0)
                            ? 1.0 / (tau + Math.sqrt(1.0 + tau * tau))
                            : -1.0 / (-tau + Math.sqrt(1.0 + tau * tau));
                    double c = 1.0 / Math.sqrt(1.0 + t * t);
                    double s = t * c;

                    double app = a[p][p];
                    double aqq = a[q][q];
                    a[p][p] = app - t * apq;
                    a[q][q] = aqq + t * apq;
                    a[p][q] = 0.0;
                    a[q][p] = 0.0;

                    for (int r = 0; r < n; r++) {
                        if (r != p && r != q) {
                            double arp = a[r][p], arq = a[r][q];
                            a[r][p] = a[p][r] = c * arp - s * arq;
                            a[r][q] = a[q][r] = s * arp + c * arq;
                        }
                        double vrp = v[r][p], vrq = v[r][q];
                        v[r][p] = c * vrp - s * vrq;
                        v[r][q] = s * vrp + c * vrq;
                    }
                }
            }
            offNorm = offDiagonalNorm(a);
        }

        double[] eig = new double[n];
        for (int i = 0; i < n; i++) {
            eig[i] = a[i][i];
        }
        return new JacobiOutcome(eig, v, offNorm, sweepsUsed);
    }

    private static double offDiagonalNorm(double[][] a) {
        double sum = 0.0;
        for (int i = 0; i < a.length; i++) {
            for (int j = i + 1; j < a.length; j++) {
                sum += 2.0 * a[i][j] * a[i][j];
            }
        }
        return Math.sqrt(sum);
    }

    @Override
    public JacobiCovarianceSpectrumDto diagonalizeCategoryCovariance() {
        double[][] cov = {
                {1.45, 0.52, 0.18, 0.12, 0.64},
                {0.52, 1.32, 0.25, 0.28, 0.58},
                {0.18, 0.25, 1.15, 0.62, 0.20},
                {0.12, 0.28, 0.62, 1.10, 0.24},
                {0.64, 0.58, 0.20, 0.24, 1.28}
        };

        JacobiOutcome res = solveJacobiEigen(cov, 25);
        int n = res.eigenvalues().length;

        List<Integer> order = new ArrayList<>();
        double trace = 0.0;
        for (int i = 0; i < n; i++) {
            order.add(i);
            trace += res.eigenvalues()[i];
        }
        order.sort((a, b) -> Double.compare(res.eigenvalues()[b], res.eigenvalues()[a]));

        double maxEig = res.eigenvalues()[order.get(0)];
        double minEig = Math.max(1e-6, res.eigenvalues()[order.get(n - 1)]);
        double kappa = Math.round((maxEig / minEig) * 100.0) / 100.0;

        List<JacobiCovarianceSpectrumDto.EigenAxisFactor> factors = new ArrayList<>();
        for (int rank = 0; rank < n; rank++) {
            int col = order.get(rank);
            int domCatIdx = 0;
            double maxAbs = 0.0;
            for (int r = 0; r < n; r++) {
                if (Math.abs(res.eigenvectors()[r][col]) > maxAbs) {
                    maxAbs = Math.abs(res.eigenvectors()[r][col]);
                    domCatIdx = r;
                }
            }
            double val = Math.round(res.eigenvalues()[col] * 10000.0) / 10000.0;
            double share = trace > 0 ? Math.round((res.eigenvalues()[col] / trace) * 10000.0) / 100.0 : 0.0;
            factors.add(JacobiCovarianceSpectrumDto.EigenAxisFactor.builder()
                    .factorRank(rank + 1)
                    .eigenvalue(val)
                    .varianceSharePercent(share)
                    .dominantCategory(CATEGORIES.get(domCatIdx))
                    .build());
        }

        return JacobiCovarianceSpectrumDto.builder()
                .algorithm("Cyclic Jacobi Eigenvalue Orthogonal Givens Decomposition")
                .matrixDimension(n)
                .jacobiSweepsUsed(res.sweeps())
                .residualOffDiagonalNorm(res.offDiagNorm())
                .covarianceTrace(Math.round(trace * 1000.0) / 1000.0)
                .conditionNumberKappa(kappa)
                .eigenFactors(factors)
                .build();
    }
}
