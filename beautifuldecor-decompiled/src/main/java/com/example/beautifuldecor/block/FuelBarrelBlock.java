package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.FuelBarrelBlockEntity;
import com.example.beautifuldecor.item.HoseItem;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidUtil;

public class FuelBarrelBlock extends ModBlock implements EntityBlock {
   private final Supplier<Fluid> fluid;

   public FuelBarrelBlock(Properties properties, VoxelShape shape, Supplier<Fluid> fluid) {
      super(properties, shape);
      this.fluid = fluid;
   }

   public Fluid fluid() {
      return this.fluid.get();
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new FuelBarrelBlockEntity(pos, state);
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.m_7702_(pos) instanceof FuelBarrelBlockEntity barrel) {
         ItemStack var9 = player.m_21120_(hand);
         if (level.f_46443_) {
            return InteractionResult.SUCCESS;
         } else if (var9.m_41720_() instanceof HoseItem) {
            return HoseItem.onBarrel(player, hand, var9, level, pos);
         } else {
            if (!var9.m_41619_()) {
               FluidUtil.interactWithFluidHandler(player, hand, barrel.tank());
            }

            player.m_5661_(
               Component.m_237110_(
                  "hud.beautifuldecor.barrel_level",
                  new Object[]{this.fluid().getFluidType().getDescription(), String.format("%.1f", barrel.amount() / 1000.0), String.format("%.0f", 4.0)}
               ),
               true
            );
            return InteractionResult.CONSUME;
         }
      } else {
         return super.m_6227_(state, level, pos, player, hand, hit);
      }
   }

   public List<ItemStack> m_49635_(BlockState state, Builder builder) {
      ItemStack stack = new ItemStack(this);
      if (builder.m_287159_(LootContextParams.f_81462_) instanceof FuelBarrelBlockEntity barrel) {
         CompoundTag tag = new CompoundTag();
         tag.m_128405_("Amount", barrel.amount());
         stack.m_41784_().m_128365_("BlockEntityTag", tag);
      }

      return List.of(stack);
   }
}
