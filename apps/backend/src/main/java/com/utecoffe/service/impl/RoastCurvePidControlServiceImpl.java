package com.utecoffe.service.impl;

import com.utecoffe.dto.response.RoastCurvePidProfileDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.service.RoastCurvePidControlService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Closed-Loop Discrete PID Thermal Controller for Specialty Drum Coffee Roasting.
 *
 * Tracks an S-curve bean-probe setpoint T*(t) (Charge -> Drying -> Maillard -> First Crack -> Development):
 *   u_t = clamp( K_p * e_t + K_i * sum(e) + K_d * (e_t - e_{t-1}), 5.0, 100.0 )
 * with conditional integral anti-windup and first-order thermal drum lag dynamics.
 */
@Service
public class RoastCurvePidControlServiceImpl implements RoastCurvePidControlService {

    private final IngredientRepository ingredientRepository;

    public RoastCurvePidControlServiceImpl(IngredientRepository ingredientRepository) {
        this.ingredientRepository = ingredientRepository;
    }

    public record PidSimulationResult(
            List<RoastCurvePidProfileDto.RoastPidStep> steps,
            double rmsErrorCelsius,
            double peakRor,
            double firstCrackTemp,
            double dropTemp,
            double developmentTimeRatioPct
    ) {}

    public static PidSimulationResult simulateClosedLoopPid(int totalMinutes, double kp, double ki, double kd) {
        int mins = Math.max(8, Math.min(16, totalMinutes));
        double[] targets = new double[mins + 1];
        for (int t = 0; t <= mins; t++) {
            double u = (double) t / mins;
            // S-curve bean temperature trajectory from 92C turning point to 204.5C drop
            targets[t] = 92.0 + 112.5 * (1.0 - Math.exp(-3.1 * u)) / (1.0 - Math.exp(-3.1));
        }

        double actualTemp = 92.0;
        double integral = 0.0;
        double prevErr = 0.0;
        double sqErrSum = 0.0;
        double peakRor = 0.0;
        double firstCrackTemp = 196.0;
        int firstCrackMinute = (int) Math.round(mins * 0.80);

        List<RoastCurvePidProfileDto.RoastPidStep> steps = new ArrayList<>();
        for (int t = 0; t <= mins; t++) {
            double target = targets[t];
            double err = target - actualTemp;
            double candIntegral = Math.max(-25.0, Math.min(25.0, integral + err));
            double deriv = (t == 0) ? 0.0 : (err - prevErr);
            double rawPower = 38.0 + kp * err + ki * candIntegral + kd * deriv;
            double burner = Math.max(5.0, Math.min(100.0, rawPower));
            // Conditional anti-windup
            if (rawPower == burner) {
                integral = candIntegral;
            }

            double prevTemp = actualTemp;
            if (t > 0) {
                double heatGain = 0.24 * burner - 0.032 * (actualTemp - 25.0);
                actualTemp = actualTemp + heatGain;
            }
            double ror = (t == 0) ? 0.0 : (actualTemp - prevTemp);
            if (ror > peakRor) peakRor = ror;

            double postErr = target - actualTemp;
            sqErrSum += postErr * postErr;
            prevErr = err;

            if (actualTemp >= 195.0 && firstCrackTemp == 196.0) {
                firstCrackTemp = actualTemp;
                firstCrackMinute = t;
            }

            String phase = actualTemp < 150.0 ? "DRYING (Thoát ẩm)"
                    : (actualTemp < 194.5 ? "MAILLARD (Tạo hương)" : "DEVELOPMENT (Phát triển)");
            steps.add(RoastCurvePidProfileDto.RoastPidStep.builder()
                    .minute(t)
                    .targetTempCelsius(Math.round(target * 100.0) / 100.0)
                    .actualDrumTempCelsius(Math.round(actualTemp * 100.0) / 100.0)
                    .rateOfRiseDegPerMin(Math.round(ror * 100.0) / 100.0)
                    .burnerPowerPercent(Math.round(burner * 10.0) / 10.0)
                    .phase(phase)
                    .build());
        }

        double rms = Math.sqrt(sqErrSum / (mins + 1));
        double dtr = ((double) Math.max(1, mins - firstCrackMinute) / mins) * 100.0;
        return new PidSimulationResult(steps, rms, peakRor, firstCrackTemp, actualTemp, dtr);
    }

    @Override
    public RoastCurvePidProfileDto simulatePidRoastProfile(String originLot, int targetDurationMin) {
        String resolvedLot = (originLot != null && !originLot.isBlank()) ? originLot.trim() : null;
        if (resolvedLot == null && ingredientRepository != null) {
            resolvedLot = ingredientRepository.findAll().stream()
                    .map(Ingredient::getName)
                    .filter(Objects::nonNull)
                    .filter(n -> n.toLowerCase(Locale.ROOT).contains("arabica") || n.toLowerCase(Locale.ROOT).contains("cà phê"))
                    .findFirst()
                    .orElse("Cầu Đất Arabica Washed Micro-Lot");
        }
        if (resolvedLot == null) resolvedLot = "Cầu Đất Arabica Washed Micro-Lot";

        int mins = Math.max(9, Math.min(15, targetDurationMin > 0 ? targetDurationMin : 12));
        PidSimulationResult res = simulateClosedLoopPid(mins, 4.2, 0.85, 1.4);

        String verdict = res.rmsErrorCelsius() <= 4.0
                ? "OPTIMAL_PID_TRACKING (RoR giảm mượt — bảo toàn acid trái cây & vị ngọt caramel)"
                : "CALIBRATE_AIRFLOW (Cần hiệu chỉnh van gió để giảm dao động nhiệt đầu mẻ)";

        return RoastCurvePidProfileDto.builder()
                .algorithm("Closed-Loop Discrete PID Thermal Roast Controller (Anti-Windup + RoR Tracking)")
                .originLotName(resolvedLot)
                .totalRoastMinutes(mins)
                .developmentTimeRatioPercent(Math.round(res.developmentTimeRatioPct() * 10.0) / 10.0)
                .firstCrackTempCelsius(Math.round(res.firstCrackTemp() * 100.0) / 100.0)
                .dropTempCelsius(Math.round(res.dropTemp() * 100.0) / 100.0)
                .rmsTrackingErrorCelsius(Math.round(res.rmsErrorCelsius() * 100.0) / 100.0)
                .peakRateOfRiseDegPerMin(Math.round(res.peakRor() * 100.0) / 100.0)
                .roastQualityVerdict(verdict)
                .curveSteps(res.steps())
                .build();
    }
}
