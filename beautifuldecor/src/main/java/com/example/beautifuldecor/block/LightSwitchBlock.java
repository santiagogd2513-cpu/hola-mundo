package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.LightSwitchBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LightSwitchBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty ON = BooleanProperty.create("on");
   private static final VoxelShape NORTH_SHAPE = Shapes.box(0.25, 0.25, 0.6875, 0.75, 0.75, 1.0);
   private static final VoxelShape SOUTH_SHAPE = Shapes.box(0.25, 0.25, 0.0, 0.75, 0.75, 0.3125);
   private static final VoxelShape EAST_SHAPE = Shapes.box(0.0, 0.25, 0.25, 0.3125, 0.75, 0.75);
   private static final VoxelShape WEST_SHAPE = Shapes.box(0.6875, 0.25, 0.25, 1.0, 0.75, 0.75);

   public LightSwitchBlock(Properties properties) {
      super(properties);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(ON, false));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, ON});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction clickedFace = context.getClickedFace();
      Direction facing = clickedFace.getAxis().isHorizontal() ? clickedFace : context.getHorizontalDirection().getOpposite();
      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(ON, false);
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      Direction wallDirection = ((Direction)state.getValue(FACING)).getOpposite();
      BlockPos wallPos = pos.relative(wallDirection);
      return level.getBlockState(wallPos).isFaceSturdy(level, wallPos, (Direction)state.getValue(FACING));
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == ((Direction)state.getValue(FACING)).getOpposite() && !this.canSurvive(state, level, pos)
         ? Blocks.AIR.defaultBlockState()
         : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch ((Direction)state.getValue(FACING)) {
         case NORTH -> NORTH_SHAPE;
         case SOUTH -> SOUTH_SHAPE;
         case EAST -> EAST_SHAPE;
         case WEST -> WEST_SHAPE;
         default -> Shapes.block();
      };
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new LightSwitchBlockEntity(pos, state);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide) {
         if (level.getBlockEntity(pos) instanceof LightSwitchBlockEntity lightSwitch) {
            lightSwitch.clearLinkedLights();
         }

         if (stack.hasTag() && stack.getTag().contains("BlockEntityTag", 10)) {
            CompoundTag blockEntityTag = stack.getTag().getCompound("BlockEntityTag");
            blockEntityTag.remove("LinkedLights");
         }
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (player.isShiftKeyDown()) {
         if (!level.isClientSide) {
            LightSwitchBlockEntity.toggleLinkMode(level, pos, player);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      } else {
         if (!level.isClientSide) {
            boolean turnOn = !(Boolean)state.getValue(ON);
            if (level.getBlockEntity(pos) instanceof LightSwitchBlockEntity lightSwitch) {
               turnOn = lightSwitch.toggleLights();
            }

            level.setBlock(pos, (BlockState)state.setValue(ON, turnOn), 3);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55F, turnOn ? 0.85F : 0.65F);
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }
}
