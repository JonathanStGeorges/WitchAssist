package dev.witchassist.automation;

import java.util.List;

public record ProcessingPlan(List<ProcessingJobPlan> jobPlans, int requiredFuelUnits, int requiredFuelTicks) {
    public ProcessingPlan {
        jobPlans = List.copyOf(jobPlans);
    }
}
