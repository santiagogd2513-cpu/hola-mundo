package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.VendingMachineBlockEntity;
import com.example.beautifuldecor.client.ClientHooks;
import com.example.beautifuldecor.init.ModBlockEntities;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class VendingMachineBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.f_61401_;
   private static final VoxelShape SHAPE = Block.m_49796_(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
   private final String brand;
   private final List<VendingMachineBlock.Product> products;

   public VendingMachineBlock(Properties properties, String brand, List<VendingMachineBlock.Product> products) {
      super(properties);
      this.brand = brand;
      this.products = products;
      this.m_49959_((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(HALF, DoubleBlockHalf.LOWER));
   }

   public String brand() {
      return this.brand;
   }

   public List<VendingMachineBlock.Product> products() {
      return this.products;
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, HALF});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      BlockPos pos = context.m_8083_();
      Level level = context.m_43725_();
      return pos.m_123342_() < level.m_151558_() - 1 && level.m_8055_(pos.m_7494_()).m_60629_(context)
         ? (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, context.m_8125_().m_122424_())).m_61124_(HALF, DoubleBlockHalf.LOWER)
         : null;
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      level.m_7731_(pos.m_7494_(), (BlockState)state.m_61124_(HALF, DoubleBlockHalf.UPPER), 3);
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos below = pos.m_7495_();
      BlockState b = level.m_8055_(below);
      return state.m_61143_(HALF) != DoubleBlockHalf.UPPER
         ? b.m_60783_(level, below, Direction.UP)
         : b.m_60713_(this) && b.m_61143_(HALF) == DoubleBlockHalf.LOWER;
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      DoubleBlockHalf half = (DoubleBlockHalf)state.m_61143_(HALF);
      if (direction.m_122434_() == Axis.Y && half == DoubleBlockHalf.LOWER == (direction == Direction.UP)) {
         return neighbor.m_60713_(this) && neighbor.m_61143_(HALF) != half ? state : Blocks.f_50016_.m_49966_();
      } else {
         return half == DoubleBlockHalf.LOWER && direction == Direction.DOWN && !state.m_60710_(level, pos)
            ? Blocks.f_50016_.m_49966_()
            : super.m_7417_(state, direction, neighbor, level, pos, neighborPos);
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_) {
         if (state.m_61143_(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos lowerPos = pos.m_7495_();
            BlockState lower = level.m_8055_(lowerPos);
            if (lower.m_60713_(this)) {
               if (player.m_7500_()) {
                  level.m_7731_(lowerPos, Blocks.f_50016_.m_49966_(), 35);
               } else {
                  level.m_46953_(lowerPos, true, player);
               }
            }
         } else {
            BlockPos upperPos = pos.m_7494_();
            if (level.m_8055_(upperPos).m_60713_(this)) {
               level.m_7731_(upperPos, Blocks.f_50016_.m_49966_(), 35);
            }
         }
      }

      super.m_5707_(level, pos, state, player);
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return state.m_61143_(HALF) == DoubleBlockHalf.LOWER ? new VendingMachineBlockEntity(pos, state) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return !level.f_46443_ && state.m_61143_(HALF) == DoubleBlockHalf.LOWER
         ? m_152132_(type, (BlockEntityType)ModBlockEntities.VENDING_MACHINE.get(), VendingMachineBlockEntity::serverTick)
         : null;
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      BlockPos lowerPos = state.m_61143_(HALF) == DoubleBlockHalf.LOWER ? pos : pos.m_7495_();
      if (!level.f_46443_) {
         if (player.m_6144_()
            && player.m_21120_(hand).m_41619_()
            && player instanceof ServerPlayer sp
            && level.m_7702_(lowerPos) instanceof VendingMachineBlockEntity be) {
            be.collect(sp);
         }

         return InteractionResult.CONSUME;
      } else {
         if (!player.m_6144_() || !player.m_21120_(hand).m_41619_()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openVendingScreen(lowerPos));
         }

         return InteractionResult.SUCCESS;
      }
   }

   public record Product(Supplier<Item> item, int price, String nameKey) {
   }
}
