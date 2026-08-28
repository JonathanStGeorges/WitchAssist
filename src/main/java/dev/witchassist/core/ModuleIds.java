package dev.witchassist.core;

final class ModuleIds {
    private ModuleIds() {
    }

    static String ownerId(ModuleCategory category, String name) {
        return "owner." + category.name().toLowerCase() + "." + slug(name);
    }

    static String testId(ModuleCategory category, String name) {
        return "inventory." + category.name().toLowerCase() + "." + slug(name);
    }

    static String slug(String text) {
        return requireText(text, "text")
                .toLowerCase()
                .replace("&", " and ")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
    }

    static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }
}
