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
      if (this.level != null) {
         this.level.playSound(null, this.worldPosition, event, SoundSource.BLOCKS, volume, pitch);
      }
   }

   public void buy(ServerPlayer player, int index) {
      if (this.getBlockState().getBlock() instanceof VendingMachineBlock vm && this.level != null) {
         List<VendingMachineBlock.Product> products = vm.products();
         if (index >= 0 && index < products.size()) {
            if (this.orders.size() >= 6) {
               player.displayClientMessage(Component.translatable("message.beautifuldecor.vending.busy"), true);
            } else {
               VendingMachineBlock.Product product = products.get(index);
               int have = 0;

               for (ItemStack s : player.getInventory().items) {
                  if (s.is((Item)ModItems.COIN.get())) {
                     have += s.getCount();
                  }
               }

               if (have < product.price() && !player.getAbilities().instabuild) {
                  this.sound((SoundEvent)ModSounds.VENDING_BUTTON.get(), 0.8F, 0.6F);
                  player.displayClientMessage(Component.translatable("message.beautifuldecor.vending.no_coins", new Object[]{product.price()}), true);
               } else {
                  if (!player.getAbilities().instabuild) {
                     int left = product.price();

                     for (ItemStack sx : player.getInventory().items) {
                        if (left > 0 && sx.is((Item)ModItems.COIN.get())) {
                           int take = Math.min(left, sx.getCount());
                           sx.shrink(take);
                           left -= take;
                        }
                     }
                  }

                  this.coins = this.coins + product.price();
                  this.orders.add(new VendingMachineBlockEntity.Order(new ItemStack((ItemLike)product.item().get()), 0));
                  this.sound((SoundEvent)ModSounds.VENDING_COIN.get(), 0.9F, 1.0F);
                  this.setChanged();
               }
            }
         }
      }
   }

   public void collect(ServerPlayer player) {
      if (this.coins <= 0) {
         player.displayClientMessage(Component.translatable("message.beautifuldecor.vending.empty_box"), true);
      } else {
         int total = this.coins;
         this.coins = 0;

         while (total > 0) {
            int n = Math.min(64, total);
            total -= n;
            ItemStack out = new ItemStack((ItemLike)ModItems.COIN.get(), n);
            if (!player.getInventory().add(out)) {
               player.drop(out, false);
            }
         }

         this.sound((SoundEvent)ModSounds.VENDING_COIN.get(), 0.9F, 0.8F);
         player.displayClientMessage(Component.translatable("message.beautifuldecor.vending.collected"), true);
         this.setChanged();
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, VendingMachineBlockEntity be) {
      long t = level.getGameTime();
      if ((t + (pos.asLong() & 31L)) % 60L == 0L) {
         be.sound((SoundEvent)ModSounds.VENDING_HUM.get(), 0.4F, 1.0F);
      }

      if (!be.orders.isEmpty()) {
         Direction front = (Direction)state.getValue(VendingMachineBlock.FACING);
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
                  pos.getX() + 0.5 + front.getStepX() * 0.62,
                  pos.getY() + 0.3,
                  pos.getZ() + 0.5 + front.getStepZ() * 0.62,
                  o.stack.copy()
               );
               item.setDeltaMovement(front.getStepX() * 0.06, 0.04, front.getStepZ() * 0.06);
               item.setDefaultPickUpDelay();
               level.addFreshEntity(item);
               it.remove();
               be.setChanged();
            }
         }
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("Coins", this.coins);
      ListTag list = new ListTag();

      for (VendingMachineBlockEntity.Order o : this.orders) {
         CompoundTag c = new CompoundTag();
         c.put("Item", o.stack.save(new CompoundTag()));
         c.putInt("Age", o.age);
         list.add(c);
      }

      tag.put("Orders", list);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.coins = tag.getInt("Coins");
      this.orders.clear();

      for (Tag t : tag.getList("Orders", 10)) {
         CompoundTag c = (CompoundTag)t;
         this.orders.add(new VendingMachineBlockEntity.Order(ItemStack.of(c.getCompound("Item")), c.getInt("Age")));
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
