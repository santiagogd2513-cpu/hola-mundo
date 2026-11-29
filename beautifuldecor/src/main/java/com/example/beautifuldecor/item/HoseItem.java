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

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (player.isShiftKeyDown() && held.hasTag() && (held.getTag().contains("Barrel") || held.getTag().contains("Trailer"))) {
         if (!level.isClientSide) {
            held.setTag(null);
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_cleared"), true);
         }

         return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
      } else {
         return InteractionResultHolder.pass(held);
      }
   }

   private static boolean taken(ServerLevel sl, BlockPos pos) {
      return !sl.getEntitiesOfClass(HoseEntity.class, new AABB(pos).inflate(2.0), h -> h.barrelPos().equals(pos) && !h.isPump()).isEmpty();
   }

   public static InteractionResult onBarrel(Player player, InteractionHand hand, ItemStack held, Level level, BlockPos pos) {
      if (!(level instanceof ServerLevel sl)) {
         return InteractionResult.SUCCESS;
      } else if (sl.getBlockEntity(pos) instanceof HoseTarget here) {
         boolean herePump = here instanceof FuelPumpBlockEntity;
         if (!herePump && taken(sl, pos)) {
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_barrel_taken"), true);
            return InteractionResult.CONSUME;
         } else if (held.hasTag() && held.getTag().hasUUID("Trailer")) {
            Entity e = sl.getEntity(held.getTag().getUUID("Trailer"));
            if (e instanceof FuelVehicle && herePump) {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_use_nozzle"), true);
            } else if (e instanceof HoseTarget t && t.acceptsHose()) {
               connect(sl, player, held, pos, e);
            } else {
               held.setTag(null);
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_trailer_gone"), true);
            }

            return InteractionResult.CONSUME;
         } else {
            if (held.hasTag() && held.getTag().contains("Barrel")) {
               BlockPos other = BlockPos.of(held.getTag().getLong("Barrel"));
               if (!other.equals(pos)
                  && sl.hasChunkAt(other)
                  && sl.getBlockEntity(other) instanceof HoseTarget otherTarget
                  && (herePump || otherTarget instanceof FuelPumpBlockEntity)) {
                  if (!(otherTarget instanceof FuelPumpBlockEntity) && taken(sl, other)) {
                     held.setTag(null);
                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_barrel_taken"), true);
                     return InteractionResult.CONSUME;
                  } else if (Vec3.atCenterOf(other).distanceTo(Vec3.atCenterOf(pos)) > 16.0) {
                     held.setTag(null);
                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_too_far", new Object[]{16}), true);
                     return InteractionResult.CONSUME;
                  } else {
                     HoseEntity.connectBlocks(sl, other, pos);
                     if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                     } else {
                        held.setTag(null);
                     }

                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_connected"), true);
                     return InteractionResult.CONSUME;
                  }
               }
            }

            held.getOrCreateTag().remove("Trailer");
            held.getOrCreateTag().putLong("Barrel", pos.asLong());
            player.displayClientMessage(Component.translatable(herePump ? "hud.beautifuldecor.hose_pump_set" : "hud.beautifuldecor.hose_barrel_set"), true);
            sl.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public static InteractionResult onTarget(Player player, InteractionHand hand, ItemStack held, Entity trailer) {
      if (!(trailer.level() instanceof ServerLevel sl)) {
         return InteractionResult.SUCCESS;
      } else if (!(trailer instanceof HoseTarget target && target.acceptsHose())) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_not_tank"), true);
         return InteractionResult.CONSUME;
      } else if (held.hasTag() && held.getTag().contains("Barrel")) {
         BlockPos pos = BlockPos.of(held.getTag().getLong("Barrel"));
         if (sl.hasChunkAt(pos) && sl.getBlockEntity(pos) instanceof HoseTarget own) {
            boolean pump = own instanceof FuelPumpBlockEntity;
            if (pump && trailer instanceof FuelVehicle) {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_use_nozzle"), true);
            } else if (!pump && taken(sl, pos)) {
               held.setTag(null);
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_barrel_taken"), true);
            } else {
               connect(sl, player, held, pos, trailer);
            }
         } else {
            held.setTag(null);
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_barrel_gone"), true);
         }

         return InteractionResult.CONSUME;
      } else {
         UUID id = trailer.getUUID();
         held.getOrCreateTag().remove("Barrel");
         held.getOrCreateTag().putUUID("Trailer", id);
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_trailer_set"), true);
         sl.playSound(null, trailer.getX(), trailer.getY(), trailer.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 0.8F, 1.1F);
         return InteractionResult.CONSUME;
      }
   }

   private static void connect(ServerLevel sl, Player player, ItemStack held, BlockPos barrel, Entity trailer) {
      if (((HoseTarget)trailer).hosePort(1.0F).distanceTo(Vec3.atCenterOf(barrel)) > 16.0) {
         held.setTag(null);
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_too_far", new Object[]{16}), true);
      } else {
         HoseEntity.connect(sl, barrel, trailer);
         if (!player.getAbilities().instabuild) {
            held.shrink(1);
         } else {
            held.setTag(null);
         }

         player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_connected"), true);
      }
   }
}
