package com.example.beautifuldecor.item;

import com.example.beautifuldecor.block.entity.FuelPumpBlockEntity;
import com.example.beautifuldecor.entity.FuelVehicle;
import com.example.beautifuldecor.entity.HoseEntity;
import com.example.beautifuldecor.entity.HoseTarget;
import com.example.beautifuldecor.init.ModFluids;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

public class PumpNozzleItem extends Item {
   private static final String TAG_PUMP = "Pump";
   private static final String TAG_TANKER = "Tanker";
   private static final String TAG_DIM = "Dim";
   private final Supplier<Fluid> fluid;

   public PumpNozzleItem(Supplier<Fluid> fluid) {
      super(new Properties().stacksTo(1));
      this.fluid = fluid;
   }

   public Fluid fluid() {
      return this.fluid.get();
   }

   public static ItemStack create(Item item, BlockPos pump, Level level) {
      ItemStack stack = new ItemStack(item);
      stack.getOrCreateTag().putLong("Pump", pump.asLong());
      stack.getOrCreateTag().putString("Dim", level.dimension().location().toString());
      return stack;
   }

   public static ItemStack createFromTanker(Item item, Entity tanker) {
      ItemStack stack = new ItemStack(item);
      stack.getOrCreateTag().putUUID("Tanker", tanker.getUUID());
      stack.getOrCreateTag().putString("Dim", tanker.level().dimension().location().toString());
      return stack;
   }

   @Nullable
   private PumpNozzleItem.Source sourceOf(ItemStack stack, Level level) {
      if (!stack.hasTag() || !level.dimension().location().toString().equals(stack.getTag().getString("Dim"))) {
         return null;
      } else if (stack.getTag().hasUUID("Tanker")) {
         if (level instanceof ServerLevel sl) {
            Entity e = sl.getEntity(stack.getTag().getUUID("Tanker"));
            return e instanceof HoseTarget t && !e.isRemoved() ? new PumpNozzleItem.Source(t, t.hosePort(1.0F), null, e, 12.0) : null;
         } else {
            return null;
         }
      } else if (!stack.getTag().contains("Pump")) {
         return null;
      } else {
         BlockPos pos = BlockPos.of(stack.getTag().getLong("Pump"));
         if (!level.hasChunkAt(pos)) {
            return null;
         } else {
            return level.getBlockEntity(pos) instanceof FuelPumpBlockEntity pump ? new PumpNozzleItem.Source(pump, Vec3.atCenterOf(pos), pump, null, 8.0) : null;
         }
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
      if (!level.isClientSide) {
         PumpNozzleItem.Source src = this.sourceOf(stack, level);
         if (src == null || holder.position().distanceTo(src.anchor()) > src.reach()) {
            stack.setCount(0);
            if (holder instanceof Player player) {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_back"), true);
            }
         }
      }
   }

   public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
      entity.discard();
      return true;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (player.isShiftKeyDown()) {
         if (!level.isClientSide) {
            held.shrink(1);
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_back"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F);
         }

         return InteractionResultHolder.sidedSuccess(ItemStack.EMPTY, level.isClientSide);
      } else {
         return InteractionResultHolder.pass(held);
      }
   }

   public static InteractionResult onTarget(Player player, InteractionHand hand, ItemStack held, Entity target) {
      if (target.level() instanceof ServerLevel sl) {
         PumpNozzleItem item = (PumpNozzleItem)held.getItem();
         PumpNozzleItem.Source src = item.sourceOf(held, sl);
         if (src == null) {
            held.shrink(1);
            player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_back"), true);
            return InteractionResult.CONSUME;
         } else {
            Fluid fluid = item.fluid();
            Component name = fluid.getFluidType().getDescription();
            if (target instanceof FuelVehicle vehicle && vehicle.acceptsHose()) {
               FluidStack probe = new FluidStack(fluid, 1);
               if (!vehicle.hoseAccepts(probe)) {
                  player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_wrong_fuel", new Object[]{name}), true);
                  return InteractionResult.CONSUME;
               } else if (vehicle.hoseFill(probe, true) <= 0) {
                  player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_trailer_full"), true);
                  return InteractionResult.CONSUME;
               } else if (src.target().hoseDrainFluid(fluid, 1, true).isEmpty()) {
                  player.displayClientMessage(
                     Component.translatable(src.pump() != null ? "hud.beautifuldecor.pump_no_fuel" : "hud.beautifuldecor.tanker_no_fuel", new Object[]{name}),
                     true
                  );
                  return InteractionResult.CONSUME;
               } else {
                  Vec3 anchor = src.pump() != null ? src.pump().holster(fluid == ModFluids.DIESEL.get()) : src.anchor();
                  if (vehicle.hosePort(1.0F).distanceTo(anchor) > src.reach()) {
                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_too_far", new Object[]{(int)src.reach()}), true);
                     return InteractionResult.CONSUME;
                  } else {
                     if (src.pump() != null) {
                        HoseEntity.connectPump(sl, src.pump(), target, fluid);
                     } else {
                        HoseEntity.connectTrailerNozzle(sl, src.tanker(), target, fluid);
                     }

                     held.shrink(1);
                     player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_started", new Object[]{name}), true);
                     return InteractionResult.CONSUME;
                  }
               }
            } else {
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.hose_not_tank"), true);
               return InteractionResult.CONSUME;
            }
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   private record Source(HoseTarget target, Vec3 anchor, @Nullable FuelPumpBlockEntity pump, @Nullable Entity tanker, double reach) {
   }
}
