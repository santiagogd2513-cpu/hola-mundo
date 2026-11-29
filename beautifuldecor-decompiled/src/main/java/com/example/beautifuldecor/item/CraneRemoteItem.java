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
      super(new Properties().m_41487_(1));
   }

   @Nullable
   private static PickupEntity findCrane(Player player, Level level) {
      if (player.m_20202_() instanceof PickupEntity p && p.isCrane()) {
         return p;
      } else {
         PickupEntity best = null;
         double bestD = 1600.0;

         for (PickupEntity p : level.m_6443_(PickupEntity.class, player.m_20191_().m_82400_(40.0), PickupEntity::isCrane)) {
            double d = p.m_20280_(player);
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
      Vec3 from = player.m_146892_();
      Vec3 look = player.m_20154_();
      Vec3 to = from.m_82549_(look.m_82490_(40.0));
      AABB box = player.m_20191_().m_82369_(look.m_82490_(40.0)).m_82400_(4.0);
      Entity best = null;
      double bestD = 1.7976931348623157E308;

      for (Entity e : player.m_9236_().m_6249_(player, box, ex -> CraneOps.isTarget(crane, ex) && ex != player.m_20202_())) {
         Optional<Vec3> hit = e.m_20191_().m_82400_(1.0).m_82371_(from, to);
         if (hit.isPresent()) {
            double d = hit.get().m_82557_(from);
            if (d < bestD) {
               bestD = d;
               best = e;
            }
         } else if (e.m_20191_().m_82400_(1.0).m_82390_(from)) {
            best = e;
            bestD = 0.0;
         }
      }

      return best;
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (!level.f_46443_ && level instanceof ServerLevel) {
         PickupEntity crane = findCrane(player, level);
         if (crane == null) {
            player.m_5661_(Component.m_237115_("message.beautifuldecor.crane.none"), true);
            return InteractionResultHolder.m_19100_(stack);
         } else if (!player.m_36341_() && crane.craneJob == null) {
            Entity target = aimed(player, crane);
            if (target == null) {
               player.m_5661_(Component.m_237115_("message.beautifuldecor.crane.aim"), true);
               return InteractionResultHolder.m_19100_(stack);
            } else {
               CraneOps.start(crane, target, player);
               player.m_36335_().m_41524_(this, 10);
               return InteractionResultHolder.m_19090_(stack);
            }
         } else {
            if (crane.craneJob != null) {
               boolean tow = crane.craneJob.kind == CraneOps.Kind.TOW;
               CraneOps.release(crane);
               player.m_5661_(Component.m_237115_(tow ? "message.beautifuldecor.crane.released" : "message.beautifuldecor.crane.cancelled"), true);
            } else {
               player.m_5661_(Component.m_237115_("message.beautifuldecor.crane.idle"), true);
            }

            player.m_36335_().m_41524_(this, 10);
            return InteractionResultHolder.m_19090_(stack);
         }
      } else {
         return InteractionResultHolder.m_19090_(stack);
      }
   }

   public void m_7373_(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.m_237115_("item.beautifuldecor.crane_remote.tip1"));
      tooltip.add(Component.m_237115_("item.beautifuldecor.crane_remote.tip2"));
   }
}
