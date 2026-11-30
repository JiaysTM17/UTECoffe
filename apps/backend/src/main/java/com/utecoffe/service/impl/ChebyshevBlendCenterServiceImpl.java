package com.utecoffe.service.impl;

import com.utecoffe.dto.response.PolytopeBlendMarginDto;
import com.utecoffe.service.ChebyshevBlendCenterService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Projected Subgradient Max-Min Chebyshev Polytope Center Solver for Robust Coffee Blend Formulation.
 *
 * Maximizes the worst-case safety margin r across target sensory constraint corridors [L_k, U_k]:
 *   max_{w on simplex}  min_k  min( a_k^T w - L_k, U_k - a_k^T w )
 * protecting cup flavor consistency against single-harvest bean moisture or roast variance.
 */
@Service
public class ChebyshevBlendCenterServiceImpl implements ChebyshevBlendCenterService {

    public record BlendLotSpec(String name, double acidity, double body, double sweetness) {}

    public record ChebyshevSolution(double[] weights, double minMarginRadius, double[] resultingTraits) {}

    public static ChebyshevSolution solveChebyshevCenterOnSimplex(
            List<BlendLotSpec> lots,
            double[] minBounds,
            double[] maxBounds) {
        int n = lots.size();
        double[] w = new double[n];
        Arrays.fill(w, 1.0 / n);

        double[] bestW = Arrays.copyOf(w, n);
        double bestRadius = Double.NEGATIVE_INFINITY;

        for (int step = 0; step < 350; step++) {
            double[] traits = new double[3];
            for (int i = 0; i < n; i++) {
                traits[0] += w[i] * lots.get(i).acidity();
                traits[1] += w[i] * lots.get(i).body();
                traits[2] += w[i] * lots.get(i).sweetness();
            }

            // Locate tightest (worst-margin) constraint among 6 corridor faces (3 lower + 3 upper)
            double minMargin = Double.POSITIVE_INFINITY;
            int worstDim = 0;
            double worstSign = 1.0;
            for (int k = 0; k < 3; k++) {
                double lowM = traits[k] - minBounds[k];
                if (lowM < minMargin) {
                    minMargin = lowM;
                    worstDim = k;
                    worstSign = 1.0; // increase trait[k]
                }
                double highM = maxBounds[k] - traits[k];
                if (highM < minMargin) {
                    minMargin = highM;
                    worstDim = k;
                    worstSign = -1.0; // decrease trait[k]
                }
            }

            if (minMargin > bestRadius) {
                bestRadius = minMargin;
                System.arraycopy(w, 0, bestW, 0, n);
            }

            double lr = 0.08 / Math.sqrt(step + 1.0);
            double[] next = new double[n];
            for (int i = 0; i < n; i++) {
                double coeff = switch (worstDim) {
                    case 0 -> lots.get(i).acidity();
                    case 1 -> lots.get(i).body();
                    default -> lots.get(i).sweetness();
                };
                next[i] = w[i] + lr * worstSign * coeff;
            }
            w = QuadraticMarkowitzMenuServiceImpl.projectOntoSimplex(next);
        }

        double[] finalTraits = new double[3];
        for (int i = 0; i < n; i++) {
            finalTraits[0] += bestW[i] * lots.get(i).acidity();
            finalTraits[1] += bestW[i] * lots.get(i).body();
            finalTraits[2] += bestW[i] * lots.get(i).sweetness();
        }
        return new ChebyshevSolution(bestW, bestRadius, finalTraits);
    }

    @Override
    public PolytopeBlendMarginDto solveRobustChebyshevBlend() {
        List<BlendLotSpec> lots = List.of(
                new BlendLotSpec("Cầu Đất Arabica Washed", 4.1, 3.3, 3.9),
                new BlendLotSpec("Đắk Lắk Fine Robusta Honey", 1.8, 4.9, 3.4),
                new BlendLotSpec("Ethiopia Guji Natural", 4.6, 2.9, 4.4),
                new BlendLotSpec("Brazil Cerrado Chocolate", 2.6, 4.3, 4.5)
        );
        // Safe espresso/signature sensory corridor [Acidity, Body, Sweetness]
        double[] minB = {2.9, 3.6, 3.8};
        double[] maxB = {3.8, 4.4, 4.4};

        ChebyshevSolution sol = solveChebyshevCenterOnSimplex(lots, minB, maxB);
        List<PolytopeBlendMarginDto.OriginBlendShare> shares = new ArrayList<>();
        for (int i = 0; i < lots.size(); i++) {
            BlendLotSpec b = lots.get(i);
            shares.add(PolytopeBlendMarginDto.OriginBlendShare.builder()
                    .originName(b.name())
                    .weightPercent(Math.round(sol.weights()[i] * 1000.0) / 10.0)
                    .acidityScore(b.acidity())
                    .bodyScore(b.body())
                    .sweetnessScore(b.sweetness())
                    .build());
        }

        return PolytopeBlendMarginDto.builder()
                .algorithm("Chebyshev Polytope Max-Min Tolerance Centering (Subgradient Simplex)")
                .originComponents(lots.size())
                .chebyshevToleranceRadius(Math.round(sol.minMarginRadius() * 10000.0) / 10000.0)
                .resultingAcidity(Math.round(sol.resultingTraits()[0] * 100.0) / 100.0)
                .resultingBody(Math.round(sol.resultingTraits()[1] * 100.0) / 100.0)
                .resultingSweetness(Math.round(sol.resultingTraits()[2] * 100.0) / 100.0)
                .blendWeights(shares)
                .build();
    }
}
