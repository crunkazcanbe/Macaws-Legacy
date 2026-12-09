package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * EngravedBlock (paving blocks: right-click with a pickaxe toggles "engraved", top sinks 1 px) and
 * FlattenedBlock (dirt/podzol/... path blocks: right-click with a shovel toggles "flattened"). The tool takes 1 damage.
 */
public class McwToggle extends Block {
    public static final PropertyBool ENGRAVED = PropertyBool.create("engraved"), FLATTENED = PropertyBool.create("flattened");
    static final AxisAlignedBB LOW = new AxisAlignedBB(0, 0, 0, 1, 15 / 16D, 1);
    final PropertyBool prop;
    final String tool;

    public McwToggle(Spec s) {
        super(s.material());
        this.prop = "engraved".equals(s.kind) ? ENGRAVED : FLATTENED;
        this.tool = prop == ENGRAVED ? "pickaxe" : "shovel";
        this.setSoundType(s.sound());
        s.apply(this);
        this.setDefaultState(blockState.getBaseState().withProperty(prop, false));
    }

    // createBlockState runs inside super(), before "prop" is set: register both, only one is ever used per block
    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, ENGRAVED, FLATTENED); }
    @Override public int getMetaFromState(IBlockState s) { return on(s) ? 1 : 0; }
    @Override public IBlockState getStateFromMeta(int m) { return getDefaultState().withProperty(prop, m == 1); }

    /** Block() calls isOpaqueCube before "prop" is assigned */
    boolean on(IBlockState s) { return prop != null && s.getValue(prop); }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) { return on(s) ? LOW : FULL_BLOCK_AABB; }
    @Override public boolean isOpaqueCube(IBlockState s) { return !on(s); }
    @Override public boolean isFullCube(IBlockState s) { return !on(s); }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) {
        return f == EnumFacing.UP && on(s) ? BlockFaceShape.UNDEFINED : BlockFaceShape.SOLID;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        ItemStack held = p.getHeldItem(hand);
        if (held.isEmpty() || !held.getItem().getToolClasses(held).contains(tool)) return false;
        if (!w.isRemote) {
            w.playSound(null, pos, prop == ENGRAVED ? SoundEvents.BLOCK_STONE_HIT : SoundEvents.ITEM_SHOVEL_FLATTEN, SoundCategory.BLOCKS, 1F, w.rand.nextFloat() * 0.1F + 0.9F);
            w.setBlockState(pos, s.cycleProperty(prop), 3);
            if (!p.capabilities.isCreativeMode) held.damageItem(1, p);
        }
        return true;
    }
}
