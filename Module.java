package com.zerox.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    public enum SettingType {
        BOOLEAN,
        NUMBER,
        MODE
    }

    public static class ModuleSetting {
        private final String name;
        private final SettingType type;
        private boolean boolValue;
        private double numValue;
        private final double minValue;
        private final double maxValue;
        private final double stepValue;
        private final List<String> modes;
        private int modeIndex;

        private ModuleSetting(
                String name,
                SettingType type,
                boolean boolValue,
                double numValue,
                double minValue,
                double maxValue,
                double stepValue,
                List<String> modes,
                int modeIndex
        ) {
            this.name = name;
            this.type = type;
            this.boolValue = boolValue;
            this.numValue = numValue;
            this.minValue = minValue;
            this.maxValue = maxValue;
            this.stepValue = stepValue;
            this.modes = modes;
            this.modeIndex = modeIndex;
        }

        public static ModuleSetting bool(String name, boolean defaultValue) {
            return new ModuleSetting(name, SettingType.BOOLEAN, defaultValue, 0.0, 0.0, 0.0, 0.0, Collections.emptyList(), 0);
        }

        public static ModuleSetting number(String name, double defaultValue, double minValue, double maxValue, double stepValue) {
            double clamped = Math.max(minValue, Math.min(maxValue, defaultValue));
            return new ModuleSetting(name, SettingType.NUMBER, false, clamped, minValue, maxValue, stepValue, Collections.emptyList(), 0);
        }

        public static ModuleSetting mode(String name, String... options) {
            List<String> list = new ArrayList<>();
            if (options != null) {
                for (String opt : options) {
                    if (opt != null && !opt.isEmpty()) {
                        list.add(opt);
                    }
                }
            }
            if (list.isEmpty()) {
                list.add("Default");
            }
            return new ModuleSetting(name, SettingType.MODE, false, 0.0, 0.0, 0.0, 0.0, list, 0);
        }

        public String getName() {
            return name;
        }

        public SettingType getType() {
            return type;
        }

        public boolean isEnabled() {
            return boolValue;
        }

        public void setBoolValue(boolean boolValue) {
            this.boolValue = boolValue;
        }

        public void toggleBool() {
            this.boolValue = !this.boolValue;
        }

        public double getNumberValue() {
            return numValue;
        }

        public void setNumberValue(double val) {
            double clamped = Math.max(minValue, Math.min(maxValue, val));
            if (stepValue > 0.0) {
                double steps = Math.round((clamped - minValue) / stepValue);
                clamped = minValue + steps * stepValue;
                clamped = Math.max(minValue, Math.min(maxValue, clamped));
            }
            this.numValue = clamped;
        }

        public void stepNumber(int direction) {
            double delta = (stepValue > 0.0 ? stepValue : (maxValue - minValue) / 10.0) * direction;
            setNumberValue(this.numValue + delta);
        }

        public double getMinValue() {
            return minValue;
        }

        public double getMaxValue() {
            return maxValue;
        }

        public String getModeValue() {
            return modes.get(modeIndex);
        }

        public List<String> getModes() {
            return Collections.unmodifiableList(modes);
        }

        public void cycleMode() {
            if (!modes.isEmpty()) {
                this.modeIndex = (this.modeIndex + 1) % modes.size();
            }
        }
        public void setModeByName(String modeName) {
            if (modeName == null || modes.isEmpty()) {
                return;
            }
            for (int i = 0; i < modes.size(); i++) {
                if (modes.get(i).equalsIgnoreCase(modeName)) {
                    this.modeIndex = i;
                    return;
                }
            }
        }


        public String formatCompact() {
            return switch (type) {
                case BOOLEAN -> boolValue ? "ON" : "OFF";
                case NUMBER -> (Math.abs(numValue - Math.round(numValue)) < 0.001)
                        ? String.valueOf(Math.round(numValue))
                        : String.format(java.util.Locale.ROOT, "%.2f", numValue);
                case MODE -> getModeValue();
            };
        }
    }

    private final String name;
    private final String description;
    private final Category category;
    private final List<ModuleSetting> settings = new ArrayList<>();
    private boolean enabled;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = false;
    }

    protected void addSetting(ModuleSetting setting) {
        if (setting != null) {
            settings.add(setting);
        }
    }

    public List<ModuleSetting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public void toggle() {
        setEnabled(!this.enabled);
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    public void onTick() {
    }
}
