package com.example.beautifuldecor.entity;

import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public final class VehicleStorage {
   public static final String TAG = "Storage";

   private VehicleStorage() {
   }

   public static MenuType<ChestMenu> menuType(int rows) {
      return switch (rows) {
         case 1 -> MenuType.f_39957_;
         case 2 -> MenuType.f_39958_;
         case 3 -> MenuType.f_39959_;
         case 4 -> MenuType.f_39960_;
         case 5 -> MenuType.f_39961_;
         default -> MenuType.f_39962_;
      };
   }

   public static void save(@Nullable SimpleContainer box, CompoundTag tag) {
      if (box != null) {
         NonNullList<ItemStack> items = NonNullList.m_122780_(box.m_6643_(), ItemStack.f_41583_);

         for (int i = 0; i < items.size(); i++) {
            items.set(i, box.m_8020_(i));
         }

         CompoundTag sub = new CompoundTag();
         ContainerHelper.m_18973_(sub, items);
         tag.m_128365_("Storage", sub);
      }
   }

   public static void load(@Nullable SimpleContainer box, CompoundTag tag) {
      if (box != null && tag.m_128425_("Storage", 10)) {
         NonNullList<ItemStack> items = NonNullList.m_122780_(box.m_6643_(), ItemStack.f_41583_);
         ContainerHelper.m_18980_(tag.m_128469_("Storage"), items);

         for (int i = 0; i < items.size(); i++) {
            box.m_6836_(i, (ItemStack)items.get(i));
         }
      }
   }

   public static void drop(Entity vehicle, @Nullable SimpleContainer box) {
      if (box != null && !vehicle.m_9236_().f_46443_) {
         for (int i = 0; i < box.m_6643_(); i++) {
            ItemStack stack = box.m_8016_(i);
            if (!stack.m_41619_()) {
               vehicle.m_19983_(stack);
            }
         }
      }
   }

   public static void open(ServerPlayer player, HasVehicleStorage vehicle) {
      SimpleContainer box = vehicle.getStorage();
      int rows = vehicle.storageRows();
      if (box != null && rows > 0) {
         player.m_5893_(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(menuType(rows), id, inventory, box, rows), vehicle.storageTitle()));
         player.m_9236_().m_6263_(null, player.m_20185_(), player.m_20186_(), player.m_20189_(), SoundEvents.f_11749_, SoundSource.NEUTRAL, 0.5F, 1.1F);
      }
   }

   public static final class Box extends SimpleContainer {
      private final Entity owner;

      public Box(Entity owner, int rows) {
         super(rows * 9);
         this.owner = owner;
      }

      public boolean m_6542_(Player player) {
         return !this.owner.m_213877_() && player.m_20202_() == this.owner;
      }
   }
}
