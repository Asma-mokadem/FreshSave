package com.freshsave.app.util;

public class CategoryUtils {

    public static final String[] VALUES = {
            "DAIRY", "MEAT_FISH", "VEGETABLES_FRUITS", "COOKED_MEALS", "BEVERAGES", "OTHER"
    };

    public static final String[] LABELS = {
            "Produits laitiers", "Viandes et poissons", "Fruits et legumes",
            "Plats cuisines", "Boissons", "Autres"
    };

    private CategoryUtils() {
    }

    public static String labelOf(String value) {
        for (int i = 0; i < VALUES.length; i++) {
            if (VALUES[i].equals(value)) {
                return LABELS[i];
            }
        }
        return value;
    }
}
