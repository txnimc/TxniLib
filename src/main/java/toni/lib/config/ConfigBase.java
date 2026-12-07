package toni.lib.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * A config file described by the fields of a subclass:
 * <pre>{@code
 * public class CCommon extends ConfigBase {
 *     public final ConfigInt sleepTime = i(11500, 0, 24000, "sleep_time", "The earliest time you can go to bed.");
 *     public String getName() { return "common"; }
 * }
 * // once, when the mod starts:
 * CCommon common = ConfigBase.register(MOD_ID, ConfigType.COMMON, CCommon::new);
 * int time = common.sleepTime.get();
 * }</pre>
 * {@link #register} reads {@code config/<modid>-<type>.toml} (writing it when it is missing, incomplete or holds a
 * value that is not allowed) and calls {@link #onLoad()}. The files have the layout the Forge / NeoForge config system
 * wrote for the same fields, so they carry over. TxniLib reads and writes them itself, the same way on every loader:
 * no config library and no loader config API is involved.
 */
public abstract class ConfigBase {

    protected int depth;
    protected List<CValue<?>> allValues;
    protected List<ConfigBase> children;

    private Spec spec;
    private Path file;

    /**
     * Makes the config, loads its file from the game's config folder and returns it. Call once per config, when the
     * mod starts. A {@link ConfigType#CLIENT} config keeps its defaults on a dedicated server and has no file there.
     */
    public static <T extends ConfigBase> T register(String modId, ConfigType type, Supplier<T> factory) {
        Path file = null;
        if (type != ConfigType.CLIENT || !toni.lib.utils.PlatformUtils.isDedicatedServer())
            file = toni.lib.utils.PlatformUtils.configDir().resolve(type.fileName(modId));
        return load(file, factory);
    }

    /** As {@link #register}, with the file given ({@code null}: no file, the defaults). */
    public static <T extends ConfigBase> T load(Path file, Supplier<T> factory) {
        T config = factory.get();
        Spec spec = new Spec();
        config.registerAll(spec);
        ConfigBase base = config;
        base.spec = spec;
        base.file = file;
        base.read();
        config.onLoad();
        return config;
    }

    /** Reads the file again (after it was edited while the game runs) and calls {@link #onReload()}. */
    public void reload() {
        read();
        onReload();
    }

    /** Writes the current values to the file: call it after {@code set(...)}. */
    public void save() {
        if (file == null || spec == null) return;
        String text = spec.write();
        try {
            if (Files.isRegularFile(file) && Files.readString(file, StandardCharsets.UTF_8).equals(text)) return;
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            System.err.println("[TxniLib] Could not save " + file + ": " + e);
        }
    }

    /** The file of this config, or null when it has none. */
    public Path getFile() {
        return file;
    }

    private void read() {
        if (file == null || spec == null) return;
        Map<List<String>, Object> read = Map.of();
        if (Files.isRegularFile(file)) {
            try {
                read = TomlLite.parse(Files.readString(file, StandardCharsets.UTF_8));
            } catch (IOException | RuntimeException e) {
                System.err.println("[TxniLib] Could not read " + file + ", using the defaults: " + e);
            }
        }
        for (Map.Entry<List<String>, CValue<?>> entry : spec.values.entrySet())
            entry.getValue().load(read.get(entry.getKey()));
        save();
    }

    public void registerAll(final Spec builder) {
        if (allValues == null || allValues.isEmpty()) {
            System.out.println("[" + this.getClass().getName() + "] All values is empty! This config file contains nothing!");
            return;
        }

        for (CValue<?> cValue : allValues)
            cValue.register(builder);
    }

    public void onLoad() {
        if (children != null)
            children.forEach(ConfigBase::onLoad);
    }

    public void onReload() {
        if (children != null)
            children.forEach(ConfigBase::onReload);
    }

    public abstract String getName();

    protected ConfigString s(String current, String name, String... comment) {
        return new ConfigString(name, current, comment);
    }

    protected ConfigStringList list(List<String> current, String name, String... comment) {
        return new ConfigStringList(name, current, comment);
    }

    protected ConfigStringList list(List<String> current, String name, Predicate<Object> validator, String... comment) {
        return new ConfigStringList(name, current, validator, comment);
    }

    protected ConfigBool b(boolean current, String name, String... comment) {
        return new ConfigBool(name, current, comment);
    }

    protected ConfigFloat f(float current, float min, float max, String name, String... comment) {
        return new ConfigFloat(name, current, min, max, comment);
    }

    protected ConfigFloat f(float current, float min, String name, String... comment) {
        return f(current, min, Float.MAX_VALUE, name, comment);
    }

    protected ConfigInt i(int current, int min, int max, String name, String... comment) {
        return new ConfigInt(name, current, min, max, comment);
    }

    protected ConfigInt i(int current, int min, String name, String... comment) {
        return i(current, min, Integer.MAX_VALUE, name, comment);
    }

    protected ConfigInt i(int current, String name, String... comment) {
        return i(current, Integer.MIN_VALUE, Integer.MAX_VALUE, name, comment);
    }

    protected <T extends Enum<T>> ConfigEnum<T> e(T defaultValue, String name, String... comment) {
        return new ConfigEnum<>(name, defaultValue, comment);
    }

    protected ConfigGroup group(int depth, String name, String... comment) {
        return new ConfigGroup(name, depth, comment);
    }

    protected <T extends ConfigBase> T nested(int depth, Supplier<T> constructor, String... comment) {
        T config = constructor.get();
        new ConfigGroup(config.getName(), depth, comment);
        new CValue<Boolean>(config.getName(), false) {
            @Override
            public void register(Spec builder) {
                config.depth = depth;
                config.registerAll(builder);
                if (config.depth > depth)
                    builder.pop(config.depth - depth);
            }
        };
        if (children == null)
            children = new ArrayList<>();
        children.add(config);
        return config;
    }

    /** The layout of a config file: tables (groups) and the values in them, in the order they were declared. */
    public static final class Spec {
        private final Table root = new Table(new String[0]);
        private final List<String> path = new ArrayList<>();
        final Map<List<String>, CValue<?>> values = new LinkedHashMap<>();

        private static final class Table {
            final String[] comment;
            final Map<String, CValue<?>> values = new LinkedHashMap<>();
            final Map<String, Table> tables = new LinkedHashMap<>();

            Table(String[] comment) {
                this.comment = comment;
            }
        }

        private Table current() {
            Table table = root;
            for (String name : path) table = table.tables.computeIfAbsent(name, n -> new Table(new String[0]));
            return table;
        }

        public void push(String name, String... comment) {
            Table parent = current();
            if (!parent.tables.containsKey(name)) parent.tables.put(name, new Table(comment));
            path.add(name);
        }

        public void pop(int count) {
            for (int i = 0; i < count && !path.isEmpty(); i++) path.remove(path.size() - 1);
        }

        void define(CValue<?> value) {
            current().values.put(value.getName(), value);
            List<String> full = new ArrayList<>(path);
            full.add(value.getName());
            values.put(List.copyOf(full), value);
        }

        String write() {
            StringBuilder out = new StringBuilder();
            write(out, root, new ArrayList<>());
            return out.toString();
        }

        private void write(StringBuilder out, Table table, List<String> at) {
            String indent = "\t".repeat(Math.max(0, at.size() - 1));
            if (!at.isEmpty()) {
                if (out.length() > 0) out.append('\n');
                comments(out, indent, table.comment);
                out.append(indent).append('[').append(at.stream().map(TomlLite::key).collect(Collectors.joining("."))).append("]\n");
                indent += "\t";
            }
            for (CValue<?> value : table.values.values()) {
                comments(out, indent, value.comment);
                String allowed = value.describe();
                if (allowed != null) out.append(indent).append('#').append(allowed).append('\n');
                out.append(indent).append(TomlLite.key(value.getName())).append(" = ").append(TomlLite.write(value.get())).append('\n');
            }
            for (Map.Entry<String, Table> child : table.tables.entrySet()) {
                at.add(child.getKey());
                write(out, child.getValue(), at);
                at.remove(at.size() - 1);
            }
        }

        private static void comments(StringBuilder out, String indent, String[] comment) {
            for (String block : comment)
                for (String line : block.split("\r?\n", -1))
                    out.append(indent).append('#').append(line).append('\n');
        }
    }

    public class CValue<V> {
        protected final String name;
        protected final V defaultValue;
        protected volatile V value;
        final String[] comment;

        public CValue(String name, V defaultValue, String... comment) {
            this.name = name;
            this.defaultValue = defaultValue;
            this.value = defaultValue;
            this.comment = comment;
            if (allValues == null)
                allValues = new ArrayList<>();
            allValues.add(this);
        }

        public void register(Spec builder) {
            builder.define(this);
        }

        /** The value for what the file holds (a Boolean, Long, Double, String or List), or null when that is not allowed. */
        protected V parse(Object raw) {
            return null;
        }

        /** A line for the file that says what is allowed, or null. */
        protected String describe() {
            return null;
        }

        final void load(Object raw) {
            V parsed = null;
            if (raw != null) {
                try {
                    parsed = parse(raw);
                } catch (RuntimeException ignored) {
                    // not allowed: the default
                }
            }
            this.value = parsed != null ? parsed : defaultValue;
        }

        public V get() {
            return value;
        }

        /** Changes the value in memory; {@link ConfigBase#save()} writes the file. */
        public void set(V value) {
            this.value = value;
        }

        public V getDefault() {
            return defaultValue;
        }

        public String getName() {
            return name;
        }
    }

    /**
     * Marker for config subgroups
     */
    public class ConfigGroup extends CValue<Boolean> {

        private final int groupDepth;

        public ConfigGroup(String name, int depth, String... comment) {
            super(name, false, comment);
            groupDepth = depth;
        }

        @Override
        public void register(Spec builder) {
            if (depth > groupDepth)
                builder.pop(depth - groupDepth);
            depth = groupDepth;
            builder.push(getName(), comment);
            depth++;
        }

    }

    public class ConfigBool extends CValue<Boolean> {

        public ConfigBool(String name, boolean def, String... comment) {
            super(name, def, comment);
        }

        @Override
        protected Boolean parse(Object raw) {
            if (raw instanceof Boolean b) return b;
            if (raw instanceof String s && (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false"))) return Boolean.parseBoolean(s);
            return null;
        }
    }

    public class ConfigEnum<T extends Enum<T>> extends CValue<T> {

        public ConfigEnum(String name, T defaultValue, String[] comment) {
            super(name, defaultValue, comment);
        }

        @Override
        protected T parse(Object raw) {
            for (T constant : defaultValue.getDeclaringClass().getEnumConstants())
                if (constant.name().equalsIgnoreCase(String.valueOf(raw))) return constant;
            return null;
        }

        @Override
        protected String describe() {
            return "Allowed Values: " + Arrays.stream(defaultValue.getDeclaringClass().getEnumConstants()).map(Enum::name).collect(Collectors.joining(", "));
        }
    }

    public class ConfigString extends CValue<String> {
        public ConfigString(String name, String defaultValue, String... comment) {
            super(name, defaultValue, comment);
        }

        @Override
        protected String parse(Object raw) {
            return raw instanceof String s ? s : null;
        }
    }

    public class ConfigStringList extends CValue<List<? extends String>> {
        private final Predicate<Object> validator;

        public ConfigStringList(String name, List<String> defaultValue, String... comment) {
            this(name, defaultValue, arg -> true, comment);
        }

        public ConfigStringList(String name, List<String> defaultValue, Predicate<Object> validator, String... comment) {
            super(name, defaultValue, comment);
            this.validator = validator;
        }

        /** Entries the validator refuses are left out. */
        @Override
        protected List<? extends String> parse(Object raw) {
            if (!(raw instanceof List<?> list)) return null;
            List<String> out = new ArrayList<>();
            for (Object item : list)
                if (item instanceof String s && validator.test(s)) out.add(s);
            return List.copyOf(out);
        }
    }

    public class ConfigFloat extends CValue<Double> {
        private final double min;
        private final double max;

        public ConfigFloat(String name, float current, float min, float max, String... comment) {
            super(name, exact(current), comment);
            this.min = exact(min);
            this.max = exact(max);
        }

        @Override
        protected Double parse(Object raw) {
            if (!(raw instanceof Number number)) return null;
            double d = number.doubleValue();
            return d >= min && d <= max ? d : null;
        }

        @Override
        protected String describe() {
            boolean low = min > -exact(Float.MAX_VALUE), high = max < exact(Float.MAX_VALUE);
            if (low && high) return "Range: " + min + " ~ " + max;
            if (low) return "Range: > " + min;
            if (high) return "Range: < " + max;
            return null;
        }

        /** 0.1f as 0.1, not 0.10000000149011612: what the file should show. */
        private static double exact(float f) {
            return Double.parseDouble(Float.toString(f));
        }

        public float getF() {
            return get().floatValue();
        }
    }

    public class ConfigInt extends CValue<Integer> {
        private final int min;
        private final int max;

        public ConfigInt(String name, int current, int min, int max, String... comment) {
            super(name, current, comment);
            this.min = min;
            this.max = max;
        }

        @Override
        protected Integer parse(Object raw) {
            if (!(raw instanceof Long) && !(raw instanceof Integer)) return null;
            long l = ((Number) raw).longValue();
            return l >= min && l <= max ? (int) l : null;
        }

        @Override
        protected String describe() {
            boolean low = min > Integer.MIN_VALUE, high = max < Integer.MAX_VALUE;
            if (low && high) return "Range: " + min + " ~ " + max;
            if (low) return "Range: > " + min;
            if (high) return "Range: < " + max;
            return null;
        }
    }

}
