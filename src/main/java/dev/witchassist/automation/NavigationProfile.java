package dev.witchassist.automation;

public record NavigationProfile(double width, double height, double stepHeight) {
    public NavigationProfile {
        if (width <= 0.0 || height <= 0.0 || stepHeight < 0.0) {
            throw new IllegalArgumentException("navigation dimensions must be positive");
        }
    }
}
