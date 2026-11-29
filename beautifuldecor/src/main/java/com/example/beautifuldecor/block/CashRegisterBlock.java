package com.example.beautifuldecor.block;

import com.example.beautifuldecor.lottery.Lottery;
import com.example.beautifuldecor.lottery.LotteryData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class CashRegisterBlock extends ModBlock {
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

   public CashRegisterBlock(Properties properties) {
      super(properties, box(1.0, 0.0, 2.0, 15.0, 11.0, 14.0));
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(OPEN, Boolean.FALSE));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{OPEN});
   }

   @Override
   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         level.setBlock(pos, (BlockState)state.setValue(OPEN, Boolean.TRUE), 3);
         level.scheduleTick(pos, this, 30);
         level.playSound(null, pos, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 1.4F);
         level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.6F);
         ItemStack held = player.getItemInHand(hand);
         CompoundTag tag = held.getTag();
         if (tag != null && tag.contains("Number") && level.getServer() != null) {
            LotteryData d = LotteryData.get(level.getServer());
            player.displayClientMessage(describe(tag, d), true);
         } else {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.cash_register"), true);
         }
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   private static Component describe(CompoundTag tag, LotteryData d) {
      int draw = tag.getInt("Draw");
      if (draw >= d.draw) {
         return Component.translatable("message.beautifuldecor.lottery_ticket_waiting", new Object[]{draw});
      } else if (draw >= d.draw - 1 && d.lastNumber >= 0) {
         int tier = Lottery.tier(tag.getInt("Number"), tag.getInt("Class"), d.lastNumber, d.lastClass);
         return tier == 0
            ? Component.translatable("message.beautifuldecor.lottery_ticket_lost")
            : Component.translatable("message.beautifuldecor.lottery_ticket_won." + tier);
      } else {
         return Component.translatable("message.beautifuldecor.lottery_ticket_old");
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if ((Boolean)state.getValue(OPEN)) {
         level.setBlock(pos, (BlockState)state.setValue(OPEN, Boolean.FALSE), 3);
         level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
      }
   }
}
