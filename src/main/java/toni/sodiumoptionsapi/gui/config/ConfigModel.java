package toni.sodiumoptionsapi.gui.config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import net.minecraft.network.chat.Component;
import toni.sodiumoptionsapi.api.options.ExternalButtonOptionBuilder;
import toni.sodiumoptionsapi.api.options.ModOptionsBuilder;
import toni.sodiumoptionsapi.api.options.OptionBuilder;
import toni.sodiumoptionsapi.api.options.OptionGroupBuilder;
import toni.sodiumoptionsapi.impl.legacy.LegacyOptionsBridge;
import toni.sodiumoptionsapi.impl.legacy.OldOptions;
import toni.sodiumoptionsapi.platform.Platform;
import toni.sodiumoptionsapi.util.IOptionGroupIdAccessor;
import toni.sodiumoptionsapi.util.OptionIdGenerator;
import toni.sodiumoptionsapi.util.Texts;

/**
 * What the screen shows: mods, their pages, the pages' groups and the rows in them. Built from the option pages of
 * Sodium 0.4 / 0.2 / Embeddium, whoever made them; pages registered through SodiumOptions also get what those pages can't
 * hold (group names, buttons, live enabled states and tooltips).
 */
final class ConfigModel {
    record Mod(String id, ModDetails details, List<Page> pages) {
    }

    /** {@code open} is set for an entry that opens a screen of its own instead of having options here. */
    record Page(Component name, List<Group> groups, Runnable open) {
    }

    /** {@code name} may be null. */
    record Group(Component name, List<Row> rows) {
    }

    final List<Mod> mods = new ArrayList<>();
    final List<Option<?>> options = new ArrayList<>();

    ConfigModel(List<OptionPage> pages, ConfigScreen screen) {
        Map<String, List<Page>> byMod = new LinkedHashMap<>();
        Map<String, ModOptionsBuilder> registered = new LinkedHashMap<>();
        byMod.put("", new ArrayList<>());
        for (OptionPage page : pages) {
            if (ShaderScreen.isShaderPage(OldOptions.name(page))) continue;
            String modId = ((IOptionGroupIdAccessor) page).sodiumOptionsAPI$getId().getModId();
            LegacyOptionsBridge.PageInfo info = LegacyOptionsBridge.info(page);
            if (info != null) {
                modId = info.mod().modId();
                registered.put(modId, info.mod());
            }
            if (ModDetails.isSodium(modId)) modId = owner(page);
            List<Group> groups = info != null ? groups(page, info) : groups(page);
            if (!groups.isEmpty()) byMod.computeIfAbsent(modId, id -> new ArrayList<>()).add(new Page(OldOptions.name(page), groups, null));
        }
        String shaders = ShaderScreen.modId();
        if (shaders != null) {
            byMod.computeIfAbsent(shaders, id -> new ArrayList<>()).add(0, new Page(
                toni.sodiumoptionsapi.legacy.LegacyText.translatable(ShaderScreen.TITLE_KEY, "Shader Packs..."), List.of(), screen::openShaders));
        }
        byMod.forEach((id, list) -> {
            if (!list.isEmpty()) mods.add(new Mod(id, ModDetails.of(id, registered.get(id)), list));
        });
    }

    /**
     * Pages a mod adds from a mixin into Sodium's own screen (Sodium Extra) look like Sodium's: the translation key of
     * the page's name starts with the mod's id, or the first option is stored by a class of the mod. "" for Sodium.
     */
    private static String owner(OptionPage page) {
        String byPage = ownerByKey(OldOptions.name(page));
        if (!byPage.isEmpty() || page.getOptions().isEmpty()) return byPage;
        String byStorage = OptionIdGenerator.ownerOf(page.getOptions().get(0).getStorage().getClass());
        return byStorage == null || ModDetails.isSodium(byStorage) ? "" : byStorage;
    }

    private static String ownerByKey(Component name) {
        String key = Texts.key(name);
        if (key == null) return "";
        String id = key.split("\\.", 2)[0];
        return !ModDetails.isSodium(id) && Platform.get().isModLoaded(id) ? id : "";
    }

    private List<Group> groups(OptionPage page) {
        List<Group> groups = new ArrayList<>();
        for (OptionGroup group : page.getGroups()) add(groups, null, plainRows(group, Set.of()));
        return groups;
    }

    private List<Group> groups(OptionPage page, LegacyOptionsBridge.PageInfo info) {
        List<Group> groups = new ArrayList<>();
        Set<OptionGroup> done = new HashSet<>();
        for (OptionGroupBuilder source : info.page().groups()) {
            List<Row> rows = new ArrayList<>();
            Set<Option<?>> used = new HashSet<>();
            for (OptionBuilder<?> option : source.options()) {
                if (option instanceof ExternalButtonOptionBuilder button) {
                    rows.add(new Row.Button(button, info.live()));
                    continue;
                }
                Option<?> built = info.options().get(option.id());
                if (built == null) continue;
                options.add(built);
                used.add(built);
                rows.add(Row.of(built, option, info.live()));
            }
            // options another mod added to this group through the old events
            OptionGroup built = info.groups().get(source);
            if (built != null) {
                done.add(built);
                rows.addAll(plainRows(built, used));
            }
            add(groups, source.name(), rows);
        }
        for (OptionGroup group : page.getGroups()) if (!done.contains(group)) add(groups, null, plainRows(group, Set.of()));
        return groups;
    }

    private List<Row> plainRows(OptionGroup group, Set<Option<?>> except) {
        List<Row> rows = new ArrayList<>();
        for (Option<?> option : group.getOptions()) {
            if (except.contains(option)) continue;
            options.add(option);
            rows.add(Row.of(option, null, null));
        }
        return rows;
    }

    private static void add(List<Group> groups, Component name, List<Row> rows) {
        if (!rows.isEmpty()) groups.add(new Group(name, rows));
    }

    boolean hasChanges() {
        for (Option<?> option : options) if (option.hasChanged()) return true;
        return false;
    }

    /**
     * The rows to show for a search: those with every word in their own, their group's, page's or mod's name; without
     * any, those with every word in the tooltip; without any, those whose name shares most of the text (typos).
     */
    Set<Row> search(String text) {
        String query = text.toLowerCase(Locale.ROOT).trim();
        String[] words = query.split("\\s+");
        Set<Row> byName = new HashSet<>();
        Set<Row> byTooltip = new HashSet<>();
        Set<Row> similar = new HashSet<>();
        int best = Math.max(3, (query.length() + 1) / 2);
        for (Mod mod : mods) for (Page page : mod.pages()) for (Group group : page.groups()) for (Row row : group.rows()) {
            String name = row.name().getString().toLowerCase(Locale.ROOT);
            String where = name + " " + (group.name() != null ? group.name().getString() : "") + " " + page.name().getString() + " " + mod.details().name();
            if (hasAll(where.toLowerCase(Locale.ROOT), words)) byName.add(row);
            Component tooltip = row.tooltip();
            if (tooltip != null && hasAll(tooltip.getString().toLowerCase(Locale.ROOT), words)) byTooltip.add(row);
            int shared = shared(name, query);
            if (shared > best) {
                best = shared;
                similar.clear();
            }
            if (shared == best) similar.add(row);
        }
        return !byName.isEmpty() ? byName : !byTooltip.isEmpty() ? byTooltip : similar;
    }

    private static boolean hasAll(String text, String[] words) {
        for (String word : words) if (!text.contains(word)) return false;
        return true;
    }

    /** The length of the longest piece of text both have. */
    private static int shared(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int longest = 0;
        for (int i = 1; i <= a.length(); i++) {
            int[] current = new int[b.length() + 1];
            for (int j = 1; j <= b.length(); j++) {
                if (a.charAt(i - 1) != b.charAt(j - 1)) continue;
                current[j] = previous[j - 1] + 1;
                longest = Math.max(longest, current[j]);
            }
            previous = current;
        }
        return longest;
    }
}
