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
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<DoubleBlockHalf> HALF = TallHalves.HALF;
   private static final VoxelShape[] SHAPE = ShapeRotator.all(ModBlock.box(2.0, 0.0, 3.0, 14.0, 16.0, 13.0));

   public FuelPumpBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(HALF, DoubleBlockHalf.LOWER));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, HALF});
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return !TallHalves.canPlace(context) ? null : (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      TallHalves.placeUpper(level, pos, state);
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (TallHalves.towardsPartner(state, direction)) {
         return TallHalves.isPartner(state, neighborState)
            ? (BlockState)state.setValue(FACING, (Direction)neighborState.getValue(FACING))
            : Blocks.AIR.defaultBlockState();
      } else {
         return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
         if (player.isCreative()) {
            TallHalves.preventCreativeDrop(level, pos, state, player);
         } else {
            BlockPos below = pos.below();
            if (level.getBlockState(below).is(this)) {
               level.destroyBlock(below, true, player);
            }
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new FuelPumpBlockEntity(pos, state) : null;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
      if (level.getBlockEntity(lower) instanceof FuelPumpBlockEntity pump) {
         if (level.isClientSide) {
            return InteractionResult.SUCCESS;
         } else {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof HoseItem) {
               return HoseItem.onBarrel(player, hand, held, level, lower);
            } else if (held.getItem() instanceof PumpNozzleItem) {
               held.shrink(1);
               player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_back"), true);
               level.playSound(null, lower, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.8F, 1.2F);
               return InteractionResult.CONSUME;
            } else if (!held.isEmpty() && FluidUtil.interactWithFluidHandler(player, hand, pump.handler())) {
               return InteractionResult.CONSUME;
            } else {
               Direction front = (Direction)state.getValue(FACING);
               if (held.isEmpty() && hit.getDirection() == front) {
                  return this.takeNozzle(level, player, hand, lower, pump, front, hit.getLocation());
               } else {
                  player.displayClientMessage(
                     Component.translatable(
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
      Direction right = front.getCounterClockWise();
      double dx = (at.x - (lower.getX() + 0.5)) * right.getStepX() + (at.z - (lower.getZ() + 0.5)) * right.getStepZ();
      boolean diesel = dx >= 0.0;
      Fluid fluid = diesel ? (Fluid)ModFluids.DIESEL.get() : (Fluid)ModFluids.GASOLINE.get();
      Component name = fluid.getFluidType().getDescription();
      if (pump.amountOf(fluid) <= 0) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_no_fuel", new Object[]{name}), true);
         return InteractionResult.CONSUME;
      } else if (level instanceof ServerLevel sl
         && !sl.getEntitiesOfClass(HoseEntity.class, new AABB(lower).inflate(3.0), h -> h.isPump() && h.barrelPos().equals(lower) && h.pumpFluid() == fluid).isEmpty()) {
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_in_use", new Object[]{name}), true);
         return InteractionResult.CONSUME;
      } else {
         ItemStack nozzle = PumpNozzleItem.create(diesel ? (Item)ModItems.PUMP_NOZZLE_DIESEL.get() : (Item)ModItems.PUMP_NOZZLE_GASOLINE.get(), lower, level);
         player.setItemInHand(hand, nozzle);
         player.displayClientMessage(Component.translatable("hud.beautifuldecor.pump_nozzle_taken", new Object[]{name}), true);
         level.playSound(null, lower, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
         return InteractionResult.CONSUME;
      }
   }

   public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
      if (state.getValue(HALF) != DoubleBlockHalf.LOWER) {
         return List.of();
      } else {
         ItemStack stack = new ItemStack(this);
         if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FuelPumpBlockEntity pump) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Gasoline", pump.amountGasoline());
            tag.putInt("Diesel", pump.amountDiesel());
            stack.getOrCreateTag().put("BlockEntityTag", tag);
         }

         return List.of(stack);
      }
   }
}
