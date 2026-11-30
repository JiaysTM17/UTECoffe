package com.utecoffe.service.impl;

import com.utecoffe.dto.response.AcousticFirstCrackDto;
import com.utecoffe.service.AcousticRoastSpectralService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Discrete Fourier Transform (DFT / Spectral Power Band) Acoustic First-Crack Roast Detector.
 *
 * Isolates high-frequency exothermic cell-wall pop energy in [1.2 kHz, 3.8 kHz] against
 * low mechanical drum/motor rumble in [100 Hz, 400 Hz] using Hann-windowed spectral estimation.
 */
@Service
public class AcousticRoastSpectralServiceImpl implements AcousticRoastSpectralService {

    public record SpectralResult(
            double lowRumbleEnergy,
            double crackBandEnergy,
            double crackSnrDb,
            boolean firstCrackDetected,
            List<AcousticFirstCrackDto.FrequencyBinPower> topPeaks
    ) {}

    public static SpectralResult analyzeWaveformSpectrum(double[] samples, double sampleRateHz) {
        int N = samples != null ? samples.length : 0;
        if (N < 16) {
            return new SpectralResult(0.0, 0.0, 0.0, false, List.of());
        }

        double lowBand = 0.0;
        double crackBand = 0.0;
        List<AcousticFirstCrackDto.FrequencyBinPower> bins = new ArrayList<>();

        int half = N / 2;
        for (int k = 1; k < half; k++) {
            double re = 0.0;
            double im = 0.0;
            for (int n = 0; n < N; n++) {
                double hann = 0.5 * (1.0 - Math.cos(2.0 * Math.PI * n / (N - 1)));
                double angle = 2.0 * Math.PI * k * n / N;
                re += samples[n] * hann * Math.cos(angle);
                im -= samples[n] * hann * Math.sin(angle);
            }
            double mag = Math.sqrt(re * re + im * im) / (N / 2.0);
            double power = mag * mag;
            double freq = k * sampleRateHz / N;

            String bandName;
            if (freq >= 100.0 && freq <= 450.0) {
                lowBand += power;
                bandName = "MECHANICAL_RUMBLE_100_450Hz";
            } else if (freq >= 1200.0 && freq <= 3800.0) {
                crackBand += power;
                bandName = "FIRST_CRACK_EXOTHERMIC_1.2_3.8kHz";
            } else {
                bandName = "MID_AMBIENT";
            }
            bins.add(AcousticFirstCrackDto.FrequencyBinPower.builder()
                    .frequencyHz(Math.round(freq * 10.0) / 10.0)
                    .magnitudePower(Math.round(power * 10000.0) / 10000.0)
                    .acousticBand(bandName)
                    .build());
        }

        bins.sort(Comparator.comparingDouble(AcousticFirstCrackDto.FrequencyBinPower::getMagnitudePower).reversed());
        List<AcousticFirstCrackDto.FrequencyBinPower> top5 = bins.size() > 5 ? new ArrayList<>(bins.subList(0, 5)) : bins;
        double snrDb = 10.0 * Math.log10((crackBand + 1e-9) / (lowBand + 1e-9));
        boolean detected = snrDb >= 2.5 && crackBand > lowBand * 1.8;

        return new SpectralResult(lowBand, crackBand, snrDb, detected, top5);
    }

    @Override
    public AcousticFirstCrackDto analyzeFirstCrackSpectrum(int sampleWindowSize) {
        int N = Math.max(32, Math.min(128, sampleWindowSize > 0 ? sampleWindowSize : 64));
        double fs = 8000.0; // 8 kHz Nyquist = 4 kHz

        // Synthesize realistic acoustic roast drum burst: 250 Hz mechanical drum + strong 2.25 kHz & 2.75 kHz First-Crack snaps
        double[] wave = new double[N];
        for (int n = 0; n < N; n++) {
            double t = n / fs;
            double rumble = 0.28 * Math.sin(2.0 * Math.PI * 250.0 * t);
            double pop1 = 0.72 * Math.sin(2.0 * Math.PI * 2250.0 * t);
            double pop2 = 0.45 * Math.sin(2.0 * Math.PI * 2750.0 * t);
            wave[n] = rumble + pop1 + pop2;
        }

        SpectralResult res = analyzeWaveformSpectrum(wave, fs);
        String verdict = res.firstCrackDetected()
                ? "FIRST_CRACK_DETECTED (Năng lượng pop 1.2–3.8kHz vượt nền cơ khí +SNR="
                + (Math.round(res.crackSnrDb() * 10.0) / 10.0) + " dB — chuyển sang phase Development)"
                : "PRE_CRACK_HEATING (Chưa xuất hiện tín hiệu nứt hạt đặc trưng)";

        return AcousticFirstCrackDto.builder()
                .algorithm("Hann-Windowed DFT Spectral First-Crack Roaster Detector")
                .fftWindowSamples(N)
                .samplingRateHz(fs)
                .lowMechanicalRumbleEnergy(Math.round(res.lowRumbleEnergy() * 10000.0) / 10000.0)
                .crackBandSpectralEnergy(Math.round(res.crackBandEnergy() * 10000.0) / 10000.0)
                .spectralCrackSnrDb(Math.round(res.crackSnrDb() * 100.0) / 100.0)
                .firstCrackDetected(res.firstCrackDetected())
                .acousticVerdict(verdict)
                .dominantSpectralPeaks(res.topPeaks())
                .build();
    }
}
