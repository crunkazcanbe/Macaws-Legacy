package com.pride.mcwlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.SoundType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** item classes: block item (tooltip + fuel), door item, slab item (merges into double), print (crafting ingredient) */
public final class McwItems {
    private McwItems() {}

    @SideOnly(Side.CLIENT)
    static void tip(Spec s, List<String> l) { if (s.tip != null) l.add(TextFormatting.GRAY + I18n.format(s.tip)); }

    public static class Block_ extends ItemBlock {
        final Spec spec;
        public Block_(Block b, Spec s) { super(b); this.spec = s; setRegistryName(b.getRegistryName()); }
        @Override public int getItemBurnTime(ItemStack st) { return spec.fuel > 0 ? spec.fuel : -1; }
        @SideOnly(Side.CLIENT) @Override public void addInformation(ItemStack st, @Nullable World w, List<String> l, ITooltipFlag f) { tip(spec, l); }
    }

    public static class Door extends ItemDoor {
        final Spec spec;
        public Door(Block b, Spec s) {
            super(b); this.spec = s;
            setRegistryName(b.getRegistryName()); setUnlocalizedName(b.getUnlocalizedName().substring(5)); setCreativeTab(b.getCreativeTabToDisplayOn());
        }
        @Override public int getItemBurnTime(ItemStack st) { return spec.fuel > 0 ? spec.fuel : -1; }
        @SideOnly(Side.CLIENT) @Override public void addInformation(ItemStack st, @Nullable World w, List<String> l, ITooltipFlag f) { tip(spec, l); }
        @Override public String getItemStackDisplayName(ItemStack st) { return net.minecraft.util.text.translation.I18n.translateToLocal("tile." + getUnlocalizedName().substring(5) + ".name"); }
    }

    public static class Print extends Item {
        final Spec spec;
        public Print(Spec s) {
            this.spec = s;
            setRegistryName(MacawsLegacy.MODID, s.name); setUnlocalizedName(MacawsLegacy.MODID + "." + s.name); setCreativeTab(MacawsLegacy.TABS.get(s.family));
        }
        @SideOnly(Side.CLIENT) @Override public void addInformation(ItemStack st, @Nullable World w, List<String> l, ITooltipFlag f) { tip(spec, l); }
    }

    /** a slab put onto the open half of the same slab makes it double (clicked face or the spot in front) */
    public static class Slab extends Block_ {
        public Slab(Block b, Spec s) { super(b, s); }

        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            IBlockState s = w.getBlockState(pos);
            if (s.getBlock() == this.block) {
                McwSlab.Type t = s.getValue(McwSlab.TYPE);
                if ((t == McwSlab.Type.BOTTOM && side == EnumFacing.UP) || (t == McwSlab.Type.TOP && side == EnumFacing.DOWN)) return merge(p, w, pos, hand, s);
            }
            BlockPos o = pos.offset(side);
            IBlockState os = w.getBlockState(o);
            if (os.getBlock() == this.block && os.getValue(McwSlab.TYPE) != McwSlab.Type.DOUBLE) return merge(p, w, o, hand, os);
            return super.onItemUse(p, w, pos, hand, side, hx, hy, hz);
        }

        private EnumActionResult merge(EntityPlayer p, World w, BlockPos pos, EnumHand hand, IBlockState s) {
            IBlockState d = s.withProperty(McwSlab.TYPE, McwSlab.Type.DOUBLE);
            if (!w.checkNoEntityCollision(d.getBoundingBox(w, pos).offset(pos))) return EnumActionResult.FAIL;
            if (!w.isRemote) {
                w.setBlockState(pos, d, 3);
                SoundType st = d.getBlock().getSoundType(d, w, pos, p);
                w.playSound(null, pos, st.getPlaceSound(), SoundCategory.BLOCKS, (st.getVolume() + 1F) / 2F, st.getPitch() * 0.8F);
                if (!p.capabilities.isCreativeMode) p.getHeldItem(hand).shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
    }
}
