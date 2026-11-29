package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.TelevisionBlockEntity;
import com.example.beautifuldecor.client.ClientHooks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class TelevisionBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty ON = BooleanProperty.create("on");
   private static final VoxelShape DEFAULT_SHAPE = Shapes.or(
      Shapes.box(0.0, 0.1875, 0.43125, 1.0, 0.8875, 0.53125),
      new VoxelShape[]{Shapes.box(0.25, 0.0, 0.40625, 0.75, 0.09375, 0.59375), Shapes.box(0.4375, 0.09375, 0.45, 0.5625, 0.1875, 0.53125)}
   );
   private final VoxelShape[] shapes;

   public TelevisionBlock(Properties properties) {
      this(properties, DEFAULT_SHAPE);
   }

   public TelevisionBlock(Properties properties, VoxelShape northShape) {
      super(properties);
      this.shapes = ShapeRotator.all(northShape);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(ON, false));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, ON});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shapes[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new TelevisionBlockEntity(pos, state);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openTelevisionScreen(pos));
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public static void applyPath(Level level, BlockPos pos, String path, boolean play) {
      if (!level.isClientSide) {
         if (level.getBlockEntity(pos) instanceof TelevisionBlockEntity tv) {
            String clean = path == null ? "" : path.trim();
            boolean shouldPlay = play && !clean.isEmpty();
            tv.apply(clean, shouldPlay);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BigTelevisionBlock big) {
               big.setOnAllParts(level, pos, state, shouldPlay);
            } else if (state.getBlock() instanceof TelevisionBlock && state.hasProperty(ON)) {
               level.setBlock(pos, (BlockState)state.setValue(ON, shouldPlay), 3);
            }

            level.playSound(null, pos, (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6F, shouldPlay ? 1.2F : 0.85F);
         }
      }
   }
}
