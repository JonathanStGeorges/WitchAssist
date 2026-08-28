package dev.witchassist.automation;

public record RecipeIngredient(String itemId, int quantity) {
    public RecipeIngredient {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
    }
}
