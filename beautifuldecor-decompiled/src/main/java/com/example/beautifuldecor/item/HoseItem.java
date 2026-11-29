package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.entity.FuelPumpBlockEntity;
import com.example.beautifuldecor.entity.FuelVehicle;
import com.example.beautifuldecor.entity.HoseEntity;
import com.example.beautifuldecor.entity.HoseTarget;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HoseItem extends Item {
   private static final String TAG_BARREL = "Barrel";
   private static final String TAG_TRAILER = "Trailer";

   public HoseItem(Properties properties) {
      super(properties);
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.m_21120_(hand);
      if (player.m_6144_() && held.m_41782_() && (held.m_41783_().m_128441_("Barrel") || held.m_41783_().m_128441_("Trailer"))) {
         if (!level.f_46443_) {
            held.m_41751_(null);
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_cleared"), true);
         }

         return InteractionResultHolder.m_19092_(held, level.f_46443_);
      } else {
         return InteractionResultHolder.m_19098_(held);
      }
   }

   private static boolean taken(ServerLevel sl, BlockPos pos) {
      return !sl.m_6443_(HoseEntity.class, new AABB(pos).m_82400_(2.0), h -> h.barrelPos().equals(pos) && !h.isPump()).isEmpty();
   }

   public static InteractionResult onBarrel(Player player, InteractionHand hand, ItemStack held, Level level, BlockPos pos) {
      if (!(level instanceof ServerLevel sl)) {
         return InteractionResult.SUCCESS;
      } else if (sl.m_7702_(pos) instanceof HoseTarget here) {
         boolean herePump = here instanceof FuelPumpBlockEntity;
         if (!herePump && taken(sl, pos)) {
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_barrel_taken"), true);
            return InteractionResult.CONSUME;
         } else if (held.m_41782_() && held.m_41783_().m_128403_("Trailer")) {
            Entity e = sl.m_8791_(held.m_41783_().m_128342_("Trailer"));
            if (e instanceof FuelVehicle && herePump) {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_use_nozzle"), true);
            } else if (e instanceof HoseTarget t && t.acceptsHose()) {
               connect(sl, player, held, pos, e);
            } else {
               held.m_41751_(null);
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_trailer_gone"), true);
            }

            return InteractionResult.CONSUME;
         } else {
            if (held.m_41782_() && held.m_41783_().m_128441_("Barrel")) {
               BlockPos other = BlockPos.m_122022_(held.m_41783_().m_128454_("Barrel"));
               if (!other.equals(pos)
                  && sl.m_46805_(other)
                  && sl.m_7702_(other) instanceof HoseTarget otherTarget
                  && (herePump || otherTarget instanceof FuelPumpBlockEntity)) {
                  if (!(otherTarget instanceof FuelPumpBlockEntity) && taken(sl, other)) {
                     held.m_41751_(null);
                     player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_barrel_taken"), true);
                     return InteractionResult.CONSUME;
                  } else if (Vec3.m_82512_(other).m_82554_(Vec3.m_82512_(pos)) > 16.0) {
                     held.m_41751_(null);
                     player.m_5661_(Component.m_237110_("hud.beautifuldecor.hose_too_far", new Object[]{16}), true);
                     return InteractionResult.CONSUME;
                  } else {
                     HoseEntity.connectBlocks(sl, other, pos);
                     if (!player.m_150110_().f_35937_) {
                        held.m_41774_(1);
                     } else {
                        held.m_41751_(null);
                     }

                     player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_connected"), true);
                     return InteractionResult.CONSUME;
                  }
               }
            }

            held.m_41784_().m_128473_("Trailer");
            held.m_41784_().m_128356_("Barrel", pos.m_121878_());
            player.m_5661_(Component.m_237115_(herePump ? "hud.beautifuldecor.hose_pump_set" : "hud.beautifuldecor.hose_barrel_set"), true);
            sl.m_5594_(null, pos, SoundEvents.f_11745_, SoundSource.BLOCKS, 0.8F, 1.1F);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public static InteractionResult onTarget(Player player, InteractionHand hand, ItemStack held, Entity trailer) {
      if (!(trailer.m_9236_() instanceof ServerLevel sl)) {
         return InteractionResult.SUCCESS;
      } else if (!(trailer instanceof HoseTarget target && target.acceptsHose())) {
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_not_tank"), true);
         return InteractionResult.CONSUME;
      } else if (held.m_41782_() && held.m_41783_().m_128441_("Barrel")) {
         BlockPos pos = BlockPos.m_122022_(held.m_41783_().m_128454_("Barrel"));
         if (sl.m_46805_(pos) && sl.m_7702_(pos) instanceof HoseTarget own) {
            boolean pump = own instanceof FuelPumpBlockEntity;
            if (pump && trailer instanceof FuelVehicle) {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_use_nozzle"), true);
            } else if (!pump && taken(sl, pos)) {
               held.m_41751_(null);
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_barrel_taken"), true);
            } else {
               connect(sl, player, held, pos, trailer);
            }
         } else {
            held.m_41751_(null);
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_barrel_gone"), true);
         }

         return InteractionResult.CONSUME;
      } else {
         UUID id = trailer.m_20148_();
         held.m_41784_().m_128473_("Barrel");
         held.m_41784_().m_128362_("Trailer", id);
         player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_trailer_set"), true);
         sl.m_6263_(null, trailer.m_20185_(), trailer.m_20186_(), trailer.m_20189_(), SoundEvents.f_11745_, SoundSource.NEUTRAL, 0.8F, 1.1F);
         return InteractionResult.CONSUME;
      }
   }

   private static void connect(ServerLevel sl, Player player, ItemStack held, BlockPos barrel, Entity trailer) {
      if (((HoseTarget)trailer).hosePort(1.0F).m_82554_(Vec3.m_82512_(barrel)) > 16.0) {
         held.m_41751_(null);
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.hose_too_far", new Object[]{16}), true);
      } else {
         HoseEntity.connect(sl, barrel, trailer);
         if (!player.m_150110_().f_35937_) {
            held.m_41774_(1);
         } else {
            held.m_41751_(null);
         }

         player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_connected"), true);
      }
   }
}
