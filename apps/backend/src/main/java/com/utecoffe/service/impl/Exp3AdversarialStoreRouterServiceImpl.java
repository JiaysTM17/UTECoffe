package com.utecoffe.service.impl;

import com.utecoffe.dto.response.Exp3StoreRoutingDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.Exp3AdversarialStoreRouterService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Adversarial Multi-Armed Bandit Store-Hub Router using Auer-Cesa-Bianchi-Freund-Schapire Exp3.
 *
 * Updates exponential arm weights via unbiased importance-weighted reward estimates:
 *   p_i(t) = (1 - gamma) * (w_i / sum_j w_j) + gamma / K
 *   xHat_a = reward(a) / p_a(t),   log w_a <- log w_a + (gamma / K) * xHat_a
 * maintaining adversarial regret guarantees under sudden traffic spikes or road closures.
 */
@Service
public class Exp3AdversarialStoreRouterServiceImpl implements Exp3AdversarialStoreRouterService {

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;

    public Exp3AdversarialStoreRouterServiceImpl(StoreRepository storeRepository,
                                                 OrderRepository orderRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
    }

    public record Exp3Outcome(double[] probabilities, double[] logWeights, double expectedCumulativeReward, int chosenBestIdx) {}

    public static Exp3Outcome runExp3(double[][] rewardMatrixByRound, double gamma) {
        int rounds = rewardMatrixByRound != null ? rewardMatrixByRound.length : 0;
        if (rounds == 0 || rewardMatrixByRound[0].length == 0) {
            return new Exp3Outcome(new double[0], new double[0], 0.0, 0);
        }
        int k = rewardMatrixByRound[0].length;
        double safeGamma = Math.max(0.02, Math.min(0.50, gamma));

        double[] logW = new double[k];
        double[] probs = new double[k];
        double cumExpected = 0.0;
        Random rng = new Random(2026L);

        for (int t = 0; t < rounds; t++) {
            double maxLogW = Arrays.stream(logW).max().orElse(0.0);
            double sumExp = 0.0;
            double[] weights = new double[k];
            for (int i = 0; i < k; i++) {
                weights[i] = Math.exp(logW[i] - maxLogW);
                sumExp += weights[i];
            }
            for (int i = 0; i < k; i++) {
                probs[i] = (1.0 - safeGamma) * (weights[i] / sumExp) + (safeGamma / k);
            }

            // Sample arm a ~ p(t)
            double u = rng.nextDouble();
            double cdf = 0.0;
            int chosen = k - 1;
            for (int i = 0; i < k; i++) {
                cdf += probs[i];
                if (u <= cdf) {
                    chosen = i;
                    break;
                }
            }

            double r = Math.max(0.0, Math.min(1.0, rewardMatrixByRound[t][chosen]));
            for (int i = 0; i < k; i++) {
                cumExpected += probs[i] * Math.max(0.0, Math.min(1.0, rewardMatrixByRound[t][i]));
            }
            double xHat = r / Math.max(1e-6, probs[chosen]);
            logW[chosen] += (safeGamma / k) * xHat;
        }

        // Compute final stabilized distribution
        double maxLogW = Arrays.stream(logW).max().orElse(0.0);
        double sumExp = 0.0;
        for (int i = 0; i < k; i++) {
            sumExp += Math.exp(logW[i] - maxLogW);
        }
        int bestIdx = 0;
        for (int i = 0; i < k; i++) {
            probs[i] = (1.0 - safeGamma) * (Math.exp(logW[i] - maxLogW) / sumExp) + (safeGamma / k);
            if (probs[i] > probs[bestIdx]) {
                bestIdx = i;
            }
        }
        return new Exp3Outcome(probs, logW, round3(cumExpected), bestIdx);
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    @Override
    public Exp3StoreRoutingDto routeAdversarialOrdersExp3(double gamma, int rounds) {
        int safeRounds = Math.max(20, Math.min(300, rounds));
        double safeGamma = Double.isFinite(gamma) ? Math.max(0.02, Math.min(0.50, gamma)) : 0.12;

        List<Store> stores = storeRepository.findByIsActiveTrue();
        if (stores == null || stores.isEmpty()) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Thủ Đức Flagship").build(),
                    Store.builder().id(2L).name("UTECoffe Quận 1 Signature").build(),
                    Store.builder().id(3L).name("UTECoffe Bình Thạnh Campus").build()
            );
        }

        int k = stores.size();
        double[] baseQual = new double[k];
        for (int i = 0; i < k; i++) {
            Store s = stores.get(i);
            List<Order> recent = (s.getId() != null) ? orderRepository.findRecentOrdersByStore(s.getId()) : List.of();
            long completed = recent != null ? recent.stream().filter(o -> o.getStatus() == OrderStatus.COMPLETED).count() : 0;
            long activeBacklog = recent != null ? recent.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PENDING || o.getStatus() == OrderStatus.PREPARING).count() : 0;
            double score = 0.68 + Math.min(0.25, completed * 0.02) - Math.min(0.30, activeBacklog * 0.04);
            baseQual[i] = Math.max(0.25, Math.min(0.95, score + (i == 0 ? 0.07 : 0.0)));
        }

        double[][] rewards = new double[safeRounds][k];
        for (int t = 0; t < safeRounds; t++) {
            for (int i = 0; i < k; i++) {
                // Adversarial non-stationary mid-window penalty wave shifting across branches
                double advShift = (t > safeRounds / 3 && t < (2 * safeRounds) / 3 && i == (k - 1)) ? -0.18 : 0.0;
                double ripple = 0.04 * Math.sin(0.3 * t + i);
                rewards[t][i] = Math.max(0.10, Math.min(0.98, baseQual[i] + advShift + ripple));
            }
        }

        Exp3Outcome outcome = runExp3(rewards, safeGamma);
        List<Exp3StoreRoutingDto.StoreArmWeight> armDtos = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            Store s = stores.get(i);
            armDtos.add(Exp3StoreRoutingDto.StoreArmWeight.builder()
                    .storeId(s.getId() != null ? s.getId() : (long) (i + 1))
                    .storeName(s.getName())
                    .selectionProbability(round4(outcome.probabilities()[i]))
                    .expWeight(round3(Math.exp(Math.min(10.0, outcome.logWeights()[i]))))
                    .observedFulfillmentReward(round3(baseQual[i]))
                    .build());
        }

        Store winner = stores.get(outcome.chosenBestIdx());
        return Exp3StoreRoutingDto.builder()
                .algorithm("Exp3 Adversarial Multi-Armed Bandit Store-Hub Router")
                .explorationGamma(safeGamma)
                .simulationRounds(safeRounds)
                .recommendedHubStoreId(winner.getId() != null ? winner.getId() : 1L)
                .recommendedHubStoreName(winner.getName())
                .expectedCumulativeReward(outcome.expectedCumulativeReward())
                .storeArms(armDtos)
                .build();
    }
}
