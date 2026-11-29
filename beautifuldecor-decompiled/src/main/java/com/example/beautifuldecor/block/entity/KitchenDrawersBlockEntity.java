package com.example.beautifuldecor.block.entity;

import com.example.beautifuldecor.block.KitchenDrawersBlock;
import com.example.beautifuldecor.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class KitchenDrawersBlockEntity extends RandomizableContainerBlockEntity {
   private NonNullList<ItemStack> items = NonNullList.m_122780_(27, ItemStack.f_41583_);
   private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
      protected void m_142292_(Level level, BlockPos pos, BlockState state) {
         KitchenDrawersBlockEntity.this.playSound(state, SoundEvents.f_11725_, 1.3F);
         KitchenDrawersBlockEntity.this.updateOpenState(state, true);
      }

      protected void m_142289_(Level level, BlockPos pos, BlockState state) {
         KitchenDrawersBlockEntity.this.playSound(state, SoundEvents.f_11724_, 1.3F);
         KitchenDrawersBlockEntity.this.updateOpenState(state, false);
      }

      protected void m_142148_(Level level, BlockPos pos, BlockState state, int oldCount, int newCount) {
      }

      protected boolean m_142718_(Player player) {
         if (player.f_36096_ instanceof ChestMenu chest) {
            Container container = chest.m_39261_();
            return container == KitchenDrawersBlockEntity.this;
         } else {
            return false;
         }
      }
   };

   public KitchenDrawersBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.KITCHEN_DRAWERS.get(), pos, state);
   }

   protected void m_183515_(CompoundTag tag) {
      super.m_183515_(tag);
      if (!this.m_59634_(tag)) {
         ContainerHelper.m_18973_(tag, this.items);
      }
   }

   public void m_142466_(CompoundTag tag) {
      super.m_142466_(tag);
      this.items = NonNullList.m_122780_(this.m_6643_(), ItemStack.f_41583_);
      if (!this.m_59631_(tag)) {
         ContainerHelper.m_18980_(tag, this.items);
      }
   }

   public int m_6643_() {
      return 27;
   }

   protected NonNullList<ItemStack> m_7086_() {
      return this.items;
   }

   protected void m_6520_(NonNullList<ItemStack> items) {
      this.items = items;
   }

   protected Component m_6820_() {
      return Component.m_237115_("container.beautifuldecor.kitchen_drawers");
   }

   protected AbstractContainerMenu m_6555_(int containerId, Inventory inventory) {
      return ChestMenu.m_39237_(containerId, inventory, this);
   }

   public void m_5856_(Player player) {
      if (!this.f_58859_ && !player.m_5833_()) {
         this.openersCounter.m_155452_(player, this.m_58904_(), this.m_58899_(), this.m_58900_());
      }
   }

   public void m_5785_(Player player) {
      if (!this.f_58859_ && !player.m_5833_()) {
         this.openersCounter.m_155468_(player, this.m_58904_(), this.m_58899_(), this.m_58900_());
      }
   }

   public void recheckOpen() {
      if (!this.f_58859_) {
         this.openersCounter.m_155476_(this.m_58904_(), this.m_58899_(), this.m_58900_());
      }
   }

   private void updateOpenState(BlockState state, boolean open) {
      if (this.f_58857_ != null) {
         this.f_58857_.m_7731_(this.m_58899_(), (BlockState)state.m_61124_(KitchenDrawersBlock.OPEN, open), 3);
      }
   }

   private void playSound(BlockState state, SoundEvent sound, float pitch) {
      if (this.f_58857_ != null) {
         Direction facing = (Direction)state.m_61143_(KitchenDrawersBlock.FACING);
         double x = this.f_58858_.m_123341_() + 0.5 + facing.m_122429_() / 2.0;
         double y = this.f_58858_.m_123342_() + 0.5 + facing.m_122430_() / 2.0;
         double z = this.f_58858_.m_123343_() + 0.5 + facing.m_122431_() / 2.0;
         this.f_58857_.m_6263_(null, x, y, z, sound, SoundSource.BLOCKS, 0.5F, pitch + this.f_58857_.f_46441_.m_188501_() * 0.1F);
      }
   }
}
