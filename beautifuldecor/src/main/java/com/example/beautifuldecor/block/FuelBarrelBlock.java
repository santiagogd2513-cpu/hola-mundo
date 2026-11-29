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
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new FuelBarrelBlockEntity(pos, state);
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.getBlockEntity(pos) instanceof FuelBarrelBlockEntity barrel) {
         ItemStack var9 = player.getItemInHand(hand);
         if (level.isClientSide) {
            return InteractionResult.SUCCESS;
         } else if (var9.getItem() instanceof HoseItem) {
            return HoseItem.onBarrel(player, hand, var9, level, pos);
         } else {
            if (!var9.isEmpty()) {
               FluidUtil.interactWithFluidHandler(player, hand, barrel.tank());
            }

            player.displayClientMessage(
               Component.translatable(
                  "hud.beautifuldecor.barrel_level",
                  new Object[]{this.fluid().getFluidType().getDescription(), String.format("%.1f", barrel.amount() / 1000.0), String.format("%.0f", 4.0)}
               ),
               true
            );
            return InteractionResult.CONSUME;
         }
      } else {
         return super.use(state, level, pos, player, hand, hit);
      }
   }

   public List<ItemStack> getDrops(BlockState state, Builder builder) {
      ItemStack stack = new ItemStack(this);
      if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FuelBarrelBlockEntity barrel) {
         CompoundTag tag = new CompoundTag();
         tag.putInt("Amount", barrel.amount());
         stack.getOrCreateTag().put("BlockEntityTag", tag);
      }

      return List.of(stack);
   }
}
