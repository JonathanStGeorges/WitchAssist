package dev.witchassist.automation;

public record ProcessingJobPlan(
        String recipeId,
        int desiredJobs,
        int readyJobs,
        int delayedJobs,
        int plannedOutputUnits
) {
}
