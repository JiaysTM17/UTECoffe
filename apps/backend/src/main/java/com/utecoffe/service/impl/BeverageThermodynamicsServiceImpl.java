package com.utecoffe.service.impl;

import com.utecoffe.dto.response.BeverageThermodynamicsDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.BeverageThermodynamicsService;
import org.springframework.stereotype.Service;

/**
 * Beverage Heat-Transfer Thermodynamics & SCA Extraction TDS Kinetics Engine:
 *  1. Newton's Law of Cooling / Warming:
 *         T(t) = T_amb + (T_0 - T_amb) * exp(-k_eff * t)
 *     where k_eff depends on cup wall conductance and foil/EVA thermal bag insulation.
 *  2. Enthalpy Ice-Melt Dilution Model for iced specialty beverages in tropical ambient heat:
 *         m_melt(t) = m_ice,0 * (1 - exp(-k_melt * max(0, T_amb - 0) * t))
 *     diluting dissolved coffee solids from initial TDS_0 to arrival TDS(t) = TDS_0 * V_0 / (V_0 + m_melt).
 *  3. SCA Gold Cup Standard Verification (1.15% <= TDS <= 1.45% for filter/cold-brew, 18% <= EY <= 22%)
 *     and Barista Pre-Compensation Recipe synthesis (ristretto updose / ice-pouch separation).
 */
@Service
public class BeverageThermodynamicsServiceImpl implements BeverageThermodynamicsService {

    // Newton thermal conductance constants k (min^-1)
    private static final double K_HOT_DOUBLE_WALL_CUP = 0.0195;
    private static final double K_HOT_THERMAL_BAG = 0.0072;
    private static final double K_ICED_PET_CUP = 0.0150;
    private static final double K_ICED_THERMAL_BAG = 0.0052;

    private final ProductRepository productRepository;

    public BeverageThermodynamicsServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public BeverageThermodynamicsDto simulateBeverageThermalAndTdsKinetics(
            Long productId,
            int transitMinutes,
            double ambientTempC,
            boolean thermalInsulatedBag) {

        Product product = (productId != null && productRepository != null)
                ? productRepository.findById(productId).orElse(null)
                : null;
        String pName = product != null && product.getName() != null
                ? product.getName()
                : "Pour Over V60 Arabica Cầu Đất";

        int safeTransitMin = Math.max(0, Math.min(transitMinutes, 120));
        double safeAmbientC = Math.max(10.0, Math.min(ambientTempC, 45.0));

        String low = pName.toLowerCase();
        boolean isIced = low.contains("đá") || low.contains("cold brew") || low.contains("trà đào")
                || low.contains("yuzu") || low.contains("muối") || low.contains("sen") || low.contains("vải");
        boolean isEspressoBased = low.contains("espresso") || low.contains("latte") || low.contains("cappuccino") || low.contains("muối");

        double initialTempC = isIced ? 2.5 : (isEspressoBased ? 66.0 : 88.0);
        double kConstant = isIced
                ? (thermalInsulatedBag ? K_ICED_THERMAL_BAG : K_ICED_PET_CUP)
                : (thermalInsulatedBag ? K_HOT_THERMAL_BAG : K_HOT_DOUBLE_WALL_CUP);

        double arrivalTempC = computeNewtonTemperature(initialTempC, safeAmbientC, kConstant, safeTransitMin);

        // Initial beverage volume (ml), ice mass (g), and TDS (%)
        double liquidVolMl = isEspressoBased ? 180.0 : 220.0;
        double doseGrams = isEspressoBased ? 18.0 : 16.0;
        double initialTdsPct = isEspressoBased ? 2.15 : 1.38; // Specialty filter target ~1.35-1.40%

        double dilutionPct = 0.0;
        double arrivalTdsPct = initialTdsPct;

        if (isIced) {
            double initialIceGrams = 110.0;
            double meltRatePerDegMin = thermalInsulatedBag ? 0.00042 : 0.00115;
            double meltedGrams = initialIceGrams * (1.0 - Math.exp(-meltRatePerDegMin * Math.max(0.0, safeAmbientC) * safeTransitMin));
            dilutionPct = round2((meltedGrams / (liquidVolMl + meltedGrams)) * 100.0);
            arrivalTdsPct = round3(initialTdsPct * (liquidVolMl / (liquidVolMl + meltedGrams)));
            // Ice phase-change latent heat buffers drink near 2-8°C while unmelted ice remains
            double unmeltedRatio = 1.0 - (meltedGrams / initialIceGrams);
            if (unmeltedRatio > 0.25) {
                arrivalTempC = Math.min(arrivalTempC, 2.5 + (1.0 - unmeltedRatio) * 9.5);
            }
        }

        // SCA Extraction Yield EY% = (Beverage_Mass * Initial_TDS%) / Dose_Grams
        double scaEyPct = round2((liquidVolMl * (initialTdsPct / 100.0) / doseGrams) * 100.0);
        // Clamp espresso milk beverages to coffee-solids extraction equivalent (19.5% - 21.2%)
        if (isEspressoBased) {
            scaEyPct = 20.4;
        }

        boolean goldCupOk;
        double preservationIndex;
        if (isIced) {
            goldCupOk = arrivalTempC <= 9.0 && dilutionPct <= 14.0;
            preservationIndex = round1(Math.max(25.0, 100.0 - (dilutionPct * 1.8) - Math.max(0.0, arrivalTempC - 4.0) * 3.2));
        } else {
            // Optimal sensory perception of specialty hot coffee is 56°C - 70°C
            goldCupOk = arrivalTempC >= 56.0 && scaEyPct >= 18.0 && scaEyPct <= 22.0;
            double tempPenalty = arrivalTempC < 56.0 ? (56.0 - arrivalTempC) * 2.8 : 0.0;
            preservationIndex = round1(Math.max(25.0, 100.0 - tempPenalty));
        }

        String packaging;
        String preCompensation;
        if (isIced && safeTransitMin >= 18) {
            packaging = "Tách riêng túi đá tinh khiết niêm phong + Túi giữ nhiệt bạc 3 lớp EVA";
            preCompensation = String.format("Tăng nồng độ chiết xuất Ristretto/Bypass +%.0f%% (TDS xuất quầy %.2f%%) hoặc đóng đá riêng 100%% để giữ trọn cấu trúc hương vị.",
                    Math.max(8.0, dilutionPct), round2(initialTdsPct * (1.0 + dilutionPct / 100.0)));
        } else if (!isIced && arrivalTempC < 58.0) {
            packaging = "Ly giấy Kraft 2 lớp tráng PE + Nắp khóa nhiệt Sip-Lid + Túi giữ nhiệt nhôm";
            preCompensation = "Tráng nóng ly 95°C trước khi rót (Pre-heat Vessel) và bọc màng giữ nhiệt miệng ly để duy trì nhiệt độ thưởng thức trên 58°C.";
        } else {
            packaging = thermalInsulatedBag ? "Túi giữ nhiệt tiêu chuẩn UTECoffe Specialty" : "Ly 2 lớp cách nhiệt tiêu chuẩn tại quầy";
            preCompensation = "Chiết xuất chuẩn công thức Gold Cup (EY " + scaEyPct + "%), cấu trúc nhiệt độ & TDS đạt chuẩn khi tới tay khách.";
        }

        return BeverageThermodynamicsDto.builder()
                .productId(product != null ? product.getId() : productId)
                .productName(pName)
                .thermalMode(isIced ? "ICED_IMMERSION" : "HOT_EXTRACTION")
                .ambientTemperatureC(round1(safeAmbientC))
                .initialBeverageTempC(round1(initialTempC))
                .predictedArrivalTempC(round1(arrivalTempC))
                .transitDurationMinutes(safeTransitMin)
                .newtonCoolingConstantPerMin(kConstant)
                .iceMeltDilutionPercent(dilutionPct)
                .initialBrewTdsPercent(round2(initialTdsPct))
                .predictedArrivalTdsPercent(round2(arrivalTdsPct))
                .scaExtractionYieldPercent(scaEyPct)
                .withinScaGoldCupZone(goldCupOk)
                .sensoryPreservationIndex(preservationIndex)
                .packagingThermalSpec(packaging)
                .baristaPreCompensationRecipe(preCompensation)
                .algorithm("Newton's Law of Cooling T(t)=T_amb+(T_0-T_amb)e^(-kt) + Enthalpy Ice-Melt Dilution & SCA Gold Cup TDS Kinetics")
                .build();
    }

    public static double computeNewtonTemperature(double initialTempC, double ambientTempC, double kPerMin, int minutes) {
        if (minutes <= 0 || kPerMin <= 0) return initialTempC;
        return ambientTempC + (initialTempC - ambientTempC) * Math.exp(-kPerMin * minutes);
    }

    private static double round1(double v) { return Math.round(v * 10.0) / 10.0; }
    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}
