package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;

/** one row of blocks.tsv (generated from Macaw's BlockInit/ItemInit by tools/gen_assets.py) */
public final class Spec {
    public final String family, name, kind, mat, tip;
    public final int fuel;

    Spec(String line) {
        String[] c = line.split("\t");
        family = c[0]; name = c[1]; kind = c[2]; mat = c[3]; tip = "-".equals(c[4]) ? null : c[4]; fuel = Integer.parseInt(c[5]);
    }

    public Material material() {
        switch (mat) {
            case "wood": return Material.WOOD;
            case "metal": return Material.IRON;
            case "leaves": return Material.LEAVES;
            case "ground": return Material.GROUND;
            case "sand": return Material.SAND;
            default: return Material.ROCK;
        }
    }

    public SoundType sound() {
        switch (mat) {
            case "wood": return SoundType.WOOD;
            case "metal": return SoundType.METAL;
            case "leaves": return SoundType.PLANT;
            case "ground": return SoundType.GROUND;
            case "sand": return name.startsWith("gravel") ? SoundType.GROUND : SoundType.SAND;
            default: return SoundType.STONE;
        }
    }

    public boolean metal() { return "metal".equals(mat); }

    /** hardness / resistance / tool like the 1.20 block it copies its properties from */
    public <T extends Block> T apply(T b) {
        float h; float r; String tool;
        switch (mat) {
            case "wood": h = kind.contains("door") || kind.equals("japanese") || kind.equals("stable") ? 3F : 2F; r = 3F; tool = "axe"; break;
            case "metal": h = 5F; r = 6F; tool = "pickaxe"; break;
            case "leaves": h = 0.2F; r = 0.2F; tool = null; break;
            case "ground": case "sand": h = 0.6F; r = 0.6F; tool = "shovel"; break;
            default: h = 1.5F; r = 6F; tool = "pickaxe";
        }
        b.setHardness(h).setResistance(r);
        if (tool != null) b.setHarvestLevel(tool, 0);
        b.setRegistryName(MacawsLegacy.MODID, name);
        b.setUnlocalizedName(MacawsLegacy.MODID + "." + name);
        b.setCreativeTab(MacawsLegacy.TABS.get(family));
        if ("wood".equals(mat)) Blocks.FIRE.setFireInfo(b, 5, 20);
        if ("leaves".equals(mat)) Blocks.FIRE.setFireInfo(b, 30, 60);
        return b;
    }
}
