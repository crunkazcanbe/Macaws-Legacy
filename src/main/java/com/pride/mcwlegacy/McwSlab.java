package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/** 1.13-style slab (bottom / top / double in one block) so Macaw's slab blockstates fit unchanged */
public class McwSlab extends Block {
    public enum Type implements IStringSerializable {
        BOTTOM, TOP, DOUBLE;
        @Override public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);
    static final AxisAlignedBB LOW = new AxisAlignedBB(0, 0, 0, 1, 0.5, 1), HIGH = new AxisAlignedBB(0, 0.5, 0, 1, 1, 1);

    public McwSlab(Spec s) {
        super(s.material());
        this.setSoundType(s.sound());
        s.apply(this);
        this.useNeighborBrightness = true;
        this.setDefaultState(blockState.getBaseState().withProperty(TYPE, Type.BOTTOM));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, TYPE); }
    @Override public int getMetaFromState(IBlockState s) { return s.getValue(TYPE).ordinal(); }
    @Override public IBlockState getStateFromMeta(int m) { return getDefaultState().withProperty(TYPE, Type.values()[Math.min(2, m)]); }
    @Override public int damageDropped(IBlockState s) { return 0; }
    @Override public int quantityDropped(IBlockState s, int fortune, Random r) { return s.getValue(TYPE) == Type.DOUBLE ? 2 : 1; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        boolean top = side == EnumFacing.DOWN || (side != EnumFacing.UP && hy > 0.5F);
        return getDefaultState().withProperty(TYPE, top ? Type.TOP : Type.BOTTOM);
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) {
        switch (s.getValue(TYPE)) { case TOP: return HIGH; case DOUBLE: return FULL_BLOCK_AABB; default: return LOW; }
    }
    @Override public boolean isOpaqueCube(IBlockState s) { return s.getValue(TYPE) == Type.DOUBLE; }
    @Override public boolean isFullCube(IBlockState s) { return s.getValue(TYPE) == Type.DOUBLE; }
    @Override public boolean isTopSolid(IBlockState s) { return s.getValue(TYPE) != Type.BOTTOM; }

    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) {
        Type t = s.getValue(TYPE);
        return t == Type.DOUBLE || (f == EnumFacing.UP && t == Type.TOP) || (f == EnumFacing.DOWN && t == Type.BOTTOM) ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    @Override public boolean doesSideBlockRendering(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) {
        Type t = s.getValue(TYPE);
        return t == Type.DOUBLE || (f == EnumFacing.UP && t == Type.TOP) || (f == EnumFacing.DOWN && t == Type.BOTTOM);
    }
}
