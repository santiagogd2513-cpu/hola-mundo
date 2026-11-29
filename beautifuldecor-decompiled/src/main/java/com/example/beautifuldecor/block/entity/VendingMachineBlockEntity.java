package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.VendingMachineBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.init.ModSounds;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class VendingMachineBlockEntity extends BlockEntity {
   private static final int BUTTON_AT = 14;
   private static final int DISPENSE_AT = 22;
   private static final int DROP_AT = 37;
   private static final int MAX_ORDERS = 6;
   private int coins;
   private final List<VendingMachineBlockEntity.Order> orders = new ArrayList<>();

   public VendingMachineBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.VENDING_MACHINE.get(), pos, state);
   }

   public int coins() {
      return this.coins;
   }

   private void sound(SoundEvent event, float volume, float pitch) {
      if (this.f_58857_ != null) {
         this.f_58857_.m_5594_(null, this.f_58858_, event, SoundSource.BLOCKS, volume, pitch);
      }
   }

   public void buy(ServerPlayer player, int index) {
      if (this.m_58900_().m_60734_() instanceof VendingMachineBlock vm && this.f_58857_ != null) {
         List<VendingMachineBlock.Product> products = vm.products();
         if (index >= 0 && index < products.size()) {
            if (this.orders.size() >= 6) {
               player.m_5661_(Component.m_237115_("message.beautifuldecor.vending.busy"), true);
            } else {
               VendingMachineBlock.Product product = products.get(index);
               int have = 0;

               for (ItemStack s : player.m_150109_().f_35974_) {
                  if (s.m_150930_((Item)ModItems.COIN.get())) {
                     have += s.m_41613_();
                  }
               }

               if (have < product.price() && !player.m_150110_().f_35937_) {
                  this.sound((SoundEvent)ModSounds.VENDING_BUTTON.get(), 0.8F, 0.6F);
                  player.m_5661_(Component.m_237110_("message.beautifuldecor.vending.no_coins", new Object[]{product.price()}), true);
               } else {
                  if (!player.m_150110_().f_35937_) {
                     int left = product.price();

                     for (ItemStack sx : player.m_150109_().f_35974_) {
                        if (left > 0 && sx.m_150930_((Item)ModItems.COIN.get())) {
                           int take = Math.min(left, sx.m_41613_());
                           sx.m_41774_(take);
                           left -= take;
                        }
                     }
                  }

                  this.coins = this.coins + product.price();
                  this.orders.add(new VendingMachineBlockEntity.Order(new ItemStack((ItemLike)product.item().get()), 0));
                  this.sound((SoundEvent)ModSounds.VENDING_COIN.get(), 0.9F, 1.0F);
                  this.m_6596_();
               }
            }
         }
      }
   }

   public void collect(ServerPlayer player) {
      if (this.coins <= 0) {
         player.m_5661_(Component.m_237115_("message.beautifuldecor.vending.empty_box"), true);
      } else {
         int total = this.coins;
         this.coins = 0;

         while (total > 0) {
            int n = Math.min(64, total);
            total -= n;
            ItemStack out = new ItemStack((ItemLike)ModItems.COIN.get(), n);
            if (!player.m_150109_().m_36054_(out)) {
               player.m_36176_(out, false);
            }
         }

         this.sound((SoundEvent)ModSounds.VENDING_COIN.get(), 0.9F, 0.8F);
         player.m_5661_(Component.m_237115_("message.beautifuldecor.vending.collected"), true);
         this.m_6596_();
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, VendingMachineBlockEntity be) {
      long t = level.m_46467_();
      if ((t + (pos.m_121878_() & 31L)) % 60L == 0L) {
         be.sound((SoundEvent)ModSounds.VENDING_HUM.get(), 0.4F, 1.0F);
      }

      if (!be.orders.isEmpty()) {
         Direction front = (Direction)state.m_61143_(VendingMachineBlock.FACING);
         Iterator<VendingMachineBlockEntity.Order> it = be.orders.iterator();

         while (it.hasNext()) {
            VendingMachineBlockEntity.Order o = it.next();
            o.age++;
            if (o.age == 14) {
               be.sound((SoundEvent)ModSounds.VENDING_BUTTON.get(), 0.8F, 1.0F);
            } else if (o.age == 22) {
               be.sound((SoundEvent)ModSounds.VENDING_DISPENSE.get(), 1.0F, 1.0F);
            } else if (o.age >= 37) {
               ItemEntity item = new ItemEntity(
                  level,
                  pos.m_123341_() + 0.5 + front.m_122429_() * 0.62,
                  pos.m_123342_() + 0.3,
                  pos.m_123343_() + 0.5 + front.m_122431_() * 0.62,
                  o.stack.m_41777_()
               );
               item.m_20334_(front.m_122429_() * 0.06, 0.04, front.m_122431_() * 0.06);
               item.m_32060_();
               level.m_7967_(item);
               it.remove();
               be.m_6596_();
            }
         }
      }
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      tag.m_128405_("Coins", this.coins);
      ListTag list = new ListTag();

      for (VendingMachineBlockEntity.Order o : this.orders) {
         CompoundTag c = new CompoundTag();
         c.m_128365_("Item", o.stack.m_41739_(new CompoundTag()));
         c.m_128405_("Age", o.age);
         list.add(c);
      }

      tag.m_128365_("Orders", list);
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.coins = tag.m_128451_("Coins");
      this.orders.clear();

      for (Tag t : tag.m_128437_("Orders", 10)) {
         CompoundTag c = (CompoundTag)t;
         this.orders.add(new VendingMachineBlockEntity.Order(ItemStack.m_41712_(c.m_128469_("Item")), c.m_128451_("Age")));
      }
   }

   private static final class Order {
      final ItemStack stack;
      int age;

      Order(ItemStack stack, int age) {
         this.stack = stack;
         this.age = age;
      }
   }
}
