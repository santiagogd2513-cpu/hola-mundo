package com.example.beautifuldecor.event;

import com.example.beautifuldecor.block.FreightRailBlock;
import com.example.beautifuldecor.block.WideCurves;
import com.example.beautifuldecor.block.WideRailBlock;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public class WideCurveEvents {
   @SubscribeEvent
   public static void onRightClick(RightClickBlock event) {
      if (event.getHand() == InteractionHand.MAIN_HAND && event.getFace() == Direction.UP) {
         ItemStack held = event.getItemStack();
         if (held.m_41720_() instanceof BlockItem bi && bi.m_40614_() instanceof FreightRailBlock railItem) {
            Block target = event.getLevel().m_8055_(event.getPos()).m_60734_();
            boolean curveTarget = target instanceof FreightRailBlock || target instanceof WideRailBlock;
            if (curveTarget) {
               if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ServerPlayer player) {
                  if (WideCurves.use(level, player, event.getPos(), railItem.family(), player.m_6144_())) {
                     event.setCanceled(true);
                     event.setCancellationResult(InteractionResult.SUCCESS);
                  }
               } else if (event.getLevel().f_46443_) {
                  boolean curve = target instanceof WideRailBlock
                     || target instanceof FreightRailBlock && FreightRailBlock.pathShape(event.getLevel().m_8055_(event.getPos())).curve;
                  if (curve) {
                     event.setCanceled(true);
                     event.setCancellationResult(InteractionResult.SUCCESS);
                  }
               }
            }
         }
      }
   }
}
