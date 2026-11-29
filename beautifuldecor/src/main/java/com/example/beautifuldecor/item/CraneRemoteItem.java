package com.example.beautifuldecor.item;

import com.example.beautifuldecor.entity.CraneOps;
import com.example.beautifuldecor.entity.PickupEntity;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CraneRemoteItem extends Item {
   private static final double RANGE = 40.0;

   public CraneRemoteItem() {
      super(new Properties().stacksTo(1));
   }

   @Nullable
   private static PickupEntity findCrane(Player player, Level level) {
      if (player.getVehicle() instanceof PickupEntity p && p.isCrane()) {
         return p;
      } else {
         PickupEntity best = null;
         double bestD = 1600.0;

         for (PickupEntity p : level.getEntitiesOfClass(PickupEntity.class, player.getBoundingBox().inflate(40.0), PickupEntity::isCrane)) {
            double d = p.distanceToSqr(player);
            if (d < bestD) {
               bestD = d;
               best = p;
            }
         }

         return best;
      }
   }

   @Nullable
   private static Entity aimed(Player player, PickupEntity crane) {
      Vec3 from = player.getEyePosition();
      Vec3 look = player.getLookAngle();
      Vec3 to = from.add(look.scale(40.0));
      AABB box = player.getBoundingBox().expandTowards(look.scale(40.0)).inflate(4.0);
      Entity best = null;
      double bestD = 1.7976931348623157E308;

      for (Entity e : player.level().getEntities(player, box, ex -> CraneOps.isTarget(crane, ex) && ex != player.getVehicle())) {
         Optional<Vec3> hit = e.getBoundingBox().inflate(1.0).clip(from, to);
         if (hit.isPresent()) {
            double d = hit.get().distanceToSqr(from);
            if (d < bestD) {
               bestD = d;
               best = e;
            }
         } else if (e.getBoundingBox().inflate(1.0).contains(from)) {
            best = e;
            bestD = 0.0;
         }
      }

      return best;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide && level instanceof ServerLevel) {
         PickupEntity crane = findCrane(player, level);
         if (crane == null) {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.crane.none"), true);
            return InteractionResultHolder.fail(stack);
         } else if (!player.isSecondaryUseActive() && crane.craneJob == null) {
            Entity target = aimed(player, crane);
            if (target == null) {
               player.displayClientMessage(Component.translatable("message.beautifuldecor.crane.aim"), true);
               return InteractionResultHolder.fail(stack);
            } else {
               CraneOps.start(crane, target, player);
               player.getCooldowns().addCooldown(this, 10);
               return InteractionResultHolder.success(stack);
            }
         } else {
            if (crane.craneJob != null) {
               boolean tow = crane.craneJob.kind == CraneOps.Kind.TOW;
               CraneOps.release(crane);
               player.displayClientMessage(Component.translatable(tow ? "message.beautifuldecor.crane.released" : "message.beautifuldecor.crane.cancelled"), true);
            } else {
               player.displayClientMessage(Component.translatable("message.beautifuldecor.crane.idle"), true);
            }

            player.getCooldowns().addCooldown(this, 10);
            return InteractionResultHolder.success(stack);
         }
      } else {
         return InteractionResultHolder.success(stack);
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.beautifuldecor.crane_remote.tip1"));
      tooltip.add(Component.translatable("item.beautifuldecor.crane_remote.tip2"));
   }
}
