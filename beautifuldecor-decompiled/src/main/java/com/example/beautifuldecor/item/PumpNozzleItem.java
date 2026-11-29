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
      super(new Properties().m_41487_(1));
      this.fluid = fluid;
   }

   public Fluid fluid() {
      return this.fluid.get();
   }

   public static ItemStack create(Item item, BlockPos pump, Level level) {
      ItemStack stack = new ItemStack(item);
      stack.m_41784_().m_128356_("Pump", pump.m_121878_());
      stack.m_41784_().m_128359_("Dim", level.m_46472_().m_135782_().toString());
      return stack;
   }

   public static ItemStack createFromTanker(Item item, Entity tanker) {
      ItemStack stack = new ItemStack(item);
      stack.m_41784_().m_128362_("Tanker", tanker.m_20148_());
      stack.m_41784_().m_128359_("Dim", tanker.m_9236_().m_46472_().m_135782_().toString());
      return stack;
   }

   @Nullable
   private PumpNozzleItem.Source sourceOf(ItemStack stack, Level level) {
      if (!stack.m_41782_() || !level.m_46472_().m_135782_().toString().equals(stack.m_41783_().m_128461_("Dim"))) {
         return null;
      } else if (stack.m_41783_().m_128403_("Tanker")) {
         if (level instanceof ServerLevel sl) {
            Entity e = sl.m_8791_(stack.m_41783_().m_128342_("Tanker"));
            return e instanceof HoseTarget t && !e.m_213877_() ? new PumpNozzleItem.Source(t, t.hosePort(1.0F), null, e, 12.0) : null;
         } else {
            return null;
         }
      } else if (!stack.m_41783_().m_128441_("Pump")) {
         return null;
      } else {
         BlockPos pos = BlockPos.m_122022_(stack.m_41783_().m_128454_("Pump"));
         if (!level.m_46805_(pos)) {
            return null;
         } else {
            return level.m_7702_(pos) instanceof FuelPumpBlockEntity pump ? new PumpNozzleItem.Source(pump, Vec3.m_82512_(pos), pump, null, 8.0) : null;
         }
      }
   }

   public void m_6883_(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
      if (!level.f_46443_) {
         PumpNozzleItem.Source src = this.sourceOf(stack, level);
         if (src == null || holder.m_20182_().m_82554_(src.anchor()) > src.reach()) {
            stack.m_41764_(0);
            if (holder instanceof Player player) {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_nozzle_back"), true);
            }
         }
      }
   }

   public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
      entity.m_146870_();
      return true;
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack held = player.m_21120_(hand);
      if (player.m_6144_()) {
         if (!level.f_46443_) {
            held.m_41774_(1);
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_nozzle_back"), true);
            level.m_5594_(null, player.m_20183_(), SoundEvents.f_11794_, SoundSource.PLAYERS, 0.8F, 1.2F);
         }

         return InteractionResultHolder.m_19092_(ItemStack.f_41583_, level.f_46443_);
      } else {
         return InteractionResultHolder.m_19098_(held);
      }
   }

   public static InteractionResult onTarget(Player player, InteractionHand hand, ItemStack held, Entity target) {
      if (target.m_9236_() instanceof ServerLevel sl) {
         PumpNozzleItem item = (PumpNozzleItem)held.m_41720_();
         PumpNozzleItem.Source src = item.sourceOf(held, sl);
         if (src == null) {
            held.m_41774_(1);
            player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_nozzle_back"), true);
            return InteractionResult.CONSUME;
         } else {
            Fluid fluid = item.fluid();
            Component name = fluid.getFluidType().getDescription();
            if (target instanceof FuelVehicle vehicle && vehicle.acceptsHose()) {
               FluidStack probe = new FluidStack(fluid, 1);
               if (!vehicle.hoseAccepts(probe)) {
                  player.m_5661_(Component.m_237110_("hud.beautifuldecor.pump_wrong_fuel", new Object[]{name}), true);
                  return InteractionResult.CONSUME;
               } else if (vehicle.hoseFill(probe, true) <= 0) {
                  player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_trailer_full"), true);
                  return InteractionResult.CONSUME;
               } else if (src.target().hoseDrainFluid(fluid, 1, true).isEmpty()) {
                  player.m_5661_(
                     Component.m_237110_(src.pump() != null ? "hud.beautifuldecor.pump_no_fuel" : "hud.beautifuldecor.tanker_no_fuel", new Object[]{name}),
                     true
                  );
                  return InteractionResult.CONSUME;
               } else {
                  Vec3 anchor = src.pump() != null ? src.pump().holster(fluid == ModFluids.DIESEL.get()) : src.anchor();
                  if (vehicle.hosePort(1.0F).m_82554_(anchor) > src.reach()) {
                     player.m_5661_(Component.m_237110_("hud.beautifuldecor.hose_too_far", new Object[]{(int)src.reach()}), true);
                     return InteractionResult.CONSUME;
                  } else {
                     if (src.pump() != null) {
                        HoseEntity.connectPump(sl, src.pump(), target, fluid);
                     } else {
                        HoseEntity.connectTrailerNozzle(sl, src.tanker(), target, fluid);
                     }

                     held.m_41774_(1);
                     player.m_5661_(Component.m_237110_("hud.beautifuldecor.pump_started", new Object[]{name}), true);
                     return InteractionResult.CONSUME;
                  }
               }
            } else {
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.hose_not_tank"), true);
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
