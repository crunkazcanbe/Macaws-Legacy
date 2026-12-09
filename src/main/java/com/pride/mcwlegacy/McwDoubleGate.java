package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * DoubleGate (metal fence gates, curved gates): stackable gate panels; "fencepart" = bottom when another one sits on top;
 * clicking one opens every touching panel with the same facing (3x3x3 flood like the 1.20 code). No redstone (none upstream).
 */
public class McwDoubleGate extends Block {
    public enum Part implements IStringSerializable {
        BOTTOM, TOP;
        @Override public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final PropertyEnum<Part> PART = PropertyEnum.create("fencepart", Part.class);
    public static final PropertyEnum<BlockDoor.EnumHingePosition> HINGE = BlockDoor.HINGE;
    public static final PropertyBool OPEN = PropertyBool.create("open");
    static final AxisAlignedBB EE = McwDoor.box(0, 0, 7, 16, 16, 9), NN = McwDoor.box(7, 0, 0, 9, 16, 16);
    static final AxisAlignedBB EE_C = McwDoor.box(0, 0, 7, 16, 24, 9), NN_C = McwDoor.box(7, 0, 0, 9, 24, 16);

    public McwDoubleGate(Spec s) {
        super(s.material());
        this.setSoundType(s.sound());
        s.apply(this);
        this.setDefaultState(blockState.getBaseState().withProperty(BlockHorizontal.FACING, EnumFacing.NORTH).withProperty(PART, Part.TOP)
                .withProperty(OPEN, false).withProperty(HINGE, BlockDoor.EnumHingePosition.LEFT));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, BlockHorizontal.FACING, PART, OPEN, HINGE); }

    @Override public int getMetaFromState(IBlockState s) {
        return s.getValue(BlockHorizontal.FACING).getHorizontalIndex() | (s.getValue(OPEN) ? 4 : 0) | (s.getValue(HINGE) == BlockDoor.EnumHingePosition.RIGHT ? 8 : 0);
    }

    @Override public IBlockState getStateFromMeta(int m) {
        return getDefaultState().withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(m & 3)).withProperty(OPEN, (m & 4) != 0)
                .withProperty(HINGE, (m & 8) != 0 ? BlockDoor.EnumHingePosition.RIGHT : BlockDoor.EnumHingePosition.LEFT);
    }

    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        return s.withProperty(PART, w.getBlockState(pos.up()).getBlock() == this ? Part.BOTTOM : Part.TOP);
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) {
        return s.getValue(BlockHorizontal.FACING).getAxis() == EnumFacing.Axis.X ? NN : EE;
    }

    @Nullable @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) {
        if (s.getValue(OPEN)) return NULL_AABB;
        return s.getValue(BlockHorizontal.FACING).getAxis() == EnumFacing.Axis.X ? NN_C : EE_C;
    }

    @Override public boolean isOpaqueCube(IBlockState s) { return false; }
    @Override public boolean isFullCube(IBlockState s) { return false; }
    @Override public boolean isPassable(IBlockAccess w, BlockPos p) { return w.getBlockState(p).getValue(OPEN); }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return BlockFaceShape.UNDEFINED; }
    @Override public EnumPushReaction getMobilityFlag(IBlockState s) { return EnumPushReaction.DESTROY; }
    @SideOnly(Side.CLIENT) @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        EnumFacing d = placer.getHorizontalFacing();
        int j = d.getFrontOffsetX(), k = d.getFrontOffsetZ();
        boolean right = j < 0 && hz < 0.5F || j > 0 && hz > 0.5F || k < 0 && hx > 0.5F || k > 0 && hx < 0.5F;
        return getDefaultState().withProperty(BlockHorizontal.FACING, d)
                .withProperty(HINGE, right ? BlockDoor.EnumHingePosition.RIGHT : BlockDoor.EnumHingePosition.LEFT);
    }

    /** a panel stacked on another takes its hinge */
    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState s, EntityLivingBase placer, ItemStack stack) {
        IBlockState below = w.getBlockState(pos.down());
        if (below.getBlock() == this) w.setBlockState(pos, s.withProperty(HINGE, below.getValue(HINGE)), 3);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (p.getHeldItem(hand).getItem() == Item.getItemFromBlock(this)) return false;   // lets you stack another panel on top
        if (!w.isRemote) {
            boolean open = !s.getValue(OPEN);
            flood(w, pos, open, s.getValue(BlockHorizontal.FACING), 0);
            w.playSound(null, pos, open ? SoundEvents.BLOCK_FENCE_GATE_OPEN : SoundEvents.BLOCK_FENCE_GATE_CLOSE, SoundCategory.BLOCKS, 1F, 1F);
        }
        return true;
    }

    private void flood(World w, BlockPos pos, boolean open, EnumFacing dir, int depth) {
        IBlockState s = w.getBlockState(pos);
        if (depth > 64 || s.getBlock() != this || s.getValue(OPEN) == open || s.getValue(BlockHorizontal.FACING) != dir) return;
        w.setBlockState(pos, s.withProperty(OPEN, open), 3);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++)
            flood(w, pos.add(x, y, z), open, dir, depth + 1);
    }

    @Override public IBlockState withRotation(IBlockState s, Rotation r) { return s.withProperty(BlockHorizontal.FACING, r.rotate(s.getValue(BlockHorizontal.FACING))); }
    @Override public IBlockState withMirror(IBlockState s, Mirror m) { return s.withRotation(m.toRotation(s.getValue(BlockHorizontal.FACING))); }
}
