package com.example.beautifuldecor.block;

import com.example.beautifuldecor.block.entity.SecurityCameraBlockEntity;
import com.example.beautifuldecor.camera.CameraInfo;
import com.example.beautifuldecor.camera.SecurityCameraHub;
import com.example.beautifuldecor.client.ClientHooks;
import com.example.beautifuldecor.network.ModMessages;
import com.example.beautifuldecor.network.OpenCameraEditPacket;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class SecurityCameraBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<SecurityCameraBlock.Mount> MOUNT = EnumProperty.create("mount", SecurityCameraBlock.Mount.class);
   private static final VoxelShape[] WALL_SHAPES = ShapeRotator.all(ModBlock.box(4.5, 4.0, 3.5, 11.5, 11.5, 16.0));
   private static final VoxelShape CEILING_SHAPE = ModBlock.box(4.0, 6.0, 4.0, 12.0, 16.0, 12.0);
   private final boolean white;

   public SecurityCameraBlock(Properties properties, boolean white) {
      super(properties);
      this.white = white;
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(MOUNT, SecurityCameraBlock.Mount.WALL)
      );
   }

   public boolean isWhite() {
      return this.white;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, MOUNT});
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction clicked = context.getClickedFace();
      if (clicked == Direction.UP) {
         return null;
      } else {
         BlockState state;
         if (clicked == Direction.DOWN) {
            state = (BlockState)((BlockState)this.defaultBlockState().setValue(MOUNT, SecurityCameraBlock.Mount.CEILING)).setValue(FACING, context.getHorizontalDirection());
         } else {
            state = (BlockState)((BlockState)this.defaultBlockState().setValue(MOUNT, SecurityCameraBlock.Mount.WALL)).setValue(FACING, clicked);
         }

         return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
      }
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      if (state.getValue(MOUNT) == SecurityCameraBlock.Mount.CEILING) {
         BlockPos above = pos.above();
         return level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
      } else {
         Direction behind = ((Direction)state.getValue(FACING)).getOpposite();
         BlockPos support = pos.relative(behind);
         return level.getBlockState(support).isFaceSturdy(level, support, (Direction)state.getValue(FACING));
      }
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return state.canSurvive(level, pos) ? super.updateShape(state, direction, neighbor, level, pos, neighborPos) : Blocks.AIR.defaultBlockState();
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.getValue(MOUNT) == SecurityCameraBlock.Mount.CEILING ? CEILING_SHAPE : WALL_SHAPES[((Direction)state.getValue(FACING)).get2DDataValue()];
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new SecurityCameraBlockEntity(pos, state);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (level instanceof ServerLevel sl) {
         SecurityCameraHub hub = SecurityCameraHub.get(sl);
         CameraInfo info = hub.register(pos, "", "", false);
         if (level.getBlockEntity(pos) instanceof SecurityCameraBlockEntity be) {
            be.applyEdit(sl, info.name(), info.description(), info.rotate());
         }

         if (placer instanceof ServerPlayer player) {
            ModMessages.sendToPlayer(player, new OpenCameraEditPacket(pos));
         }
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openCameraEditScreen(pos));
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) {
         SecurityCameraHub.get(sl).remove(sl, pos);
      }

      super.onRemove(state, level, pos, newState, moving);
   }

   public static enum Mount implements StringRepresentable {
      WALL("wall"),
      CEILING("ceiling");

      private final String id;

      private Mount(String id) {
         this.id = id;
      }

      public String getSerializedName() {
         return this.id;
      }
   }
}
