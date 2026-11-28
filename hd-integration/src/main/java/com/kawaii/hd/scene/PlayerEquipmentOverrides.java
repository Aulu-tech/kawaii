package com.kawaii.hd.scene;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.model_overrides.ModelOverride;
import com.kawaii.hd.scene.model_overrides.UvType;

/** Opt-in equipment surface extension. Never changes the client model or its clickbox. */
@Singleton
@Slf4j
public final class PlayerEquipmentOverrides {
    public static final String PATH_PROPERTY = "kawaii.hd.equipment-overrides-path";
    private volatile boolean enabled;
    private boolean reportedMatch, reportedMissingColors, reportedMismatch;
    private Map<Integer, Rule[]> rules = Collections.emptyMap();
    private final Map<Key, ModelOverride> cache = new LinkedHashMap<Key, ModelOverride>(64, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Key, ModelOverride> e) { return size() > 64; }
    };

    public static boolean requested() {
        return System.getProperty(PATH_PROPERTY) != null
            || PlayerEquipmentOverrides.class.getResource("player-equipment.json") != null;
    }

    public synchronized void setEnabled(boolean value) {
        enabled = value;
        cache.clear();
        reportedMatch = reportedMissingColors = reportedMismatch = false;
        log.info("Kawaii equipment surfaces {}", value ? "enabled" : "disabled");
    }

    public synchronized void clear() {
        rules = Collections.emptyMap();
        cache.clear();
    }

    synchronized void reload(HdPlugin plugin) throws IOException {
        clear();
        if (!requested()) return;
        Pack pack;
        String external = System.getProperty(PATH_PROPERTY);
        try (var input = external == null
                ? PlayerEquipmentOverrides.class.getResourceAsStream("player-equipment.json")
                : Files.newInputStream(Path.of(external));
             var reader = new java.io.InputStreamReader(java.util.Objects.requireNonNull(input), java.nio.charset.StandardCharsets.UTF_8)) {
            pack = plugin.getGson().fromJson(reader, Pack.class);
        }
        validate(pack);
        Map<Integer, Rule[]> loaded = new HashMap<>();
        for (Rule rule : pack.items) {
            Rule[] bodies = loaded.computeIfAbsent(rule.itemId, k -> new Rule[2]);
            if (bodies[rule.gender] != null) throw new IOException("Duplicate equipment/body rule: " + rule.itemId);
            for (Component component : rule.components) {
                component.resolved = new ModelOverride[component.colors.length];
                for (Surface surface : component.surfaces) {
                    surface.override.normalize(plugin);
                    surface.override.uvType = UvType.GEOMETRY;
                    for (int face : surface.faces) {
                        component.resolved[face] = surface.override;
                    }
                }
            }
            bodies[rule.gender] = rule;
        }
        rules = loaded;
        log.info("Kawaii loaded {} equipment IDs / {} body rules", loaded.size(), pack.items.length);
    }

    public synchronized ModelOverride resolve(Renderable renderable, Model model, ModelOverride base) {
        if (!enabled || rules.isEmpty() || !(renderable instanceof Player)) return base;
        PlayerComposition composition = ((Player) renderable).getPlayerComposition();
        if (composition == null || composition.getTransformedNpcId() != -1) return base;
        int gender = composition.getGender();
        if (gender < 0 || gender > 1) return base;
        if (model.getUnlitFaceColors() == null) {
            if (!reportedMissingColors) {
                log.warn("Kawaii equipment cannot bind: player model has no source face colors. Restart the extended HD client.");
                reportedMissingColors = true;
            }
            return base;
        }
        int[] equipment = composition.getEquipmentIds();
        List<Rule> selected = new ArrayList<>();
        for (int encoded : equipment) {
            Rule[] bodies = rules.get(encoded - PlayerComposition.ITEM_OFFSET);
            if (encoded >= PlayerComposition.ITEM_OFFSET && bodies != null && bodies[gender] != null)
                selected.add(bodies[gender]);
        }
        if (selected.isEmpty()) return base;
        Key key = new Key(model, equipment, gender, base, false);
        ModelOverride previous = cache.get(key);
        if (previous != null) return previous;
        ModelOverride result = bind(selected, model, base);
        if (result != base && !reportedMatch) {
            log.info("Kawaii equipment bound successfully to a rendered player model");
            reportedMatch = true;
        } else if (result == base && !reportedMismatch) {
            log.info("Kawaii equipment signature did not match this player model; retaining its original surfaces");
            reportedMismatch = true;
        }
        cache.put(new Key(model, equipment, gender, base, true), result);
        return result;
    }

    static ModelOverride bind(List<Rule> selected, Model model, ModelOverride base) {
        int count = model.getFaceCount();
        ModelOverride result = base.copy();
        result.faceOverrides = new ModelOverride[count];
        result.faceUvSources = base.faceUvSources == null ? new float[count][] : Arrays.copyOf(base.faceUvSources, count);
        result.faceUvIndices = base.faceUvIndices == null ? new int[count] : Arrays.copyOf(base.faceUvIndices, count);
        Arrays.fill(result.faceOverrides, result);
        if (base.faceOverrides != null) for (int i = 0; i < Math.min(count, base.faceOverrides.length); i++)
            if (base.faceOverrides[i] != base) result.faceOverrides[i] = base.faceOverrides[i];
        boolean changed = false;
        List<int[]> placements = new ArrayList<>();
        for (Rule rule : selected) {
            int[] starts = new int[rule.components.length];
            boolean valid = true;
            for (int i = 0; i < starts.length; i++) {
                starts[i] = uniqueMatch(rule.components[i], model);
                if (starts[i] < 0) { valid = false; break; }
                for (int j = 0; j < i; j++)
                    if (starts[i] < starts[j] + rule.components[j].colors.length && starts[j] < starts[i] + rule.components[i].colors.length)
                        valid = false;
            }
            placements.add(valid ? starts : null);
        }
        boolean[] conflicts = new boolean[selected.size()];
        for (int i = 0; i < selected.size(); i++) for (int j = i + 1; j < selected.size(); j++) {
            int[] a = placements.get(i), b = placements.get(j);
            if (a == null || b == null) continue;
            for (int x = 0; x < a.length; x++) for (int y = 0; y < b.length; y++)
                if (a[x] < b[y] + selected.get(j).components[y].colors.length
                    && b[y] < a[x] + selected.get(i).components[x].colors.length) conflicts[i] = conflicts[j] = true;
        }
        for (int r = 0; r < selected.size(); r++) {
            Rule rule = selected.get(r); int[] starts = placements.get(r);
            if (starts == null || conflicts[r]) continue;
            for (int i = 0; i < starts.length; i++) {
                Component component = rule.components[i];
                for (int f = 0; f < component.colors.length; f++) {
                    if (component.resolved[f] == null) continue;
                    result.faceOverrides[starts[i] + f] = component.resolved[f];
                    result.faceUvSources[starts[i] + f] = component.uvs;
                    result.faceUvIndices[starts[i] + f] = f;
                    result.mightHaveTransparency |= component.resolved[f].mightHaveTransparency;
                    result.mightBeDoubleSided |= component.resolved[f].mightBeDoubleSided;
                    changed = true;
                }
            }
        }
        return changed ? result : base;
    }

    /** Full ordered face signature AND vertex connectivity, never a global color selector. */
    static int uniqueMatch(Component expected, Model model) {
        short[] colors = model.getUnlitFaceColors(), textures = model.getFaceTextures();
        int count = model.getFaceCount(), size = expected.colors.length, found = -1;
        if (colors == null || colors.length < count) return -1;
        for (int start = 0; start <= count - size; start++) {
            boolean matches = true;
            for (int f = 0; f < size; f++) {
                int texture = textures == null || textures[start + f] == -1 ? -1 : textures[start + f] & 65535;
                if (expected.colors[f] != -1 && (colors[start + f] & 65535) != expected.colors[f]
                    || texture != expected.textures[f]) { matches = false; break; }
            }
            if (!matches) continue;
            Map<Integer, Integer> forward = new HashMap<>(), reverse = new HashMap<>();
            int[][] indices = {model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3()};
            for (int f = 0; f < size && matches; f++) for (int corner = 0; corner < 3; corner++) {
                int source = expected.triangles[f * 3 + corner], actual = indices[corner][start + f];
                Integer old = forward.putIfAbsent(source, actual), inverse = reverse.putIfAbsent(actual, source);
                if (old != null && old != actual || inverse != null && inverse != source) { matches = false; break; }
            }
            if (!matches) continue;
            if (found != -1) return -1;
            found = start;
        }
        return found;
    }

    public static void validate(Pack pack) throws IOException {
        if (pack == null || pack.schema != 1 || pack.items == null || pack.items.length > 4096)
            throw new IOException("Invalid equipment override pack");
        for (Rule rule : pack.items) {
            if (rule == null || rule.itemId < 0 || rule.gender < 0 || rule.gender > 1 || rule.components == null
                || rule.components.length == 0 || rule.components.length > 3) throw new IOException("Invalid equipment rule");
            for (Component c : rule.components) {
                if (c == null || c.colors == null || c.colors.length == 0 || c.colors.length > 20000
                    || c.textures == null || c.textures.length != c.colors.length || c.triangles == null
                    || c.triangles.length != c.colors.length * 3 || c.uvs == null || c.uvs.length != c.colors.length * 6
                    || c.surfaces == null) throw new IOException("Invalid equipment mesh");
                for (int color : c.colors) if (color < -1 || color > 65535) throw new IOException("Invalid face color");
                for (int texture : c.textures) if (texture < -1 || texture > 65534) throw new IOException("Invalid face texture");
                for (int vertex : c.triangles) if (vertex < 0 || vertex > 65535) throw new IOException("Invalid vertex index");
                for (float uv : c.uvs) if (!Float.isFinite(uv) || Math.abs(uv) > 1024) throw new IOException("Invalid UV");
                Set<Integer> faces = new HashSet<>();
                for (Surface s : c.surfaces) {
                    if (s == null || s.faces == null || s.override == null) throw new IOException("Invalid surface");
                    for (int face : s.faces) if (face < 0 || face >= c.colors.length || c.colors[face] == -1 || c.textures[face] != -1 || !faces.add(face))
                        throw new IOException("Invalid or overlapping equipment surface");
                }
            }
        }
    }

    public static final class Pack { public int schema; public Rule[] items; }
    public static final class Rule { public int itemId, gender; public Component[] components; }
    public static final class Component {
        public int modelId;
        public int[] colors, textures, triangles;
        public float[] uvs;
        public Surface[] surfaces;
        transient ModelOverride[] resolved;
    }
    public static final class Surface { public int[] faces; public ModelOverride override; }

    private static final class Key {
        final int count, gender, hash;
        final int[] equipment, a, b, c;
        final short[] colors, textures;
        final ModelOverride base;
        Key(Model model, int[] equipment, int gender, ModelOverride base, boolean copy) {
            count = model.getFaceCount(); this.gender = gender; this.base = base;
            this.equipment = copy ? equipment.clone() : equipment;
            a = copy ? Arrays.copyOf(model.getFaceIndices1(), count) : model.getFaceIndices1();
            b = copy ? Arrays.copyOf(model.getFaceIndices2(), count) : model.getFaceIndices2();
            c = copy ? Arrays.copyOf(model.getFaceIndices3(), count) : model.getFaceIndices3();
            colors = copy ? Arrays.copyOf(model.getUnlitFaceColors(), count) : model.getUnlitFaceColors();
            textures = model.getFaceTextures() == null ? null : copy ? Arrays.copyOf(model.getFaceTextures(), count) : model.getFaceTextures();
            int h = 31 * (31 * System.identityHashCode(base) + gender) + Arrays.hashCode(equipment);
            for (int i = 0; i < count; i++) h = 31 * h + a[i] + 31 * b[i] + 961 * c[i] + colors[i] * 29791 + (textures == null ? -1 : textures[i]);
            hash = h;
        }
        @Override public int hashCode() { return hash; }
        @Override public boolean equals(Object other) {
            if (!(other instanceof Key)) return false;
            Key k = (Key) other;
            if (count != k.count || gender != k.gender || base != k.base || !Arrays.equals(equipment, k.equipment)) return false;
            for (int i = 0; i < count; i++) if (a[i] != k.a[i] || b[i] != k.b[i] || c[i] != k.c[i] || colors[i] != k.colors[i]
                || (textures == null ? -1 : textures[i]) != (k.textures == null ? -1 : k.textures[i])) return false;
            return true;
        }
    }
}
