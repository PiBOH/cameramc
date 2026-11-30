package net.mehvahdjukaar.vista.platform.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.mehvahdjukaar.vista.platform.VistaPlatform;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A small JSON-backed config, written by hand so the mod needs nothing beyond
 * Fabric Loader. Values are cached in memory and written back as soon as one
 * changes; the file lives in {@code config/<mod_id>-<name>.json}.
 *
 * <p>Paths are flat and dotted ({@code "television.max_connected_size"}). Only
 * the sections the old config builder used to nest are kept, so existing
 * familiar names survive the move.
 */
public final class VistaConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<VistaConfig> ALL = new ArrayList<>();

    private final Path path;
    private final Map<String, Setting<?>> settings = new LinkedHashMap<>();
    private JsonObject stored = new JsonObject();
    private Runnable onChange = () -> {
    };
    private boolean loading;

    private VistaConfig(Path path) {
        this.path = path;
    }

    public static VistaConfig create(String modId, String name) {
        VistaConfig config = new VistaConfig(VistaPlatform.getConfigPath().resolve(modId + "-" + name + ".json"));
        ALL.add(config);
        return config;
    }

    /** Loads every declared config once all settings have been defined. */
    public static void forceLoadAll() {
        for (VistaConfig config : ALL) {
            config.load();
        }
    }

    public VistaConfig onChange(Runnable onChange) {
        this.onChange = onChange;
        return this;
    }

    // ---------------------------------------------------------------- setters

    public BoolSetting bool(String path, boolean def) {
        return add(new BoolSetting(path, def));
    }

    public IntSetting integer(String path, int def, int min, int max) {
        return add(new IntSetting(path, def, min, max));
    }

    public DoubleSetting number(String path, double def, double min, double max) {
        return add(new DoubleSetting(path, def, min, max));
    }

    public FloatSetting decimal(String path, float def, float min, float max) {
        return add(new FloatSetting(path, def, min, max));
    }

    public <E extends Enum<E>> EnumSetting<E> enumValue(String path, Class<E> type, E def) {
        return add(new EnumSetting<>(path, type, def));
    }

    public StringListSetting stringList(String path, List<String> def) {
        return add(new StringListSetting(path, def));
    }

    private <S extends Setting<?>> S add(S setting) {
        if (settings.putIfAbsent(setting.path(), setting) != null) {
            throw new IllegalStateException("Duplicate config key: " + setting.path());
        }
        return setting;
    }

    public void load() {
        loading = true;
        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonElement element = JsonParser.parseReader(reader);
                if (element != null && element.isJsonObject()) {
                    stored = element.getAsJsonObject();
                }
            } catch (IOException | RuntimeException e) {
                // a broken file must not stop the game: defaults win and the file is rewritten
                stored = new JsonObject();
            }
        }
        for (Setting<?> setting : settings.values()) {
            setting.read(stored);
        }
        loading = false;
        save();
    }

    public void save() {
        if (loading) return;
        JsonObject out = new JsonObject();
        for (Setting<?> setting : settings.values()) {
            out.add(setting.path(), setting.toJson());
        }
        stored = out;
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(out, writer);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write config " + path, e);
        }
    }

    void changed(Setting<?> setting) {
        if (loading) return;
        save();
        onChange.run();
    }

    // --------------------------------------------------------------- settings

    public abstract static class Setting<T> implements java.util.function.Supplier<T> {
        private final String path;
        private final T defaultValue;
        private T value;

        protected Setting(String path, T defaultValue) {
            this.path = path;
            this.defaultValue = defaultValue;
            this.value = defaultValue;
        }

        public String path() {
            return path;
        }

        @Override
        public T get() {
            return value;
        }

        public T defaultValue() {
            return defaultValue;
        }

        public void set(T value) {
            if (!this.value.equals(value)) {
                this.value = value;
                owningConfig(this).changed(this);
            }
        }

        public void reset() {
            set(defaultValue);
        }

        abstract JsonElement toJson();

        abstract void read(JsonObject root);
    }

    private static VistaConfig owningConfig(Setting<?> setting) {
        for (VistaConfig config : ALL) {
            if (config.settings.containsValue(setting)) return config;
        }
        throw new IllegalStateException("Setting not attached to a config: " + setting.path());
    }

    public static final class BoolSetting extends Setting<Boolean> {
        BoolSetting(String path, boolean def) {
            super(path, def);
        }

        @Override
        JsonElement toJson() {
            return new com.google.gson.JsonPrimitive(get());
        }

        @Override
        void read(JsonObject root) {
            if (root.has(path()) && root.get(path()).isJsonPrimitive()) {
                setQuietly(root.get(path()).getAsBoolean());
            }
        }

        private void setQuietly(boolean v) {
            if (!v == get()) {
                super.set(v);
            }
        }
    }

    public static final class IntSetting extends Setting<Integer> {
        private final int min;
        private final int max;

        IntSetting(String path, int def, int min, int max) {
            super(path, clamp(def, min, max));
            this.min = min;
            this.max = max;
        }

        public int min() {
            return min;
        }

        public int max() {
            return max;
        }

        @Override
        public void set(Integer value) {
            super.set(clamp(value, min, max));
        }

        @Override
        JsonElement toJson() {
            return new com.google.gson.JsonPrimitive(get());
        }

        @Override
        void read(JsonObject root) {
            if (root.has(path()) && root.get(path()).isJsonPrimitive()) {
                super.set(clamp(root.get(path()).getAsInt(), min, max));
            }
        }
    }

    public static final class DoubleSetting extends Setting<Double> {
        private final double min;
        private final double max;

        DoubleSetting(String path, double def, double min, double max) {
            super(path, clamp(def, min, max));
            this.min = min;
            this.max = max;
        }

        @Override
        public void set(Double value) {
            super.set(clamp(value, min, max));
        }

        @Override
        JsonElement toJson() {
            return new com.google.gson.JsonPrimitive(get());
        }

        @Override
        void read(JsonObject root) {
            if (root.has(path()) && root.get(path()).isJsonPrimitive()) {
                super.set(clamp(root.get(path()).getAsDouble(), min, max));
            }
        }
    }

    public static final class FloatSetting extends Setting<Float> {
        private final float min;
        private final float max;

        FloatSetting(String path, float def, float min, float max) {
            super(path, clamp(def, min, max));
            this.min = min;
            this.max = max;
        }

        @Override
        public void set(Float value) {
            super.set(clamp(value, min, max));
        }

        @Override
        JsonElement toJson() {
            return new com.google.gson.JsonPrimitive(get());
        }

        @Override
        void read(JsonObject root) {
            if (root.has(path()) && root.get(path()).isJsonPrimitive()) {
                super.set(clamp(root.get(path()).getAsFloat(), min, max));
            }
        }
    }

    public static final class EnumSetting<E extends Enum<E>> extends Setting<E> {
        private final Class<E> type;

        EnumSetting(String path, Class<E> type, E def) {
            super(path, def);
            this.type = type;
        }

        public List<E> values() {
            return List.of(type.getEnumConstants());
        }

        @Override
        JsonElement toJson() {
            return new com.google.gson.JsonPrimitive(get().name());
        }

        @Override
        void read(JsonObject root) {
            if (root.has(path()) && root.get(path()).isJsonPrimitive()) {
                String name = root.get(path()).getAsString().toUpperCase(Locale.ROOT);
                for (E candidate : type.getEnumConstants()) {
                    if (candidate.name().equals(name)) {
                        super.set(candidate);
                        return;
                    }
                }
            }
        }
    }

    public static final class StringListSetting extends Setting<List<String>> {
        StringListSetting(String path, List<String> def) {
            super(path, List.copyOf(def));
        }

        @Override
        public void set(List<String> value) {
            super.set(List.copyOf(value));
        }

        @Override
        JsonElement toJson() {
            com.google.gson.JsonArray array = new com.google.gson.JsonArray();
            get().forEach(array::add);
            return array;
        }

        @Override
        void read(JsonObject root) {
            if (root.has(path()) && root.get(path()).isJsonArray()) {
                List<String> values = new ArrayList<>();
                for (JsonElement element : root.getAsJsonArray(path())) {
                    values.add(element.getAsString());
                }
                super.set(List.copyOf(values));
            }
        }
    }

    // ----------------------------------------------------------------- helpers

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Convenience for a setting that is only present when another mod is installed. */
    public static <T> Setting<T> constant(String path, T value) {
        return new Setting<>(path, value) {
            @Override
            JsonElement toJson() {
                return com.google.gson.JsonNull.INSTANCE;
            }

            @Override
            void read(JsonObject root) {
            }
        };
    }

    @Nullable
    public Path file() {
        return path;
    }
}
