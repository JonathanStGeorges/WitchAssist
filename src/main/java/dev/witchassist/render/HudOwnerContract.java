package dev.witchassist.render;

public record HudOwnerContract(String ownerId, HudOverlayAnchor anchor, HudVisibility visibility, int maxTargetsPerFrame) {
    public HudOwnerContract {
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException("HUD owner id must not be blank");
        }
        if (anchor == null) {
            throw new IllegalArgumentException("HUD overlay anchor must not be null");
        }
        if (visibility == null) {
            throw new IllegalArgumentException("HUD visibility must not be null");
        }
        if (maxTargetsPerFrame <= 0) {
            throw new IllegalArgumentException("HUD target budget must be positive");
        }
    }
}
