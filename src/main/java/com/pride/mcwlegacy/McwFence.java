package com.pride.mcwlegacy;

import net.minecraft.block.BlockFence;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * FenceBlock family: picket/stockade/horse/... fences, modern/railing/pillar/grass-topped walls (Macaw makes them fences),
 * hedges (FenceHitbox: leaves, wide post outline), wired fences (2 damage on touch) and the iron cheval de frise (4 damage).
 */
public class McwFence extends BlockFence {
    final Spec spec;
    final float damage;
    static final AxisAlignedBB HEDGE_POST = McwDoor.box(4, 0, 4, 12, 16, 12);

    public McwFence(Spec s) {
        super(s.material(), s.material().getMaterialMapColor());
        this.spec = s;
        this.damage = "wired".equals(s.kind) ? 2F : "wired4".equals(s.kind) ? 4F : 0F;
        this.setSoundType(s.sound());
        s.apply(this);
        if ("hedge".equals(s.kind)) this.setLightOpacity(1);
    }

    /** FenceHitbox: hedge outline = 8 px post + 6 px wide arms, full block high */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
        if (!"hedge".equals(spec.kind)) return super.getBoundingBox(state, w, pos);
        IBlockState a = state.getActualState(w, pos);
        double x0 = a.getValue(WEST) ? 0 : 4 / 16D, x1 = a.getValue(EAST) ? 1 : 12 / 16D;
        double z0 = a.getValue(NORTH) ? 0 : 4 / 16D, z1 = a.getValue(SOUTH) ? 1 : 12 / 16D;
        return new AxisAlignedBB(x0, 0, z0, x1, 1, z1);
    }

    @Override
    public void onEntityCollidedWithBlock(World w, BlockPos pos, IBlockState state, Entity e) {
        if (damage > 0 && !w.isRemote) e.attackEntityFrom(DamageSource.CACTUS, damage);
    }

    @Override
    public boolean isOpaqueCube(IBlockState s) { return false; }

    @SideOnly(Side.CLIENT)
    @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT_MIPPED; }
}
