package com.pride.mcwlegacy;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistryEntry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Mod(modid = MacawsLegacy.MODID, name = "Macaw's Legacy", version = "1.0.0", acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "after:futuremc;after:biomesoplenty;after:quark")
@Mod.EventBusSubscriber
public class MacawsLegacy {
    public static final String MODID = "mcwlegacy";
    public static final Logger LOG = LogManager.getLogger("Macaw's Legacy");
    public static final Map<String, CreativeTabs> TABS = new HashMap<>();
    public static final List<Spec> SPECS = new ArrayList<>();
    public static final List<Block> BLOCKS = new ArrayList<>();
    public static final List<Item> ITEMS = new ArrayList<>();
    public static SoundEvent GARAGE = sound("block.garage"), SHOJI = sound("block.shoji");
    /** old 1.12 Macaw's mod ids whose blocks/items migrate onto ours */
    static final Set<String> OLD = new HashSet<>(Arrays.asList("mcwdoors", "mcwfences", "mcwpaths", "mcwtrpdoors"));

    static SoundEvent sound(String n) { ResourceLocation r = new ResourceLocation(MODID, n); return new SoundEvent(r).setRegistryName(r); }

    static {
        for (String[] t : new String[][]{{"doors", "oak_barn_door"}, {"fences", "oak_picket_fence"}, {"paths", "andesite_basket_weave_paving"}, {"trapdoors", "oak_barn_trapdoor"}}) {
            String fam = t[0], icon = t[1];
            TABS.put(fam, new CreativeTabs(MODID + "." + fam) {
                @Override public ItemStack getTabIconItem() { return new ItemStack(Item.REGISTRY.getObject(new ResourceLocation(MODID, icon))); }
            });
        }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(MacawsLegacy.class.getResourceAsStream("/assets/mcwlegacy/blocks.tsv"), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) if (!l.isEmpty()) SPECS.add(new Spec(l));
        } catch (Exception e) { throw new RuntimeException("blocks.tsv", e); }
    }

    static Block make(Spec s) {
        switch (s.kind) {
            case "door": case "japanese": case "stable": return new McwDoor(s);
            case "garage": return new McwGarage(s);
            case "trapdoor": return new McwTrapdoor(s);
            case "fence": case "hedge": case "wired": case "wired4": return new McwFence(s);
            case "gate": return new McwGate(s);
            case "double_gate": return new McwDoubleGate(s);
            case "metal_fence": case "metal_fence_middle": return new McwMetalFence(s);
            case "path": return new McwPath(s);
            case "facing_path": return new McwPath.Facing(s);
            case "engraved": case "flattened": return new McwToggle(s);
            case "slab": return new McwSlab(s);
            case "stairs": return new McwStairs(s);
            default: throw new IllegalArgumentException(s.kind);
        }
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) {
        for (Spec s : SPECS) {
            if ("item".equals(s.kind)) continue;
            Block b = make(s);
            BLOCKS.add(b);
            e.getRegistry().register(b);
        }
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        int i = 0;
        for (Spec s : SPECS) {
            Item it;
            if ("item".equals(s.kind)) it = new McwItems.Print(s);
            else {
                Block b = BLOCKS.get(i++);
                it = b instanceof McwDoor ? new McwItems.Door(b, s) : b instanceof McwSlab ? new McwItems.Slab(b, s) : new McwItems.Block_(b, s);
            }
            ITEMS.add(it);
            e.getRegistry().register(it);
        }
        GarageRemote remote = new GarageRemote();
        for (Block b : BLOCKS) if (b instanceof McwGarage) { remote.setCreativeTab(b.getCreativeTabToDisplayOn()); break; }
        ITEMS.add(remote);
        e.getRegistry().register(remote);
    }

    @SubscribeEvent
    public static void sounds(RegistryEvent.Register<SoundEvent> e) { e.getRegistry().registerAll(GARAGE, SHOJI); }

    /** worlds made with the old 1.12 Macaw's Doors/Fences/Paths/Trapdoors jars: same names -> our blocks */
    @SubscribeEvent
    public static void missingBlocks(RegistryEvent.MissingMappings<Block> e) { remap(e.getAllMappings(), Block.REGISTRY::getObject); }

    @SubscribeEvent
    public static void missingItems(RegistryEvent.MissingMappings<Item> e) { remap(e.getAllMappings(), Item.REGISTRY::getObject); }

    static <T extends IForgeRegistryEntry<T>> void remap(List<RegistryEvent.MissingMappings.Mapping<T>> maps, java.util.function.Function<ResourceLocation, Object> get) {
        for (RegistryEvent.MissingMappings.Mapping<T> m : maps) {
            if (!OLD.contains(m.key.getResourceDomain())) continue;
            ResourceLocation n = new ResourceLocation(MODID, m.key.getResourcePath());
            Object o = get.apply(n);
            if (o != null && n.equals(((IForgeRegistryEntry<?>) o).getRegistryName())) {
                @SuppressWarnings("unchecked") T t = (T) o;
                m.remap(t);
            }
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        // 1.20 ingredient ids -> whichever 1.12 items exist (vanilla, Future MC, BoP, Quark, deepslate/mud mods ...)
        JsonObject ing = new Gson().fromJson(new InputStreamReader(getClass().getResourceAsStream("/assets/mcwlegacy/ingredients.json"), StandardCharsets.UTF_8), JsonObject.class);
        int found = 0, empty = 0;
        for (Map.Entry<String, JsonElement> en : ing.entrySet()) {
            boolean any = false;
            for (JsonElement c : en.getValue().getAsJsonArray()) {
                ItemStack st = stack(c.getAsString());
                if (!st.isEmpty()) { OreDictionary.registerOre(en.getKey(), st); any = true; }
            }
            if (any) found++; else empty++;
        }
        LOG.info("Macaw's Legacy: {} ingredient ids resolved, {} have no 1.12 item (those recipes stay hidden)", found, empty);
    }

    static ItemStack stack(String id) {
        String[] p = id.split("@");
        Item it = Item.REGISTRY.getObject(new ResourceLocation(p[0]));
        if (it == null) return ItemStack.EMPTY;
        return new ItemStack(it, 1, p.length > 1 ? Integer.parseInt(p[1]) : 0);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        // Macaw's pavings/walls are cut in the stonecutter: Future MC's stonecutter takes them when it is installed
        if (!Loader.isModLoaded("futuremc")) { LOG.warn("Future MC not installed: the {} stonecutter recipes are not available", "Macaw"); return; }
        try {
            Class<?> c = Class.forName("thedarkcolour.futuremc.recipe.stonecutter.StonecutterRecipes");
            Object inst = c.getField("INSTANCE").get(null);
            java.lang.reflect.Method add = c.getMethod("addRecipe", Ingredient.class, ItemStack.class);
            JsonArray arr = new Gson().fromJson(new InputStreamReader(getClass().getResourceAsStream("/assets/mcwlegacy/stonecutting.json"), StandardCharsets.UTF_8), JsonArray.class);
            JsonContext ctx = new JsonContext(MODID);
            int n = 0;
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                Ingredient in = CraftingHelper.getIngredient(o.get("in"), ctx);
                ItemStack out = CraftingHelper.getItemStack(o.getAsJsonObject("out"), ctx);
                if (out.isEmpty() || in.getMatchingStacks().length == 0) continue;
                add.invoke(inst, in, out);
                n++;
            }
            LOG.info("Macaw's Legacy: {} stonecutter recipes added to Future MC", n);
        } catch (Throwable t) { LOG.error("Future MC stonecutter hook failed", t); }
    }
}
