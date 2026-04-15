package com.loreweaver.entity;

/**
 * Represents an entity's system of beliefs along several ideological axes.
 *
 * <p>Used for faction ideology alignment, compatibility calculations, and
 * religion formation events.</p>
 *
 * @see com.loreweaver.social.Ideology
 */
public class BeliefSystem {

    private double orderVsChaos;        // -1.0 (chaos) to 1.0 (order)
    private double selfVsCollective;    // -1.0 (self) to 1.0 (collective)
    private double traditionVsProgress; // -1.0 (tradition) to 1.0 (progress)
    private double materialismVsSpirituality; // -1.0 (material) to 1.0 (spiritual)

    /**
     * Constructs a new BeliefSystem.
     */
    public BeliefSystem(double orderVsChaos, double selfVsCollective,
                         double traditionVsProgress, double materialismVsSpirituality) {
        this.orderVsChaos = clamp(orderVsChaos);
        this.selfVsCollective = clamp(selfVsCollective);
        this.traditionVsProgress = clamp(traditionVsProgress);
        this.materialismVsSpirituality = clamp(materialismVsSpirituality);
    }

    /** Default neutral beliefs. */
    public BeliefSystem() {
        this(0, 0, 0, 0);
    }

    /**
     * Computes compatibility with another belief system (dot product, normalized).
     *
     * @param other the other belief system
     * @return compatibility score (-1.0 to 1.0), higher = more compatible
     */
    public double compatibility(BeliefSystem other) {
        double dot = orderVsChaos * other.orderVsChaos
                + selfVsCollective * other.selfVsCollective
                + traditionVsProgress * other.traditionVsProgress
                + materialismVsSpirituality * other.materialismVsSpirituality;
        // Normalize to [-1.0, 1.0] range (max dot product is 4.0)
        return dot / 4.0;
    }

    /**
     * Checks if this belief system is approximately equal to another.
     *
     * @param other     the other belief system
     * @param tolerance the tolerance for each axis
     * @return true if all axes are within tolerance
     */
    public boolean isApproximatelyEqual(BeliefSystem other, double tolerance) {
        return Math.abs(orderVsChaos - other.orderVsChaos) < tolerance
                && Math.abs(selfVsCollective - other.selfVsCollective) < tolerance
                && Math.abs(traditionVsProgress - other.traditionVsProgress) < tolerance
                && Math.abs(materialismVsSpirituality - other.materialismVsSpirituality) < tolerance;
    }

    /** Creates a deep copy. */
    public BeliefSystem copy() {
        return new BeliefSystem(orderVsChaos, selfVsCollective,
                traditionVsProgress, materialismVsSpirituality);
    }

    private static double clamp(double v) { return Math.max(-1.0, Math.min(1.0, v)); }

    // --- Getters & Setters ---
    public double getOrderVsChaos() { return orderVsChaos; }
    public double getSelfVsCollective() { return selfVsCollective; }
    public double getTraditionVsProgress() { return traditionVsProgress; }
    public double getMaterialismVsSpirituality() { return materialismVsSpirituality; }

    public void setOrderVsChaos(double v) { this.orderVsChaos = clamp(v); }
    public void setSelfVsCollective(double v) { this.selfVsCollective = clamp(v); }
    public void setTraditionVsProgress(double v) { this.traditionVsProgress = clamp(v); }
    public void setMaterialismVsSpirituality(double v) { this.materialismVsSpirituality = clamp(v); }
}
