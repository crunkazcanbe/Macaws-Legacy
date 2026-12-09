package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** PathBlock: a 1-pixel paving layer you lay on the ground (Macaw's pavings / plank paths) */
public class McwPath extends Block {
    static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0.01 / 16, 0, 1, 0.99 / 16, 1);

    public McwPath(Spec s) {
        super(s.material());
        this.setSoundType(s.sound());
        s.apply(this);
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) { return SHAPE; }
    @Override public boolean isOpaqueCube(IBlockState s) { return false; }
    @Override public boolean isFullCube(IBlockState s) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) {
        return f == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public net.minecraft.util.BlockRenderLayer getBlockLayer() { return net.minecraft.util.BlockRenderLayer.CUTOUT; }
    @Override public boolean doesSideBlockRendering(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return f == EnumFacing.DOWN; }

    /** FacingPathBlock: plank paths and "dumble" pavings face along the player's view (clockwise, like 1.20) */
    public static class Facing extends McwPath {
        public Facing(Spec s) {
            super(s);
            this.setDefaultState(blockState.getBaseState().withProperty(BlockHorizontal.FACING, EnumFacing.NORTH));
        }

        @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, BlockHorizontal.FACING); }
        @Override public int getMetaFromState(IBlockState s) { return s.getValue(BlockHorizontal.FACING).getHorizontalIndex(); }
        @Override public IBlockState getStateFromMeta(int m) { return getDefaultState().withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(m)); }

        @Override
        public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
            return getDefaultState().withProperty(BlockHorizontal.FACING, placer.getHorizontalFacing().rotateY());
        }

        @Override public IBlockState withRotation(IBlockState s, Rotation r) { return s.withProperty(BlockHorizontal.FACING, r.rotate(s.getValue(BlockHorizontal.FACING))); }
    }
}
