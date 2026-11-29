package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.LightSwitchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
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

public class ToggleBlock extends Block {
   public static final BooleanProperty OPEN = BooleanProperty.create("open");
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final VoxelShape DOOR_SHAPE = Shapes.box(0.0, 0.0, 0.375, 1.0, 2.0, 0.625);
   public static final VoxelShape SMALL_SHAPE = Shapes.box(0.2, 0.0, 0.2, 0.8, 0.6, 0.8);
   public static final VoxelShape DOG_DOOR_SHAPE = Shapes.box(0.125, 0.0, 0.375, 0.875, 0.75, 0.625);
   private final VoxelShape shape;
   private final VoxelShape[] rotatedShapes;
   private final boolean isLight;

   public ToggleBlock(Properties properties, VoxelShape shape, boolean isLight) {
      super(properties);
      this.shape = shape;
      this.isLight = isLight;
      this.rotatedShapes = isLight ? null : ShapeRotator.all(shape);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(OPEN, Boolean.FALSE)).setValue(FACING, Direction.NORTH));
   }

   public ToggleBlock(Properties properties) {
      this(properties, DOOR_SHAPE, false);
   }

   public ToggleBlock(Properties properties, boolean unusedGarageFlag) {
      this(properties, DOOR_SHAPE, false);
   }

   public boolean isSwitchableLight() {
      return this.isLight;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{OPEN, FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())).setValue(OPEN, false);
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   private VoxelShape shapeFor(BlockState state) {
      return this.rotatedShapes == null ? this.shape : this.rotatedShapes[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapeFor(state);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.getValue(OPEN) ? Shapes.empty() : this.shapeFor(state);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         if (this.isLight && LightSwitchBlockEntity.tryLinkActiveSwitch(level, pos, player)) {
            return InteractionResult.SUCCESS;
         }

         boolean open = !(Boolean)state.getValue(OPEN);
         level.setBlock(pos, (BlockState)state.setValue(OPEN, open), 3);
         if (this.isLight) {
            level.playSound(null, pos, open ? SoundEvents.BOTTLE_FILL_DRAGONBREATH : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, open ? 1.2F : 0.8F);
         } else {
            level.playSound(null, pos, open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.0F);
         }
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }
}
