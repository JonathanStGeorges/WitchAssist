package dev.witchassist.automation;

public final class NavigationPlanner {
    public NavigationBounds boundsForPosition(
            double x,
            double y,
            double z,
            NavigationProfile profile,
            double horizontalPadding,
            double verticalPadding,
            WorkContext workContext
    ) {
        workContext.consumeStep();
        double halfWidth = profile.width() / 2.0 + horizontalPadding;
        return new NavigationBounds(
                x - halfWidth,
                y,
                z - halfWidth,
                x + halfWidth,
                y + profile.height() + verticalPadding,
                z + halfWidth
        );
    }
}
