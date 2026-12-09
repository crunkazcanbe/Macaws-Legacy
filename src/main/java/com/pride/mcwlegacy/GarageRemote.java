package com.pride.mcwlegacy;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Garage Remote (Macaw's Doors lang key garage_remote): sneak-use a garage door to pair; use anywhere (same dimension,
 *  up to 64 blocks) to open / close it. Unpaired: opens / closes the garage door you look at (up to 32 blocks, nearest within 2 of the hit). */
public class GarageRemote extends Item {
    public GarageRemote() {
        setRegistryName(MacawsLegacy.MODID, "garage_remote");
        setUnlocalizedName(MacawsLegacy.MODID + ".garage_remote");
        setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (!p.isSneaking() || !(w.getBlockState(pos).getBlock() instanceof McwGarage)) return EnumActionResult.PASS;
        if (!w.isRemote) {
            while (w.getBlockState(pos.up()).getBlock() instanceof McwGarage) pos = pos.up(); // pair the top part (it stays when open)
            NBTTagCompound t = new NBTTagCompound();
            t.setLong("Door", pos.toLong());
            t.setInteger("Dim", w.provider.getDimension());
            p.getHeldItem(hand).setTagCompound(t);
            p.sendStatusMessage(new TextComponentString(TextFormatting.GREEN + "Remote paired to the garage door at " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack st = p.getHeldItem(hand);
        if (p.isSneaking()) return new ActionResult<>(EnumActionResult.PASS, st);
        if (!w.isRemote) {
            BlockPos door = null;
            NBTTagCompound t = st.getTagCompound();
            if (t != null && t.hasKey("Door")) {
                BlockPos d = BlockPos.fromLong(t.getLong("Door"));
                if (t.getInteger("Dim") == w.provider.getDimension() && d.distanceSq(p.getPosition()) <= 64 * 64) door = d;
                else p.sendStatusMessage(new TextComponentString(TextFormatting.RED + "Out of range"), true);
            } else {
                net.minecraft.util.math.RayTraceResult r = w.rayTraceBlocks(p.getPositionEyes(1), p.getPositionEyes(1).add(p.getLookVec().scale(32)));
                if (r != null && r.typeOfHit == net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
                    door = r.getBlockPos();
                    // an open door is a thin strip under the ceiling: the ray often hits the wall behind -> nearest door within 2
                    if (!(w.getBlockState(door).getBlock() instanceof McwGarage)) {
                        BlockPos best = null;
                        for (BlockPos q : BlockPos.getAllInBox(door.add(-2, -2, -2), door.add(2, 2, 2)))
                            if (w.getBlockState(q).getBlock() instanceof McwGarage && (best == null || q.distanceSq(door) < best.distanceSq(door))) best = q.toImmutable();
                        door = best;
                    }
                }
            }
            if (door != null && w.isBlockLoaded(door) && w.getBlockState(door).getBlock() instanceof McwGarage)
                ((McwGarage) w.getBlockState(door).getBlock()).remoteToggle(w, door);
        }
        p.swingArm(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, st);
    }

    @Override
    public boolean hasEffect(ItemStack st) { return st.hasTagCompound() && st.getTagCompound().hasKey("Door"); }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack st, @Nullable World w, List<String> l, ITooltipFlag f) {
        if (st.hasTagCompound() && st.getTagCompound().hasKey("Door")) {
            BlockPos d = BlockPos.fromLong(st.getTagCompound().getLong("Door"));
            l.add(TextFormatting.GRAY + "Paired: " + d.getX() + " " + d.getY() + " " + d.getZ());
        } else l.add(TextFormatting.GRAY + "Sneak-use a garage door to pair it");
    }
}
