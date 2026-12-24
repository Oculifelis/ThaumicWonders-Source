package com.thaumicwonders.data;

import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchParent;
import com.thaumicwonders.ThaumicWonders;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * The research tree crosses the content groups (the Void Beacon hangs under the Void Portal and the Void Fortress
 * armor, for example). A switched-off group takes its research entries with it, and Thaumaturge never unlocks an entry
 * whose parent is missing, so once the research registry is loaded (server and client) this drops every parent of
 * this mod's namespace that is not there (scan keys excepted). An entry of this mod left with no parent at all hangs
 * under the mod's base entry instead, so it can still be reached. With every group on nothing changes.
 */
public final class ResearchLinks {
    private static final net.minecraft.resources.ResourceLocation BASE = ThaumicWonders.id("base");

    private ResearchLinks() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ResearchLinks::onTagsUpdated);
    }

    private static void onTagsUpdated(TagsUpdatedEvent event) {
        trim(event.getRegistryAccess());
    }

    private static void trim(RegistryAccess access) {
        HolderLookup.RegistryLookup<IResearchEntry> lookup;
        try {
            lookup = access.lookupOrThrow(IResearchEntry.REGISTRY_KEY);
        } catch (IllegalStateException missing) {
            return;
        }
        int[] dropped = {0};
        boolean hasBase = lookup.get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, BASE)).isPresent();
        lookup.listElements().forEach(entry -> {
            try {
                var parents = entry.value().parents();
                if (parents.removeIf(parent -> missing(lookup, parent))) {
                    dropped[0]++;
                    var id = entry.key().location();
                    if (parents.isEmpty() && hasBase && ThaumicWonders.MODID.equals(id.getNamespace()) && !id.equals(BASE)) {
                        parents.add(ResearchParent.of(BASE));
                    }
                }
            } catch (UnsupportedOperationException fixed) {
                // An entry built with a fixed parent set; leave it.
            }
        });
        if (dropped[0] > 0) {
            ThaumicWonders.LOG.info("Unlinked {} research entries from parents in switched-off groups", dropped[0]);
        }
    }

    private static boolean missing(HolderLookup.RegistryLookup<IResearchEntry> lookup, ResearchParent parent) {
        // "scanned/..." parents are scan keys a player earns by scanning, never research entries; keep them
        return ThaumicWonders.MODID.equals(parent.id().getNamespace())
                && !parent.id().getPath().startsWith("scanned/")
                && lookup.get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, parent.id())).isEmpty();
    }
}
