package com.github.mayconr.juoserver.game.skill;

import com.github.mayconr.juoserver.game.GamePlaySettings.Mobile.Skills;
import com.github.mayconr.juoserver.game.GamePlaySettings.Player.Limits;
import com.github.mayconr.juoserver.game.model.SkillValue;
import lombok.RequiredArgsConstructor;

/** Pure gain formulas, independent of flows, randomness and event delivery. */
@RequiredArgsConstructor
public final class SkillGainCalculator {
    private final Skills settings;
    private final Limits limits;

    public double calculateChance(SkillValue skill, double trainingIntensity) {
        final var minGainChance = settings.minGainChance();
        final var maxGainChance = limits.maxSkillGainChance();
        final var balanceOffset = settings.balanceOffset();

        final var rawChance =
                (trainingIntensity - skill.getBase() + balanceOffset) / 100.0;

        return Math.clamp(rawChance, minGainChance, maxGainChance);
    }

    /**
     * Gain amount with monotonic training intensity scaling.
     * Higher training intensity will never reduce the gain.
     */
    public double calculateGainAmount(SkillValue skill, double trainingIntensity) {
        final double baseGain = settings.baseGain();

        final double current = skill.getBase();
        final double cap = skill.getCap();

        if (cap <= 0) {
            return 0;
        }

        // Cap-based diminishing returns (smooth)
        double capFactor = 1.0 - (current / cap);
        capFactor = Math.clamp(capFactor, 0.1, 1.0);

        // Training intensity scaling (monotonic)
        double trainingIntensityFactor = trainingIntensity / cap;
        trainingIntensityFactor = Math.clamp(trainingIntensityFactor, 0.5, 1.5);

        // Multipliers <= 1 or a non-positive threshold disable the beginner bonus.
        final double beginnerGainMultiplier = settings.beginnerGainMultiplier();
        final double beginnerGainThreshold = settings.beginnerGainThreshold();
        double beginnerFactor = 1.0;
        if (beginnerGainMultiplier > 1.0 && beginnerGainThreshold > 0.0) {
            beginnerFactor += (beginnerGainMultiplier - 1.0)
                    * Math.clamp(1.0 - current / beginnerGainThreshold, 0.0, 1.0);
        }

        return baseGain * capFactor * trainingIntensityFactor * beginnerFactor;
    }

}
