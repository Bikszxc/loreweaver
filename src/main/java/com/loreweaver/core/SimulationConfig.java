package com.loreweaver.core;

import java.util.Random;

/**
 * Configuration parameters for the simulation engine.
 */
public class SimulationConfig {

    private int parallelism;
    private int parallelThreshold;
    private double relationshipDecayRate;
    private int totalTicks;
    private boolean enableChronicle;
    private boolean enableAnalytics;
    private long seed;
    private Random sharedRandom;

    /** Default configuration. */
    public SimulationConfig() {
        this.parallelism = Runtime.getRuntime().availableProcessors();
        this.parallelThreshold = 50;
        this.relationshipDecayRate = 0.01;
        this.totalTicks = 100;
        this.enableChronicle = true;
        this.enableAnalytics = true;
        this.seed = -1; // -1 means unseeded (random)
    }

    // --- Builder-style setters ---
    public SimulationConfig parallelism(int p) { this.parallelism = p; return this; }
    public SimulationConfig parallelThreshold(int t) { this.parallelThreshold = t; return this; }
    public SimulationConfig relationshipDecayRate(double r) { this.relationshipDecayRate = r; return this; }
    public SimulationConfig totalTicks(int t) { this.totalTicks = t; return this; }
    public SimulationConfig enableChronicle(boolean b) { this.enableChronicle = b; return this; }
    public SimulationConfig enableAnalytics(boolean b) { this.enableAnalytics = b; return this; }
    public SimulationConfig seed(long s) { this.seed = s; return this; }

    /**
     * Returns the shared Random instance for reproducible simulations.
     * Lazily initialized. If seed == -1, uses a non-deterministic seed.
     *
     * @return the shared Random
     */
    public Random getSharedRandom() {
        if (sharedRandom == null) {
            if (seed >= 0) {
                sharedRandom = new Random(seed);
            } else {
                sharedRandom = new Random();
                seed = sharedRandom.nextLong(); // record the actual seed for logging
            }
        }
        return sharedRandom;
    }

    // --- Getters ---
    public int getParallelism() { return parallelism; }
    public int getParallelThreshold() { return parallelThreshold; }
    public double getRelationshipDecayRate() { return relationshipDecayRate; }
    public int getTotalTicks() { return totalTicks; }
    public boolean isChronicleEnabled() { return enableChronicle; }
    public boolean isAnalyticsEnabled() { return enableAnalytics; }
    public long getSeed() { return seed; }
}
