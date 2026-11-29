package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.ElevatorDoorBlockEntity;
import com.example.beautifuldecor.init.ModBlockEntities;
import com.example.beautifuldecor.item.ElevatorLinkBlockItem;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ElevatorDoorBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   public static final EnumProperty<ElevatorDoorBlock.DoorPart> PART = EnumProperty.create("part", ElevatorDoorBlock.DoorPart.class);
   private static final VoxelShape[] CLOSED = ShapeRotator.all(ModBlock.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0));
   private static final VoxelShape[] OPENED_SINGLE = ShapeRotator.all(
      Shapes.or(ModBlock.box(0.0, 0.0, 6.0, 3.0, 16.0, 10.0), ModBlock.box(13.0, 0.0, 6.0, 16.0, 16.0, 10.0))
   );
   private static final VoxelShape[] OPENED_LEFT = ShapeRotator.all(ModBlock.box(13.0, 0.0, 6.0, 16.0, 16.0, 10.0));
   private static final VoxelShape[] OPENED_RIGHT = ShapeRotator.all(ModBlock.box(0.0, 0.0, 6.0, 3.0, 16.0, 10.0));

   public ElevatorDoorBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(OPEN, false))
               .setValue(PART, ElevatorDoorBlock.DoorPart.SINGLE))
            .setValue(TallHalves.HALF, DoubleBlockHalf.LOWER)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, OPEN, PART, TallHalves.HALF});
   }

   private static VoxelShape shapeFor(BlockState state) {
      int index = ((Direction)state.getValue(FACING)).get2DDataValue();
      if (!(Boolean)state.getValue(OPEN)) {
         return CLOSED[index];
      } else {
         return switch ((ElevatorDoorBlock.DoorPart)state.getValue(PART)) {
            case LEFT -> OPENED_LEFT[index];
            case RIGHT -> OPENED_RIGHT[index];
            default -> OPENED_SINGLE[index];
         };
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      if (!TallHalves.canPlace(context)) {
         return null;
      } else {
         Direction facing = context.getHorizontalDirection().getOpposite();
         BlockPos pos = context.getClickedPos();
         BlockPos link = ElevatorLinkBlockItem.getLink(context.getItemInHand());
         ElevatorDoorBlock.DoorPart part = ElevatorDoorBlock.DoorPart.SINGLE;
         if (canPair(context.getLevel(), pos.relative(facing.getClockWise()), facing, link)) {
            part = ElevatorDoorBlock.DoorPart.RIGHT;
         } else if (canPair(context.getLevel(), pos.relative(facing.getCounterClockWise()), facing, link)) {
            part = ElevatorDoorBlock.DoorPart.LEFT;
         }

         return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(PART, part);
      }
   }

   private static boolean canPair(BlockGetter level, BlockPos pos, Direction facing, @Nullable BlockPos link) {
      BlockState other = level.getBlockState(pos);
      if (other.getBlock() instanceof ElevatorDoorBlock
         && other.getValue(FACING) == facing
         && other.getValue(PART) == ElevatorDoorBlock.DoorPart.SINGLE
         && other.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
         BlockPos otherLink = level.getBlockEntity(pos) instanceof ElevatorDoorBlockEntity door ? door.getController() : null;
         return Objects.equals(link, otherLink);
      } else {
         return false;
      }
   }

   private static BlockPos partnerPos(BlockState state, BlockPos pos) {
      Direction facing = (Direction)state.getValue(FACING);
      return pos.relative(state.getValue(PART) == ElevatorDoorBlock.DoorPart.RIGHT ? facing.getClockWise() : facing.getCounterClockWise());
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      if (!level.isClientSide
         && !oldState.is(state.getBlock())
         && state.getValue(PART) != ElevatorDoorBlock.DoorPart.SINGLE
         && state.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
         BlockPos partner = partnerPos(state, pos);
         BlockState other = level.getBlockState(partner);
         if (other.is(this)
            && other.getValue(FACING) == state.getValue(FACING)
            && other.getValue(PART) == ElevatorDoorBlock.DoorPart.SINGLE
            && other.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
            level.setBlock(partner, (BlockState)other.setValue(PART, ((ElevatorDoorBlock.DoorPart)state.getValue(PART)).opposite()), 3);
         }
      }
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!level.isClientSide
         && !state.is(newState.getBlock())
         && state.getValue(PART) != ElevatorDoorBlock.DoorPart.SINGLE
         && state.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
         BlockPos partner = partnerPos(state, pos);
         BlockState other = level.getBlockState(partner);
         if (other.is(this)
            && other.getValue(FACING) == state.getValue(FACING)
            && other.getValue(PART) == ((ElevatorDoorBlock.DoorPart)state.getValue(PART)).opposite()
            && other.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
            level.setBlock(partner, (BlockState)other.setValue(PART, ElevatorDoorBlock.DoorPart.SINGLE), 3);
         }
      }

      super.onRemove(state, level, pos, newState, moving);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      BlockState mirrored = state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
      return mirror == Mirror.NONE ? mirrored : (BlockState)mirrored.setValue(PART, ((ElevatorDoorBlock.DoorPart)mirrored.getValue(PART)).opposite());
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return state.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER ? new ElevatorDoorBlockEntity(pos, state) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return !level.isClientSide && state.getValue(TallHalves.HALF) == DoubleBlockHalf.LOWER
         ? createTickerHelper(type, (BlockEntityType)ModBlockEntities.ELEVATOR_DOOR.get(), ElevatorDoorBlockEntity::serverTick)
         : null;
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.isClientSide) {
         if (level.getBlockEntity(pos) instanceof ElevatorDoorBlockEntity be) {
            be.setController(ElevatorLinkBlockItem.getLink(stack));
         }

         TallHalves.placeUpper(level, pos, state);
      }
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (TallHalves.towardsPartner(state, direction)) {
         return TallHalves.isPartner(state, neighborState)
            ? (BlockState)((BlockState)((BlockState)state.setValue(FACING, (Direction)neighborState.getValue(FACING)))
                  .setValue(OPEN, (Boolean)neighborState.getValue(OPEN)))
               .setValue(PART, (ElevatorDoorBlock.DoorPart)neighborState.getValue(PART))
            : Blocks.AIR.defaultBlockState();
      } else {
         return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      TallHalves.preventCreativeDrop(level, pos, state, player);
      super.playerWillDestroy(level, pos, state, player);
   }

   public static enum DoorPart implements StringRepresentable {
      SINGLE("single"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private DoorPart(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }

      public ElevatorDoorBlock.DoorPart opposite() {
         return this == LEFT ? RIGHT : (this == RIGHT ? LEFT : SINGLE);
      }
   }
}
