package com.zerox.client.bypass;

public enum AntiCheatMode {
    VANILLA("Vanilla", "Standard unadjusted client behavior"),
    GRIM("Grim", "Simulation & packet order safe adjustments"),
    MATRIX("Matrix", "Conservative movement & velocity pacing"),
    VULCAN("Vulcan", "Strict timer & horizontal/vertical bounds"),
    POLAR("Polar", "Subtle cadence & look smoothing");

    private final String label;
    private final String summary;

    AntiCheatMode(String label, String summary) {
        this.label = label;
        this.summary = summary;
    }

    public String getLabel() {
        return label;
    }

    public String getSummary() {
        return summary;
    }
}
