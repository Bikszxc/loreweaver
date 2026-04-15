package com.loreweaver.decorator;

/**
 * Metadata about a trait, used for Chronicle annotation and display.
 *
 * @param traitId     the unique trait identifier
 * @param name        human-readable trait name
 * @param description description for the Chronicle
 * @param category    the trait category (PHYSICAL, PSYCHOLOGICAL, MAGICAL, SOCIAL, CURSED)
 */
public record TraitMetadata(
        String traitId,
        String name,
        String description,
        String category
) {}
