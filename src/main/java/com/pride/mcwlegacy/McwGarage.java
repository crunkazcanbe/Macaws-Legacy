package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * GarageDoor (garage doors + portcullises): one block placed under a ceiling = the rolled-up "top".
 * Closing rolls MIDDLE parts down to the floor, opening removes them; neighbouring garage doors follow; redstone opens/closes.
 */
public class McwGarage extends Block {
    public enum Part implements IStringSerializable {
        TOP, MIDDLE;
        @Override public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    public static final PropertyBool OPEN = PropertyBool.create("open");
    static final AxisAlignedBB X = McwDoor.box(6, 0, 0, 10, 16, 16), Z = McwDoor.box(0, 0, 6, 16, 16, 10);

    public McwGarage(Spec s) {
        super(s.material());
        this.setSoundType(s.sound());
        s.apply(this);
        this.setDefaultState(blockState.getBaseState().withProperty(BlockHorizontal.FACING, EnumFacing.NORTH)
                .withProperty(OPEN, true).withProperty(PART, Part.TOP));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, BlockHorizontal.FACING, OPEN, PART); }

    @Override public int getMetaFromState(IBlockState s) {
        return s.getValue(BlockHorizontal.FACING).getHorizontalIndex() | (s.getValue(OPEN) ? 4 : 0) | (s.getValue(PART) == Part.MIDDLE ? 8 : 0);
    }

    @Override public IBlockState getStateFromMeta(int m) {
        return getDefaultState().withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(m & 3)).withProperty(OPEN, (m & 4) != 0)
                .withProperty(PART, (m & 8) != 0 ? Part.MIDDLE : Part.TOP);
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) {
        EnumFacing f = s.getValue(BlockHorizontal.FACING);
        return f != EnumFacing.WEST && f != EnumFacing.EAST ? X : Z;   // as in the 1.20 code (EAST box for N/S)
    }

    @Override public boolean isOpaqueCube(IBlockState s) { return false; }
    @Override public boolean isFullCube(IBlockState s) { return false; }
    @Override public boolean isPassable(IBlockAccess w, BlockPos p) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return BlockFaceShape.UNDEFINED; }
    @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        return getDefaultState().withProperty(BlockHorizontal.FACING, placer.getHorizontalFacing().rotateY());
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (p.getHeldItem(hand).getItem() == Item.getItemFromBlock(this)) return false;
        if (!w.isRemote) {
            toggle(w, pos, !s.getValue(OPEN), s.getValue(BlockHorizontal.FACING));
            w.playSound(null, pos, MacawsLegacy.GARAGE, SoundCategory.BLOCKS, 0.5F, w.rand.nextFloat() * 0.1F + 0.8F);
        }
        return true;
    }

    /** garage remote: flip the garage door at pos (any part of it) */
    public void remoteToggle(World w, BlockPos pos) {
        IBlockState s = w.getBlockState(pos);
        if (s.getBlock() != this) return;
        BlockPos top = pos;
        while (w.getBlockState(top.up()).getBlock() == this) top = top.up();
        toggle(w, top, !w.getBlockState(top).getValue(OPEN), s.getValue(BlockHorizontal.FACING));
        w.playSound(null, top, MacawsLegacy.GARAGE, SoundCategory.BLOCKS, 0.5F, w.rand.nextFloat() * 0.1F + 0.8F);
    }

    private void toggle(World w, BlockPos clicked, boolean open, EnumFacing facing) {
        BlockPos top = clicked;
        while (w.getBlockState(top.up()).getBlock() == this) top = top.up();
        IBlockState ts = w.getBlockState(top);
        if (ts.getBlock() != this) return;
        w.setBlockState(top, ts.withProperty(OPEN, open), 3);
        if (!open) {
            for (BlockPos c = top.down(); w.isAirBlock(c) && c.getY() > 0; c = c.down())
                w.setBlockState(c, getDefaultState().withProperty(BlockHorizontal.FACING, facing).withProperty(PART, Part.MIDDLE).withProperty(OPEN, false), 3);
        } else {
            for (BlockPos c = top.down(); w.getBlockState(c).getBlock() == this; c = c.down()) w.setBlockToAir(c);
        }
        for (EnumFacing d : EnumFacing.HORIZONTALS) {
            BlockPos a = top.offset(d);
            IBlockState as = w.getBlockState(a);
            if (as.getBlock() == this && as.getValue(OPEN) != open) toggle(w, a, open, as.getValue(BlockHorizontal.FACING));
        }
    }

    /** 1.20 keeps POWERED in the state; 1.12 has no meta bit left (facing+open+part), so the edge memory lives here */
    private static final java.util.Set<String> POWERED = new java.util.HashSet<>();

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (w.isRemote) return;
        boolean powered = w.isBlockPowered(pos) || w.isBlockPowered(pos.down());
        String key = w.provider.getDimension() + ":" + pos.toLong();
        if (powered != POWERED.contains(key)) {
            if (powered) POWERED.add(key); else POWERED.remove(key);
            if (s.getValue(OPEN) == powered) return;
            toggle(w, pos, powered, s.getValue(BlockHorizontal.FACING));
            w.playSound(null, pos, MacawsLegacy.GARAGE, SoundCategory.BLOCKS, 0.5F, w.rand.nextFloat() * 0.1F + 0.8F);
        }
    }

    @Override public Item getItemDropped(IBlockState s, Random r, int f) { return s.getValue(PART) == Part.TOP ? Item.getItemFromBlock(this) : Items.AIR; }
    @Override public int quantityDropped(Random r) { return 1; }
    @Override public ItemStack getItem(World w, BlockPos p, IBlockState s) { return new ItemStack(this); }

    @Override public IBlockState withRotation(IBlockState s, Rotation r) { return s.withProperty(BlockHorizontal.FACING, r.rotate(s.getValue(BlockHorizontal.FACING))); }
}
