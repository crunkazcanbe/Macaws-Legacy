package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockWall;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * MetalFence / MetalFenceMiddle: stackable wrought-iron fences. "fencepart" = top when nothing of the same fence is above,
 * middle (MetalFenceMiddle only) when the same fence is above and below, else bottom. Connects to solid faces, fences,
 * walls, gates and Macaw's double gates.
 */
public class McwMetalFence extends Block {
    public enum Part implements IStringSerializable {
        TOP, MIDDLE, BOTTOM;
        @Override public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final PropertyEnum<Part> PART = PropertyEnum.create("fencepart", Part.class);
    public static final PropertyBool NORTH = PropertyBool.create("north"), SOUTH = PropertyBool.create("south"),
            EAST = PropertyBool.create("east"), WEST = PropertyBool.create("west");
    static final AxisAlignedBB POST = McwDoor.box(6, 0, 6, 10, 16, 10);
    final boolean middle;

    public McwMetalFence(Spec s) {
        super(s.material());
        this.middle = "metal_fence_middle".equals(s.kind);
        this.setSoundType(s.sound());
        s.apply(this);
        this.setDefaultState(blockState.getBaseState().withProperty(NORTH, false).withProperty(SOUTH, false).withProperty(EAST, false)
                .withProperty(WEST, false).withProperty(PART, Part.TOP));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, NORTH, SOUTH, EAST, WEST, PART); }
    @Override public int getMetaFromState(IBlockState s) { return 0; }

    boolean connects(IBlockAccess w, BlockPos pos, EnumFacing d) {
        BlockPos o = pos.offset(d);
        IBlockState s = w.getBlockState(o);
        Block b = s.getBlock();
        if (b == this || b instanceof McwMetalFence || b instanceof BlockFence || b instanceof BlockWall || b instanceof BlockFenceGate || b instanceof McwDoubleGate) return true;
        return !isExceptBlockForAttachWithPiston(b) && s.getBlockFaceShape(w, o, d.getOpposite()) == BlockFaceShape.SOLID;
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        boolean above = w.getBlockState(pos.up()).getBlock() == this, below = w.getBlockState(pos.down()).getBlock() == this;
        Part p = !above ? Part.TOP : (middle && below ? Part.MIDDLE : Part.BOTTOM);
        return s.withProperty(NORTH, connects(w, pos, EnumFacing.NORTH)).withProperty(SOUTH, connects(w, pos, EnumFacing.SOUTH))
                .withProperty(EAST, connects(w, pos, EnumFacing.EAST)).withProperty(WEST, connects(w, pos, EnumFacing.WEST)).withProperty(PART, p);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) {
        IBlockState a = s.getActualState(w, pos);
        return new AxisAlignedBB(a.getValue(WEST) ? 0 : 6 / 16D, 0, a.getValue(NORTH) ? 0 : 6 / 16D, a.getValue(EAST) ? 1 : 10 / 16D, 1, a.getValue(SOUTH) ? 1 : 10 / 16D);
    }

    /** 1.20 collision: post + arms, 24 px high */
    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB mask, List<AxisAlignedBB> out, @Nullable Entity e, boolean actual) {
        IBlockState a = s.getActualState(w, pos);
        addCollisionBoxToList(pos, mask, out, McwDoor.box(6, 0, 6, 10, 24, 10));
        if (a.getValue(NORTH)) addCollisionBoxToList(pos, mask, out, McwDoor.box(6, 0, 0, 10, 24, 6));
        if (a.getValue(SOUTH)) addCollisionBoxToList(pos, mask, out, McwDoor.box(6, 0, 10, 10, 24, 16));
        if (a.getValue(EAST)) addCollisionBoxToList(pos, mask, out, McwDoor.box(10, 0, 6, 16, 24, 10));
        if (a.getValue(WEST)) addCollisionBoxToList(pos, mask, out, McwDoor.box(0, 0, 6, 6, 24, 10));
    }

    @Override public boolean isOpaqueCube(IBlockState s) { return false; }
    @Override public boolean isFullCube(IBlockState s) { return false; }
    @Override public boolean isPassable(IBlockAccess w, BlockPos p) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) {
        return f.getAxis() == EnumFacing.Axis.Y ? BlockFaceShape.CENTER_SMALL : BlockFaceShape.MIDDLE_POLE_THIN;
    }
    @SideOnly(Side.CLIENT) @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT; }
}
