package dev.witchassist.automation;

public record NavigationBounds(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    public double width() {
        return maxX - minX;
    }

    public double height() {
        return maxY - minY;
    }
}
