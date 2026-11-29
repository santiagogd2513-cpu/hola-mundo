package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.FuelPumpBlockEntity;
import com.example.beautifuldecor.entity.HoseEntity;
import com.example.beautifuldecor.init.ModFluids;
import com.example.beautifuldecor.init.ModItems;
import com.example.beautifuldecor.item.HoseItem;
import com.example.beautifuldecor.item.PumpNozzleItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidUtil;

public class FuelPumpBlock extends Block implements EntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final EnumProperty<DoubleBlockHalf> HALF = TallHalves.HALF;
   private static final VoxelShape[] SHAPE = ShapeRotator.all(ModBlock.m_49796_(2.0, 0.0, 3.0, 14.0, 16.0, 13.0));

   public FuelPumpBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(HALF, DoubleBlockHalf.LOWER));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, HALF});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      return !TallHalves.canPlace(context) ? null : (BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      TallHalves.placeUpper(level, pos, state);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (TallHalves.towardsPartner(state, direction)) {
         return TallHalves.isPartner(state, neighborState)
            ? (BlockState)state.m_61124_(FACING, (Direction)neighborState.m_61143_(FACING))
            : Blocks.f_50016_.m_49966_();
      } else {
         return super.m_7417_(state, direction, neighborState, level, pos, neighborPos);
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && state.m_61143_(HALF) == DoubleBlockHalf.UPPER) {
         if (player.m_7500_()) {
            TallHalves.preventCreativeDrop(level, pos, state, player);
         } else {
            BlockPos below = pos.m_7495_();
            if (level.m_8055_(below).m_60713_(this)) {
               level.m_46953_(below, true, player);
            }
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return state.m_61143_(HALF) == DoubleBlockHalf.LOWER ? new FuelPumpBlockEntity(pos, state) : null;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      BlockPos lower = state.m_61143_(HALF) == DoubleBlockHalf.LOWER ? pos : pos.m_7495_();
      if (level.m_7702_(lower) instanceof FuelPumpBlockEntity pump) {
         if (level.f_46443_) {
            return InteractionResult.SUCCESS;
         } else {
            ItemStack held = player.m_21120_(hand);
            if (held.m_41720_() instanceof HoseItem) {
               return HoseItem.onBarrel(player, hand, held, level, lower);
            } else if (held.m_41720_() instanceof PumpNozzleItem) {
               held.m_41774_(1);
               player.m_5661_(Component.m_237115_("hud.beautifuldecor.pump_nozzle_back"), true);
               level.m_5594_(null, lower, SoundEvents.f_11794_, SoundSource.BLOCKS, 0.8F, 1.2F);
               return InteractionResult.CONSUME;
            } else if (!held.m_41619_() && FluidUtil.interactWithFluidHandler(player, hand, pump.handler())) {
               return InteractionResult.CONSUME;
            } else {
               Direction front = (Direction)state.m_61143_(FACING);
               if (held.m_41619_() && hit.m_82434_() == front) {
                  return this.takeNozzle(level, player, hand, lower, pump, front, hit.m_82450_());
               } else {
                  player.m_5661_(
                     Component.m_237110_(
                        "hud.beautifuldecor.pump_level",
                        new Object[]{
                           String.format("%.1f", pump.amountGasoline() / 1000.0),
                           String.format("%.1f", pump.amountDiesel() / 1000.0),
                           String.format("%.0f", 16.0)
                        }
                     ),
                     true
                  );
                  return InteractionResult.CONSUME;
               }
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   private InteractionResult takeNozzle(Level level, Player player, InteractionHand hand, BlockPos lower, FuelPumpBlockEntity pump, Direction front, Vec3 at) {
      Direction right = front.m_122428_();
      double dx = (at.f_82479_ - (lower.m_123341_() + 0.5)) * right.m_122429_() + (at.f_82481_ - (lower.m_123343_() + 0.5)) * right.m_122431_();
      boolean diesel = dx >= 0.0;
      Fluid fluid = diesel ? (Fluid)ModFluids.DIESEL.get() : (Fluid)ModFluids.GASOLINE.get();
      Component name = fluid.getFluidType().getDescription();
      if (pump.amountOf(fluid) <= 0) {
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.pump_no_fuel", new Object[]{name}), true);
         return InteractionResult.CONSUME;
      } else if (level instanceof ServerLevel sl
         && !sl.m_6443_(HoseEntity.class, new AABB(lower).m_82400_(3.0), h -> h.isPump() && h.barrelPos().equals(lower) && h.pumpFluid() == fluid).isEmpty()) {
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.pump_in_use", new Object[]{name}), true);
         return InteractionResult.CONSUME;
      } else {
         ItemStack nozzle = PumpNozzleItem.create(diesel ? (Item)ModItems.PUMP_NOZZLE_DIESEL.get() : (Item)ModItems.PUMP_NOZZLE_GASOLINE.get(), lower, level);
         player.m_21008_(hand, nozzle);
         player.m_5661_(Component.m_237110_("hud.beautifuldecor.pump_nozzle_taken", new Object[]{name}), true);
         level.m_5594_(null, lower, SoundEvents.f_11745_, SoundSource.BLOCKS, 0.8F, 1.2F);
         return InteractionResult.CONSUME;
      }
   }

   public List<ItemStack> m_49635_(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
      if (state.m_61143_(HALF) != DoubleBlockHalf.LOWER) {
         return List.of();
      } else {
         ItemStack stack = new ItemStack(this);
         if (builder.m_287159_(LootContextParams.f_81462_) instanceof FuelPumpBlockEntity pump) {
            CompoundTag tag = new CompoundTag();
            tag.m_128405_("Gasoline", pump.amountGasoline());
            tag.m_128405_("Diesel", pump.amountDiesel());
            stack.m_41784_().m_128365_("BlockEntityTag", tag);
         }

         return List.of(stack);
      }
   }
}
