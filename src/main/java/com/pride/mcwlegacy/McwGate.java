package com.pride.mcwlegacy;

import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** FenceGateBlock family (highley / pyramid / horse / railing gates): vanilla gate logic, hand + redstone; may float like 1.20 gates */
public class McwGate extends BlockFenceGate {
    final Spec spec;

    public McwGate(Spec s) {
        super(BlockPlanks.EnumType.OAK);
        this.spec = s;
        this.setSoundType(s.sound());
        s.apply(this);
        if (!"wood".equals(s.mat)) net.minecraft.init.Blocks.FIRE.setFireInfo(this, 0, 0);
    }

    @Override
    public boolean canPlaceBlockAt(World w, BlockPos pos) { return w.getBlockState(pos).getBlock().isReplaceable(w, pos); }

    @Override
    public MapColor getMapColor(IBlockState s, IBlockAccess w, BlockPos p) { return spec.material().getMaterialMapColor(); }

    @SideOnly(Side.CLIENT)
    @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT; }
}
