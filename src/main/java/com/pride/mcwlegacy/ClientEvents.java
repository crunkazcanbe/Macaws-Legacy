package com.pride.mcwlegacy;

import com.google.gson.Gson;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@Mod.EventBusSubscriber(value = Side.CLIENT, modid = MacawsLegacy.MODID)
public class ClientEvents {
    @SubscribeEvent
    public static void models(ModelRegistryEvent e) {
        for (Block b : MacawsLegacy.BLOCKS) {
            // vanilla-format blockstates: properties not named in a multipart "when" are simply ignored
            if (b instanceof BlockDoor) ModelLoader.setCustomStateMapper(b, new StateMap.Builder().ignore(BlockDoor.POWERED).build());
        }
        for (Item i : MacawsLegacy.ITEMS) ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
    }

    /** 1.13+ materials (cherry, crimson, deepslate, blackstone, mud ...) use the nearest 1.12 texture, tinted (tintindex 100+) */
    @SubscribeEvent
    public static void colors(ColorHandlerEvent.Item e) {
        int[] tints = new Gson().fromJson(new InputStreamReader(ClientEvents.class.getResourceAsStream("/assets/mcwlegacy/tints.json"), StandardCharsets.UTF_8), int[].class);
        Block[] bs = MacawsLegacy.BLOCKS.toArray(new Block[0]);
        e.getBlockColors().registerBlockColorHandler((s, w, p, t) -> t >= 100 && t - 100 < tints.length ? tints[t - 100] : -1, bs);
        e.getItemColors().registerItemColorHandler((st, t) -> t >= 100 && t - 100 < tints.length ? tints[t - 100] : -1, bs);
    }
}
