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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final BooleanProperty OPEN = BlockStateProperties.f_61446_;
   public static final EnumProperty<ElevatorDoorBlock.DoorPart> PART = EnumProperty.m_61587_("part", ElevatorDoorBlock.DoorPart.class);
   private static final VoxelShape[] CLOSED = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 6.0, 16.0, 16.0, 10.0));
   private static final VoxelShape[] OPENED_SINGLE = ShapeRotator.all(
      Shapes.m_83110_(ModBlock.m_49796_(0.0, 0.0, 6.0, 3.0, 16.0, 10.0), ModBlock.m_49796_(13.0, 0.0, 6.0, 16.0, 16.0, 10.0))
   );
   private static final VoxelShape[] OPENED_LEFT = ShapeRotator.all(ModBlock.m_49796_(13.0, 0.0, 6.0, 16.0, 16.0, 10.0));
   private static final VoxelShape[] OPENED_RIGHT = ShapeRotator.all(ModBlock.m_49796_(0.0, 0.0, 6.0, 3.0, 16.0, 10.0));

   public ElevatorDoorBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(OPEN, false))
               .m_61124_(PART, ElevatorDoorBlock.DoorPart.SINGLE))
            .m_61124_(TallHalves.HALF, DoubleBlockHalf.LOWER)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, OPEN, PART, TallHalves.HALF});
   }

   private static VoxelShape shapeFor(BlockState state) {
      int index = ((Direction)state.m_61143_(FACING)).m_122416_();
      if (!(Boolean)state.m_61143_(OPEN)) {
         return CLOSED[index];
      } else {
         return switch ((ElevatorDoorBlock.DoorPart)state.m_61143_(PART)) {
            case LEFT -> OPENED_LEFT[index];
            case RIGHT -> OPENED_RIGHT[index];
            default -> OPENED_SINGLE[index];
         };
      }
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor(state);
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      if (!TallHalves.canPlace(context)) {
         return null;
      } else {
         Direction facing = context.m_8125_().m_122424_();
         BlockPos pos = context.m_8083_();
         BlockPos link = ElevatorLinkBlockItem.getLink(context.m_43722_());
         ElevatorDoorBlock.DoorPart part = ElevatorDoorBlock.DoorPart.SINGLE;
         if (canPair(context.m_43725_(), pos.m_121945_(facing.m_122427_()), facing, link)) {
            part = ElevatorDoorBlock.DoorPart.RIGHT;
         } else if (canPair(context.m_43725_(), pos.m_121945_(facing.m_122428_()), facing, link)) {
            part = ElevatorDoorBlock.DoorPart.LEFT;
         }

         return (BlockState)((BlockState)this.m_49966_().m_61124_(FACING, facing)).m_61124_(PART, part);
      }
   }

   private static boolean canPair(BlockGetter level, BlockPos pos, Direction facing, @Nullable BlockPos link) {
      BlockState other = level.m_8055_(pos);
      if (other.m_60734_() instanceof ElevatorDoorBlock
         && other.m_61143_(FACING) == facing
         && other.m_61143_(PART) == ElevatorDoorBlock.DoorPart.SINGLE
         && other.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
         BlockPos otherLink = level.m_7702_(pos) instanceof ElevatorDoorBlockEntity door ? door.getController() : null;
         return Objects.equals(link, otherLink);
      } else {
         return false;
      }
   }

   private static BlockPos partnerPos(BlockState state, BlockPos pos) {
      Direction facing = (Direction)state.m_61143_(FACING);
      return pos.m_121945_(state.m_61143_(PART) == ElevatorDoorBlock.DoorPart.RIGHT ? facing.m_122427_() : facing.m_122428_());
   }

   public void m_6807_(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      if (!level.f_46443_
         && !oldState.m_60713_(state.m_60734_())
         && state.m_61143_(PART) != ElevatorDoorBlock.DoorPart.SINGLE
         && state.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
         BlockPos partner = partnerPos(state, pos);
         BlockState other = level.m_8055_(partner);
         if (other.m_60713_(this)
            && other.m_61143_(FACING) == state.m_61143_(FACING)
            && other.m_61143_(PART) == ElevatorDoorBlock.DoorPart.SINGLE
            && other.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
            level.m_7731_(partner, (BlockState)other.m_61124_(PART, ((ElevatorDoorBlock.DoorPart)state.m_61143_(PART)).opposite()), 3);
         }
      }
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!level.f_46443_
         && !state.m_60713_(newState.m_60734_())
         && state.m_61143_(PART) != ElevatorDoorBlock.DoorPart.SINGLE
         && state.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
         BlockPos partner = partnerPos(state, pos);
         BlockState other = level.m_8055_(partner);
         if (other.m_60713_(this)
            && other.m_61143_(FACING) == state.m_61143_(FACING)
            && other.m_61143_(PART) == ((ElevatorDoorBlock.DoorPart)state.m_61143_(PART)).opposite()
            && other.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER) {
            level.m_7731_(partner, (BlockState)other.m_61124_(PART, ElevatorDoorBlock.DoorPart.SINGLE), 3);
         }
      }

      super.m_6810_(state, level, pos, newState, moving);
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      BlockState mirrored = state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
      return mirror == Mirror.NONE ? mirrored : (BlockState)mirrored.m_61124_(PART, ((ElevatorDoorBlock.DoorPart)mirrored.m_61143_(PART)).opposite());
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return state.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER ? new ElevatorDoorBlockEntity(pos, state) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> m_142354_(Level level, BlockState state, BlockEntityType<T> type) {
      return !level.f_46443_ && state.m_61143_(TallHalves.HALF) == DoubleBlockHalf.LOWER
         ? m_152132_(type, (BlockEntityType)ModBlockEntities.ELEVATOR_DOOR.get(), ElevatorDoorBlockEntity::serverTick)
         : null;
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_) {
         if (level.m_7702_(pos) instanceof ElevatorDoorBlockEntity be) {
            be.setController(ElevatorLinkBlockItem.getLink(stack));
         }

         TallHalves.placeUpper(level, pos, state);
      }
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (TallHalves.towardsPartner(state, direction)) {
         return TallHalves.isPartner(state, neighborState)
            ? (BlockState)((BlockState)((BlockState)state.m_61124_(FACING, (Direction)neighborState.m_61143_(FACING)))
                  .m_61124_(OPEN, (Boolean)neighborState.m_61143_(OPEN)))
               .m_61124_(PART, (ElevatorDoorBlock.DoorPart)neighborState.m_61143_(PART))
            : Blocks.f_50016_.m_49966_();
      } else {
         return super.m_7417_(state, direction, neighborState, level, pos, neighborPos);
      }
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      TallHalves.preventCreativeDrop(level, pos, state, player);
      super.m_5707_(level, pos, state, player);
   }

   public static enum DoorPart implements StringRepresentable {
      SINGLE("single"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private DoorPart(String name) {
         this.name = name;
      }

      public String m_7912_() {
         return this.name;
      }

      public ElevatorDoorBlock.DoorPart opposite() {
         return this == LEFT ? RIGHT : (this == RIGHT ? LEFT : SINGLE);
      }
   }
}
