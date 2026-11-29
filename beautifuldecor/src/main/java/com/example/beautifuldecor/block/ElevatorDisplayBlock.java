package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.ElevatorControllerBlockEntity;
import com.example.beautifuldecor.block.entity.ElevatorDisplayBlockEntity;
import com.example.beautifuldecor.elevator.ElevatorShaft;
import com.example.beautifuldecor.item.ElevatorLinkBlockItem;
import com.example.beautifuldecor.network.ElevatorDisplayPacket;
import com.example.beautifuldecor.network.ModMessages;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ElevatorDisplayBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.FACING;
   private static final VoxelShape NORTH = ModBlock.box(2.0, 2.0, 13.0, 14.0, 14.0, 16.0);
   private static final VoxelShape SOUTH = ModBlock.box(2.0, 2.0, 0.0, 14.0, 14.0, 3.0);
   private static final VoxelShape WEST = ModBlock.box(13.0, 2.0, 2.0, 16.0, 14.0, 14.0);
   private static final VoxelShape EAST = ModBlock.box(0.0, 2.0, 2.0, 3.0, 14.0, 14.0);
   private static final VoxelShape UP = ModBlock.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0);
   private static final VoxelShape DOWN = ModBlock.box(2.0, 13.0, 2.0, 14.0, 16.0, 14.0);

   public ElevatorDisplayBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   private static VoxelShape shapeFor(Direction facing) {
      return switch (facing) {
         case SOUTH -> SOUTH;
         case WEST -> WEST;
         case EAST -> EAST;
         case UP -> UP;
         case DOWN -> DOWN;
         default -> NORTH;
      };
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.getValue(FACING));
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.getValue(FACING));
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      BlockState state = (BlockState)this.defaultBlockState().setValue(FACING, context.getClickedFace());
      return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      Direction facing = (Direction)state.getValue(FACING);
      BlockPos support = pos.relative(facing.getOpposite());
      return level.getBlockState(support).isFaceSturdy(level, support, facing);
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == ((Direction)state.getValue(FACING)).getOpposite() && !state.canSurvive(level, pos)
         ? Blocks.AIR.defaultBlockState()
         : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ElevatorDisplayBlockEntity(pos, state);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide && level.getBlockEntity(pos) instanceof ElevatorDisplayBlockEntity be) {
         be.setController(ElevatorLinkBlockItem.getLink(stack));
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof ElevatorDisplayBlockEntity be) {
         BlockPos controller = be.getController();
         if (controller == null) {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.elevator.unlinked"), true);
            return InteractionResult.CONSUME;
         } else if (level.isLoaded(controller) && level.getBlockEntity(controller) instanceof ElevatorControllerBlockEntity) {
            List<ElevatorShaft.Stop> stops = ElevatorShaft.stops(level, controller);
            List<ElevatorDisplayPacket.FloorEntry> entries = new ArrayList<>();
            int own = -1;

            for (int i = 0; i < stops.size(); i++) {
               ElevatorShaft.Stop stop = stops.get(i);
               entries.add(new ElevatorDisplayPacket.FloorEntry(stop.pos(), stop.name(), stop.cabinHere(), stop.axis()));
               if (stop.pos().equals(controller)) {
                  own = i;
               }
            }

            boolean moving = ElevatorShaft.travellingCabin(level, controller) != null;
            ModMessages.sendToPlayer(serverPlayer, new ElevatorDisplayPacket(pos, entries, own, moving));
            return InteractionResult.CONSUME;
         } else {
            player.displayClientMessage(Component.translatable("message.beautifuldecor.elevator.missing"), true);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.CONSUME;
      }
   }
}
