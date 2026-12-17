package com.zerox.client.config;

import com.zerox.client.ZeroXClient;
import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.bypass.AntiCheatMode;
import com.zerox.client.module.Module;
import com.zerox.client.module.Module.ModuleSetting;
import com.zerox.client.module.ModuleManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConfigManager {
    private static final String DEFAULT_CONFIG = "default";
    private static final Pattern ENTRY_PATTERN = Pattern.compile(
            ""name"\s*:\s*"([^"]+)"\s*,\s*"enabled"\s*:\s*(true|false)\s*,\s*"settings"\s*:\s*\{([^}]*)\}"
    );
    private static final Pattern SETTING_KV_PATTERN = Pattern.compile(
            ""([^"]+)"\s*:\s*"([^"]*)""
    );
    private static final Pattern AC_PATTERN = Pattern.compile(
            ""antiCheat"\s*:\s*"([^"]+)""
    );

    private final Path configDir;
    private final ModuleManager moduleManager;
    private final AntiCheatBypassManager bypassManager;
    private String activeConfigName = DEFAULT_CONFIG;

    public ConfigManager(Path gameDir, ModuleManager moduleManager, AntiCheatBypassManager bypassManager) {
        Path base = gameDir != null ? gameDir : Path.of(".");
        this.configDir = base.resolve("config").resolve(ZeroXClient.MOD_ID);
        this.moduleManager = moduleManager;
        this.bypassManager = bypassManager;
        ensureDirectory();
        if (!exists(DEFAULT_CONFIG)) {
            save(DEFAULT_CONFIG);
        }
    }

    private void ensureDirectory() {
        try {
            Files.createDirectories(configDir);
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to create config directory {}", configDir, e);
        }
    }

    public Path getConfigDir() {
        return configDir;
    }

    public String getActiveConfigName() {
        return activeConfigName;
    }

    public Path resolveConfigPath(String configName) {
        String sanitized = sanitizeName(configName);
        return configDir.resolve(sanitized + ".json");
    }

    public boolean exists(String configName) {
        return Files.isRegularFile(resolveConfigPath(configName));
    }

    public List<String> listConfigs() {
        ensureDirectory();
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(configDir)) {
            return names;
        }
        try (var stream = Files.list(configDir)) {
            stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .sorted(String::compareToIgnoreCase)
                    .forEach(names::add);
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to list configs in {}", configDir, e);
        }
        return Collections.unmodifiableList(names);
    }

    public boolean save(String configName) {
        if (moduleManager == null) {
            return false;
        }
        ensureDirectory();
        String sanitized = sanitizeName(configName);
        Path target = resolveConfigPath(sanitized);

        String acMode = bypassManager != null ? bypassManager.getActiveMode().name() : AntiCheatMode.GRIM.name();
        StringBuilder sb = new StringBuilder();
        sb.append("{
");
        sb.append("  "mod": "").append(ZeroXClient.MOD_ID).append("",
");
        sb.append("  "version": 1,
");
        sb.append("  "antiCheat": "").append(escapeJson(acMode)).append("",
");
        sb.append("  "modules": [
");

        List<Module> modules = moduleManager.getModules();
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            sb.append("    {
");
            sb.append("      "name": "").append(escapeJson(module.getName())).append("",
");
            sb.append("      "enabled": ").append(module.isEnabled()).append(",
");
            sb.append("      "settings": {");

            List<ModuleSetting> settings = module.getSettings();
            if (!settings.isEmpty()) {
                sb.append("
");
                for (int s = 0; s < settings.size(); s++) {
                    ModuleSetting setting = settings.get(s);
                    String serializedValue = serializeSettingValue(setting);
                    sb.append("        "").append(escapeJson(setting.getName())).append("": "")
                            .append(escapeJson(serializedValue)).append(""");
                    if (s < settings.size() - 1) {
                        sb.append(",");
                    }
                    sb.append("
");
                }
                sb.append("      ");
            }
            sb.append("}
");
            sb.append("    }");
            if (i < modules.size() - 1) {
                sb.append(",");
            }
            sb.append("
");
        }

        sb.append("  ]
");
        sb.append("}
");

        try {
            Files.writeString(target, sb.toString(), StandardCharsets.UTF_8);
            this.activeConfigName = sanitized;
            return true;
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to save config {}", target, e);
            return false;
        }
    }

    public boolean load(String configName) {
        if (moduleManager == null) {
            return false;
        }
        String sanitized = sanitizeName(configName);
        Path source = resolveConfigPath(sanitized);
        if (!Files.isRegularFile(source)) {
            return false;
        }

        try {
            String content = Files.readString(source, StandardCharsets.UTF_8);

            Matcher acMatcher = AC_PATTERN.matcher(content);
            if (acMatcher.find() && bypassManager != null) {
                try {
                    AntiCheatMode parsedMode = AntiCheatMode.valueOf(acMatcher.group(1).trim().toUpperCase(Locale.ROOT));
                    bypassManager.setActiveMode(parsedMode);
                } catch (IllegalArgumentException ignored) {
                }
            }

            Matcher matcher = ENTRY_PATTERN.matcher(content);
            while (matcher.find()) {
                String modName = unescapeJson(matcher.group(1));
                boolean enabled = Boolean.parseBoolean(matcher.group(2));
                String settingsBlock = matcher.group(3);

                Module module = findModuleByName(modName);
                if (module == null) {
                    continue;
                }

                applySettingsBlock(module, settingsBlock);
                module.setEnabled(enabled);
            }

            this.activeConfigName = sanitized;
            return true;
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to load config {}", source, e);
            return false;
        }
    }

    public boolean delete(String configName) {
        String sanitized = sanitizeName(configName);
        if (DEFAULT_CONFIG.equalsIgnoreCase(sanitized)) {
            return false;
        }
        Path target = resolveConfigPath(sanitized);
        try {
            boolean deleted = Files.deleteIfExists(target);
            if (deleted && sanitized.equals(this.activeConfigName)) {
                this.activeConfigName = DEFAULT_CONFIG;
            }
            return deleted;
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to delete config {}", target, e);
            return false;
        }
    }

    private Module findModuleByName(String name) {
        for (Module module : moduleManager.getModules()) {
            if (module.getName().equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }

    private void applySettingsBlock(Module module, String block) {
        if (block == null || block.isBlank()) {
            return;
        }
        Matcher kv = SETTING_KV_PATTERN.matcher(block);
        while (kv.find()) {
            String key = unescapeJson(kv.group(1));
            String rawVal = unescapeJson(kv.group(2));
            for (ModuleSetting setting : module.getSettings()) {
                if (setting.getName().equalsIgnoreCase(key)) {
                    applySettingValue(setting, rawVal);
                    break;
                }
            }
        }
    }

    private void applySettingValue(ModuleSetting setting, String rawVal) {
        switch (setting.getType()) {
            case BOOLEAN -> setting.setBoolValue(Boolean.parseBoolean(rawVal));
            case NUMBER -> {
                try {
                    setting.setNumberValue(Double.parseDouble(rawVal));
                } catch (NumberFormatException ignored) {
                }
            }
            case MODE -> setting.setModeByName(rawVal);
        }
    }

    private String serializeSettingValue(ModuleSetting setting) {
        return switch (setting.getType()) {
            case BOOLEAN -> Boolean.toString(setting.isEnabled());
            case NUMBER -> Double.toString(setting.getNumberValue());
            case MODE -> setting.getModeValue();
        };
    }

    private String sanitizeName(String input) {
        if (input == null || input.isBlank()) {
            return DEFAULT_CONFIG;
        }
        String cleaned = input.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        return cleaned.isEmpty() ? DEFAULT_CONFIG : cleaned;
    }

    private String escapeJson(String s) {
        return s.replace("\", "\\").replace(""", "\"");
    }

    private String unescapeJson(String s) {
        return s.replace("\"", """).replace("\\", "\");
    }
}
