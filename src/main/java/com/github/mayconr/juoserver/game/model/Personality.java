package com.github.mayconr.juoserver.game.model;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Personality traits of an NPC, each from {@code 0.0} to {@code 1.0}. Every trait is optional: an
 * omitted or null trait takes {@link #NEUTRAL}, and a value outside the range is rejected.
 */
public record Personality(Double courage, Double aggression, Double greed, Double honesty, Double compassion,
                          Double sociability, Double trust, Double curiosity, Double loyalty, Double discipline) {

    public static final double NEUTRAL = 0.5;
    public static final double MIN = 0.0;
    public static final double MAX = 1.0;

    /** Personality with every trait at {@link #NEUTRAL}. */
    public static final Personality DEFAULT = new Personality(null, null, null, null, null,
            null, null, null, null, null);

    public Personality {
        courage = trait("courage", courage);
        aggression = trait("aggression", aggression);
        greed = trait("greed", greed);
        honesty = trait("honesty", honesty);
        compassion = trait("compassion", compassion);
        sociability = trait("sociability", sociability);
        trust = trait("trust", trust);
        curiosity = trait("curiosity", curiosity);
        loyalty = trait("loyalty", loyalty);
        discipline = trait("discipline", discipline);
    }

    /** Returns the personality, or {@link #DEFAULT} when none was given. */
    public static Personality orDefault(Personality personality) {
        return personality == null ? DEFAULT : personality;
    }

    /** Generates a personality by drawing each trait independently. */
    public static Personality random() {
        var random = ThreadLocalRandom.current();
        return new Personality(
                random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble(),
                random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble(),
                random.nextDouble(), random.nextDouble()
        );
    }

    private static Double trait(String name, Double value) {
        if (value == null) {
            return NEUTRAL;
        }
        if (value.isNaN() || value < MIN || value > MAX) {
            throw new IllegalArgumentException("Personality trait '" + name + "' must be between "
                    + MIN + " and " + MAX + ": " + value);
        }
        return value;
    }
}
