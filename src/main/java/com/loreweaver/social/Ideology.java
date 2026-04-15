package com.loreweaver.social;

/**
 * Represents an ideology with 5 axes. Compatible with BeliefSystem.
 *
 * <p>Axes: authority vs liberty, collectivism vs individualism,
 * tradition vs progress, faith vs reason, militarism vs pacifism.
 * Each axis ranges from -1.0 to 1.0.</p>
 */
public class Ideology {

    private double authorityLiberty;      // -1 = anarchy, +1 = totalitarian
    private double collectivismIndivid;   // -1 = individualist, +1 = collectivist
    private double traditionProgress;     // -1 = traditionalist, +1 = progressive
    private double faithReason;           // -1 = rationalist, +1 = zealot
    private double militarismPacifism;    // -1 = pacifist, +1 = militarist

    public Ideology(double authority, double collectivism,
                     double tradition, double faith, double militarism) {
        this.authorityLiberty = clamp(authority);
        this.collectivismIndivid = clamp(collectivism);
        this.traditionProgress = clamp(tradition);
        this.faithReason = clamp(faith);
        this.militarismPacifism = clamp(militarism);
    }

    /** Default neutral ideology. */
    public Ideology() {
        this(0, 0, 0, 0, 0);
    }

    /**
     * Computes compatibility with another ideology.
     *
     * @return a score from 0.0 (opposite) to 1.0 (identical)
     */
    public double computeCompatibility(Ideology other) {
        double diff = Math.abs(this.authorityLiberty - other.authorityLiberty)
                + Math.abs(this.collectivismIndivid - other.collectivismIndivid)
                + Math.abs(this.traditionProgress - other.traditionProgress)
                + Math.abs(this.faithReason - other.faithReason)
                + Math.abs(this.militarismPacifism - other.militarismPacifism);
        return Math.max(0.0, 1.0 - (diff / 10.0));
    }

    /** Applies drift toward another ideology. */
    public void drift(Ideology influence, double rate) {
        authorityLiberty = clamp(authorityLiberty + (influence.authorityLiberty - authorityLiberty) * rate);
        collectivismIndivid = clamp(collectivismIndivid + (influence.collectivismIndivid - collectivismIndivid) * rate);
        traditionProgress = clamp(traditionProgress + (influence.traditionProgress - traditionProgress) * rate);
        faithReason = clamp(faithReason + (influence.faithReason - faithReason) * rate);
        militarismPacifism = clamp(militarismPacifism + (influence.militarismPacifism - militarismPacifism) * rate);
    }

    /** Returns an ideological label based on the dominant axis. */
    public String getLabel() {
        record Axis(String name, double value) {}
        Axis[] axes = {
                new Axis("Authoritarian", authorityLiberty),
                new Axis("Collectivist", collectivismIndivid),
                new Axis("Traditionalist", -traditionProgress),
                new Axis("Zealot", faithReason),
                new Axis("Militarist", militarismPacifism)
        };
        Axis dominant = axes[0];
        for (Axis a : axes) {
            if (Math.abs(a.value) > Math.abs(dominant.value)) dominant = a;
        }
        return dominant.value > 0 ? dominant.name : "Moderate";
    }

    private double clamp(double v) { return Math.max(-1.0, Math.min(1.0, v)); }

    // --- Getters ---
    public double getAuthorityLiberty() { return authorityLiberty; }
    public double getCollectivismIndivid() { return collectivismIndivid; }
    public double getTraditionProgress() { return traditionProgress; }
    public double getFaithReason() { return faithReason; }
    public double getMilitarismPacifism() { return militarismPacifism; }
}
