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
   public static final BooleanProperty OPEN = BlockStateProperties.f_61446_;

   public CashRegisterBlock(Properties properties) {
      super(properties, m_49796_(1.0, 0.0, 2.0, 15.0, 11.0, 14.0));
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(OPEN, Boolean.FALSE));
   }

   @Override
   protected void m_7926_(Builder<Block, BlockState> builder) {
      super.m_7926_(builder);
      builder.m_61104_(new Property[]{OPEN});
   }

   @Override
   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.f_46443_) {
         level.m_7731_(pos, (BlockState)state.m_61124_(OPEN, Boolean.TRUE), 3);
         level.m_186460_(pos, this, 30);
         level.m_5594_(null, pos, (SoundEvent)SoundEvents.f_12210_.m_203334_(), SoundSource.BLOCKS, 1.0F, 1.4F);
         level.m_5594_(null, pos, SoundEvents.f_11749_, SoundSource.BLOCKS, 0.5F, 1.6F);
         ItemStack held = player.m_21120_(hand);
         CompoundTag tag = held.m_41783_();
         if (tag != null && tag.m_128441_("Number") && level.m_7654_() != null) {
            LotteryData d = LotteryData.get(level.m_7654_());
            player.m_5661_(describe(tag, d), true);
         } else {
            player.m_5661_(Component.m_237115_("message.beautifuldecor.cash_register"), true);
         }
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   private static Component describe(CompoundTag tag, LotteryData d) {
      int draw = tag.m_128451_("Draw");
      if (draw >= d.draw) {
         return Component.m_237110_("message.beautifuldecor.lottery_ticket_waiting", new Object[]{draw});
      } else if (draw >= d.draw - 1 && d.lastNumber >= 0) {
         int tier = Lottery.tier(tag.m_128451_("Number"), tag.m_128451_("Class"), d.lastNumber, d.lastClass);
         return tier == 0
            ? Component.m_237115_("message.beautifuldecor.lottery_ticket_lost")
            : Component.m_237115_("message.beautifuldecor.lottery_ticket_won." + tier);
      } else {
         return Component.m_237115_("message.beautifuldecor.lottery_ticket_old");
      }
   }

   public void m_213897_(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if ((Boolean)state.m_61143_(OPEN)) {
         level.m_7731_(pos, (BlockState)state.m_61124_(OPEN, Boolean.FALSE), 3);
         level.m_5594_(null, pos, SoundEvents.f_11747_, SoundSource.BLOCKS, 0.5F, 1.6F);
      }
   }
}
