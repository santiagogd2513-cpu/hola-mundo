package com.example.beautifuldecor.event;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Start;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "beautifuldecor",
   bus = Bus.FORGE
)
public class PoliceEvents {
   public static final String CUFFED = "beautifuldecor_cuffed";

   public static boolean isCuffed(Player p) {
      return p.getPersistentData().getBoolean("beautifuldecor_cuffed");
   }

   public static void setCuffed(Player p, boolean on) {
      if (on) {
         p.getPersistentData().putBoolean("beautifuldecor_cuffed", true);
      } else {
         p.getPersistentData().remove("beautifuldecor_cuffed");
      }
   }

   @SubscribeEvent
   public static void onUse(Start e) {
      if (e.getEntity() instanceof Player p && isCuffed(p)) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRightItem(RightClickItem e) {
      if (isCuffed(e.getEntity())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRightBlock(RightClickBlock e) {
      if (isCuffed(e.getEntity())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLeftBlock(LeftClickBlock e) {
      if (isCuffed(e.getEntity())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onEntity(EntityInteract e) {
      if (isCuffed(e.getEntity())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent e) {
      if (isCuffed(e.getEntity())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent e) {
      if (isCuffed(e.getPlayer())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent e) {
      if (e.getEntity() instanceof Player p && isCuffed(p)) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onClone(Clone e) {
      CompoundTag old = e.getOriginal().getPersistentData();
      if (old.getBoolean("beautifuldecor_cuffed")) {
         e.getEntity().getPersistentData().putBoolean("beautifuldecor_cuffed", true);
      }
   }
}
