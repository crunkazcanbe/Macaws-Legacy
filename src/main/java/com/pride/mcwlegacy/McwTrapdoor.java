package com.pride.mcwlegacy;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Macaw's trapdoors: vanilla trapdoor logic (hand + redstone); metal ones are redstone only (BlockSetType.IRON) */
public class McwTrapdoor extends BlockTrapDoor {
    final Spec spec;

    public McwTrapdoor(Spec s) {
        super(s.material());
        this.spec = s;
        this.setSoundType(s.sound());
        this.disableStats();
        s.apply(this);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (spec.metal()) return false;
        return super.onBlockActivated(w, pos, state, p, hand, side, hx, hy, hz);
    }

    @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT; }
}
