package com.example.snowsim;

import java.util.List;

public final class ShopService {
    private ShopService() {}

    public record Product(String id, String category, String label, long price) {}

    private static final List<Product> ALL = List.of(
            new Product("big_shovel", "TOOLS", "Большая лопата (3×3)", 750L),
            new Product("mega_shovel", "TOOLS", "Мега-лопата (5×5)", 12_000L),
            new Product("titan_shovel", "TOOLS", "Титан-лопата (7×7)", 95_000L),
            new Product("abyss_shovel", "TOOLS", "Бездна-лопата (9×9)", 650_000L),
            new Product("flamethrower", "TOOLS", "Ледяной огнемёт", 85_000L),
            new Product("dynamite_16", "TOOLS", "Снежный динамит ×16", 15_000L),
            new Product("bag_2500", "BACKPACKS", "Рюкзак 2 500", 1_000L),
            new Product("bag_15000", "BACKPACKS", "Рюкзак 15 000", 18_000L),
            new Product("bag_75000", "BACKPACKS", "Рюкзак 75 000", 120_000L),
            new Product("bag_350000", "BACKPACKS", "Рюкзак 350 000", 650_000L),
            new Product("bag_2000000", "BACKPACKS", "Бездонный рюкзак 2M", 2_500_000L),
            new Product("mult_1", "BACKPACKS", "Множитель +x1", 15_000L),
            new Product("harvester", "AUTOMATION", "Автосборщик", 100_000L),
            new Product("crane", "AUTOMATION", "Кран-сборщик", 450_000L),
            new Product("pet", "AUTOMATION", "Снежный питомец", 50_000L)
    );

    public static List<Product> byCategory(String category) {
        return ALL.stream().filter(p -> p.category().equalsIgnoreCase(category)).toList();
    }

    public static Product find(String id) {
        return ALL.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }

    public static long upgradePrice(String type, int currentLevel) {
        long base = switch (type) {
            case "DIG_SPEED" -> 4_000L;
            case "COOLDOWN" -> 15_000L;
            case "YIELD" -> 10_000L;
            default -> 10_000L;
        };
        return Math.round(base * Math.pow(3.6, Math.max(0, Math.min(5, currentLevel))));
    }
}
