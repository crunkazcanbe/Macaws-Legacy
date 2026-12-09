package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Macaw's doors. "door" = vanilla swing door (DoorBlock with Macaw's model); metal ones open by redstone only (BlockSetType.IRON).
 * "japanese" = JapaneseDoors: slides, shoji sound, thin centred panel, no collision while open.
 * "stable" = StableDoor: Japanese logic with an edge panel shape.
 */
public class McwDoor extends BlockDoor {
    final Spec spec;
    final boolean sliding;
    // 1.20 shapes (pixels): Japanese EAST/NORTH panels, Stable four edge panels
    static final AxisAlignedBB J_X = box(0, 0, 7, 16, 16, 9), J_Z = box(7, 0, 0, 9, 16, 16);
    static final AxisAlignedBB S_N = box(0, 0, 12.98, 16, 16, 15.98), S_S = box(0, 0, 0, 16, 16, 2.98),
            S_E = box(0, 0, 0, 3, 16, 16), S_W = box(13.02, 0, 0, 16, 16, 16);

    static AxisAlignedBB box(double a, double b, double c, double d, double e, double f) {
        return new AxisAlignedBB(a / 16, b / 16, c / 16, d / 16, e / 16, f / 16);
    }

    public McwDoor(Spec s) {
        super(s.material());
        this.spec = s;
        this.sliding = !"door".equals(s.kind);
        this.setSoundType(s.sound());
        this.disableStats();
        s.apply(this);
    }

    private AxisAlignedBB panel(IBlockState state) {
        EnumFacing f = state.getValue(FACING);
        if ("japanese".equals(spec.kind)) return f.getAxis() == EnumFacing.Axis.Z ? J_X : J_Z;
        switch (f) { case NORTH: return S_N; case SOUTH: return S_S; case EAST: return S_E; default: return S_W; }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
        return sliding ? panel(state.getActualState(w, pos)) : super.getBoundingBox(state, w, pos);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
        if (!sliding) return super.getCollisionBoundingBox(state, w, pos);
        IBlockState a = state.getActualState(w, pos);
        return a.getValue(OPEN) ? NULL_AABB : panel(a);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (spec.metal()) return false;    // BlockSetType.IRON: redstone only
        if (!sliding) return super.onBlockActivated(w, pos, state, p, hand, side, hx, hy, hz);
        BlockPos lower = state.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
        IBlockState ls = pos.equals(lower) ? state : w.getBlockState(lower);
        if (ls.getBlock() != this) return false;
        ls = ls.cycleProperty(OPEN);
        w.setBlockState(lower, ls, 10);
        w.markBlockRangeForRenderUpdate(lower, pos);
        shoji(w, pos);
        return true;
    }

    void shoji(World w, BlockPos pos) {
        w.playSound(null, pos, MacawsLegacy.SHOJI, SoundCategory.BLOCKS, 1F, w.rand.nextFloat() * 0.1F + 0.9F);
    }

    @Override
    public void toggleDoor(World w, BlockPos pos, boolean open) {
        if (!sliding) { super.toggleDoor(w, pos, open); return; }
        IBlockState s = w.getBlockState(pos);
        if (s.getBlock() != this) return;
        BlockPos lower = s.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
        IBlockState ls = pos.equals(lower) ? s : w.getBlockState(lower);
        if (ls.getBlock() == this && ls.getValue(OPEN) != open) {
            w.setBlockState(lower, ls.withProperty(OPEN, open), 10);
            w.markBlockRangeForRenderUpdate(lower, pos);
            shoji(w, pos);
        }
    }

    /** vanilla 1.12 BlockDoor.neighborChanged, with the shoji sound for the sliding doors */
    @Override
    public void neighborChanged(IBlockState state, World w, BlockPos pos, Block b, BlockPos from) {
        if (!sliding || state.getValue(HALF) == EnumDoorHalf.UPPER) { super.neighborChanged(state, w, pos, b, from); return; }
        BlockPos up = pos.up();
        IBlockState us = w.getBlockState(up);
        if (us.getBlock() != this || !w.getBlockState(pos.down()).isSideSolid(w, pos.down(), EnumFacing.UP)) {
            super.neighborChanged(state, w, pos, b, from); return;   // breaks the door the vanilla way
        }
        boolean powered = w.isBlockPowered(pos) || w.isBlockPowered(up);
        if (b != this && (powered || b.getDefaultState().canProvidePower()) && powered != us.getValue(POWERED)) {
            w.setBlockState(up, us.withProperty(POWERED, powered), 2);
            if (powered != state.getValue(OPEN)) {
                w.setBlockState(pos, state.withProperty(OPEN, powered), 2);
                w.markBlockRangeForRenderUpdate(pos, pos);
                shoji(w, pos);
            }
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return state.getValue(HALF) == EnumDoorHalf.UPPER ? Items.AIR : item();
    }

    @Override
    public ItemStack getItem(World w, BlockPos pos, IBlockState state) { return new ItemStack(item()); }

    /** the door item is an ItemDoor (not an ItemBlock), so Item.getItemFromBlock would give air */
    Item item() { return Item.REGISTRY.getObject(this.getRegistryName()); }
}
