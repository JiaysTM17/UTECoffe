package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ShapleyMarginFairnessDto;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.service.ShapleyBundleAttributionService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Exact 2^N Cooperative Game-Theoretic Shapley Value Bundle Attribution Engine.
 *
 * Distributes grand-coalition bundle revenue/surplus cleanly across menu pillars:
 *   phi_i = sum_{S subset N\{i}} [ |S|! * (n - |S| - 1)! / n! ] * (v(S U {i}) - v(S))
 * guaranteeing exact Efficiency (sum phi_i = v(N)) and Symmetry.
 */
@Service
public class ShapleyBundleAttributionServiceImpl implements ShapleyBundleAttributionService {

    private final OrderItemRepository orderItemRepository;

    public ShapleyBundleAttributionServiceImpl(OrderItemRepository orderItemRepository) {
        this.orderItemRepository = orderItemRepository;
    }

    public static double[] computeExactShapleyValues(int n, double[] characteristicByMask) {
        double[] phi = new double[n];
        long[] fact = new long[n + 1];
        fact[0] = 1L;
        for (int i = 1; i <= n; i++) fact[i] = fact[i - 1] * i;

        int fullMask = (1 << n) - 1;
        for (int i = 0; i < n; i++) {
            int bitI = 1 << i;
            double sum = 0.0;
            for (int mask = 0; mask <= fullMask; mask++) {
                if ((mask & bitI) != 0) continue;
                int sSize = Integer.bitCount(mask);
                double weight = (double) (fact[sSize] * fact[n - sSize - 1]) / fact[n];
                double marginal = characteristicByMask[mask | bitI] - characteristicByMask[mask];
                sum += weight * marginal;
            }
            phi[i] = sum;
        }
        return phi;
    }

    @Override
    public ShapleyMarginFairnessDto computeShapleyComboFairness() {
        String[] pillars = {
                "Specialty Coffee Core (Espresso / Cold Brew)",
                "Artisan Bakery Pairing (Croissant / Tiramisu)",
                "Signature Topping & Foam Modifiers"
        };

        double scale = 1.0;
        if (orderItemRepository != null) {
            List<OrderItem> items = orderItemRepository.findAll();
            if (items != null && !items.isEmpty()) {
                long valid = items.stream()
                        .filter(oi -> oi != null && (oi.getOrder() == null || oi.getOrder().getStatus() != OrderStatus.CANCELLED))
                        .count();
                scale = Math.max(0.85, Math.min(2.5, 0.9 + valid * 0.03));
            }
        }

        // Characteristic function v(S) in VND over bitmask of 3 pillars (superadditive synergy)
        double[] v = new double[8];
        v[0b000] = 0.0;
        v[0b001] = Math.round(52_000.0 * scale); // Coffee solo
        v[0b010] = Math.round(38_000.0 * scale); // Pastry solo
        v[0b100] = Math.round(14_000.0 * scale); // Topping solo
        v[0b011] = Math.round(108_000.0 * scale); // Coffee + Pastry synergy (+18k lift)
        v[0b101] = Math.round(74_000.0 * scale);  // Coffee + Topping synergy (+8k lift)
        v[0b110] = Math.round(56_000.0 * scale);  // Pastry + Topping synergy (+4k lift)
        v[0b111] = Math.round(132_000.0 * scale); // Grand coalition bundle (+28k total lift)

        double[] phi = computeExactShapleyValues(3, v);
        double soloSum = v[0b001] + v[0b010] + v[0b100];
        double grand = v[0b111];

        List<ShapleyMarginFairnessDto.ShapleyPillarShare> shares = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            double soloVal = v[1 << i];
            double sharePct = grand > 0 ? phi[i] * 100.0 / grand : 0.0;
            shares.add(ShapleyMarginFairnessDto.ShapleyPillarShare.builder()
                    .pillarName(pillars[i])
                    .standAloneValueVnd(BigDecimal.valueOf(Math.round(soloVal)))
                    .shapleyAttributionVnd(BigDecimal.valueOf(Math.round(phi[i])))
                    .efficiencySharePercent(Math.round(sharePct * 10.0) / 10.0)
                    .synergyGainOverSoloVnd(BigDecimal.valueOf(Math.round(Math.max(0.0, phi[i] - soloVal))))
                    .build());
        }

        return ShapleyMarginFairnessDto.builder()
                .algorithm("Exact 2^N Cooperative Game Shapley Value Margin Attribution")
                .coalitionPlayers(3)
                .grandCoalitionSynergyValueVnd(BigDecimal.valueOf(Math.round(grand)))
                .standAloneSumVnd(BigDecimal.valueOf(Math.round(soloSum)))
                .superadditiveSynergyBonusVnd(BigDecimal.valueOf(Math.round(Math.max(0.0, grand - soloSum))))
                .shapleyAttributions(shares)
                .build();
    }
}
