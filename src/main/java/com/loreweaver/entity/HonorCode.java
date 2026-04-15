package com.loreweaver.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tracks an entity's personal vows and their broken/kept status.
 *
 * <p>Vows are formed through gameplay events and faction membership. Breaking vows
 * affects reputation (honor loss) and may trigger strategy changes.</p>
 */
public class HonorCode {

    /**
     * A personal vow with fulfillment tracking.
     */
    public record Vow(String vowId, String description, VowStatus status, long createdTick) {}

    /** Status of a vow. */
    public enum VowStatus {
        ACTIVE, KEPT, BROKEN
    }

    private final List<Vow> vows;

    /** Constructs an empty HonorCode. */
    public HonorCode() {
        this.vows = new ArrayList<>();
    }

    /** Adds a new vow. */
    public void addVow(String vowId, String description, long tick) {
        vows.add(new Vow(vowId, description, VowStatus.ACTIVE, tick));
    }

    /** Marks a vow as kept. */
    public void keepVow(String vowId) {
        updateVowStatus(vowId, VowStatus.KEPT);
    }

    /** Marks a vow as broken. */
    public void breakVow(String vowId) {
        updateVowStatus(vowId, VowStatus.BROKEN);
    }

    private void updateVowStatus(String vowId, VowStatus status) {
        for (int i = 0; i < vows.size(); i++) {
            Vow v = vows.get(i);
            if (v.vowId().equals(vowId) && v.status() == VowStatus.ACTIVE) {
                vows.set(i, new Vow(v.vowId(), v.description(), status, v.createdTick()));
                return;
            }
        }
    }

    /** Returns count of broken vows. */
    public long getBrokenCount() {
        return vows.stream().filter(v -> v.status() == VowStatus.BROKEN).count();
    }

    /** Returns count of kept vows. */
    public long getKeptCount() {
        return vows.stream().filter(v -> v.status() == VowStatus.KEPT).count();
    }

    /** Returns the honor ratio (kept / total resolved). */
    public double getHonorRatio() {
        long resolved = getKeptCount() + getBrokenCount();
        return resolved == 0 ? 1.0 : (double) getKeptCount() / resolved;
    }

    /** Returns an unmodifiable list of all vows. */
    public List<Vow> getVows() { return Collections.unmodifiableList(vows); }
}
