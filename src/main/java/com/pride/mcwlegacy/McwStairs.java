package com.pride.mcwlegacy;

import net.minecraft.block.BlockStairs;
import net.minecraft.init.Blocks;

/** StairBlock: vanilla 1.12 stair logic (shapes, corners) with Macaw's pattern models */
public class McwStairs extends BlockStairs {
    public McwStairs(Spec s) {
        super(Blocks.STONEBRICK.getDefaultState());
        s.apply(this);
        this.useNeighborBrightness = true;
    }
}
