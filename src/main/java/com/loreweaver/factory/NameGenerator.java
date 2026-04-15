package com.loreweaver.factory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Markov-chain-based name generator supporting 6 culture types.
 */
public class NameGenerator {

    public enum Culture {
        NORSE, ELVISH, ORCISH, EASTERN, CYBERPUNK, COMMON
    }

    private static final Map<Culture, String[]> SYLLABLE_SETS = new HashMap<>();
    private static final Random RNG = new Random();

    static {
        SYLLABLE_SETS.put(Culture.NORSE, new String[]{
                "Thor", "Rag", "Val", "Nor", "Hel", "Skald", "Ulf", "Sig", "Brun",
                "heim", "gar", "mund", "grim", "den", "rik", "var", "kir", "nal"
        });
        SYLLABLE_SETS.put(Culture.ELVISH, new String[]{
                "Aer", "Eal", "Thal", "Lor", "Fae", "Syl", "Cel", "Ari", "Elu",
                "wen", "dil", "iel", "oth", "riel", "ael", "wen", "mir", "nar"
        });
        SYLLABLE_SETS.put(Culture.ORCISH, new String[]{
                "Grak", "Zug", "Mog", "Gor", "Drak", "Krug", "Bor", "Thok", "Skar",
                "ash", "gor", "uk", "gul", "nok", "rak", "zar", "mak", "uth"
        });
        SYLLABLE_SETS.put(Culture.EASTERN, new String[]{
                "Shen", "Kai", "Ryu", "Mei", "Zhu", "Wei", "Jin", "Tao", "Lei",
                "long", "xin", "hua", "ming", "feng", "yun", "shan", "zhi", "hai"
        });
        SYLLABLE_SETS.put(Culture.CYBERPUNK, new String[]{
                "Neo", "Syn", "Tek", "Flux", "Nex", "Kry", "Pho", "Zyx", "Vex",
                "tron", "dyne", "core", "link", "net", "byte", "hex", "ward", "nova"
        });
        SYLLABLE_SETS.put(Culture.COMMON, new String[]{
                "Al", "Ber", "Cal", "Dan", "Ed", "Fred", "Gil", "Hal", "Ivan",
                "ton", "son", "wick", "ley", "ford", "wood", "stone", "field", "ham"
        });
    }

    /** Generates a character name for the given culture. */
    public static String generateName(Culture culture) {
        String[] syllables = SYLLABLE_SETS.getOrDefault(culture, SYLLABLE_SETS.get(Culture.COMMON));
        int half = syllables.length / 2;
        String prefix = syllables[RNG.nextInt(half)];
        String suffix = syllables[half + RNG.nextInt(syllables.length - half)];
        return prefix + suffix;
    }

    /** Generates a settlement name. */
    public static String generateSettlementName(Culture culture) {
        return generateName(culture) + (RNG.nextBoolean() ? " Keep" : " Hall");
    }

    /** Generates an artifact name. */
    public static String generateArtifactName(Culture culture) {
        String[] epithets = {"the Fallen", "of Shadows", "of Dawn", "the Eternal", "of Wrath"};
        return generateName(culture) + " " + epithets[RNG.nextInt(epithets.length)];
    }

    /** Generates a dynasty epithet. */
    public static String generateEpithet() {
        String[] epithets = {"the Bold", "the Wise", "the Terrible", "the Fair",
                "Ironhand", "Bloodraven", "Stormbringer", "the Cunning", "the Betrayer"};
        return epithets[RNG.nextInt(epithets.length)];
    }
}
