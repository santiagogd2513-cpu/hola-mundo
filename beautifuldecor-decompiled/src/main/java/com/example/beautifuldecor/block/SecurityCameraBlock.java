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
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final EnumProperty<SecurityCameraBlock.Mount> MOUNT = EnumProperty.m_61587_("mount", SecurityCameraBlock.Mount.class);
   private static final VoxelShape[] WALL_SHAPES = ShapeRotator.all(ModBlock.m_49796_(4.5, 4.0, 3.5, 11.5, 11.5, 16.0));
   private static final VoxelShape CEILING_SHAPE = ModBlock.m_49796_(4.0, 6.0, 4.0, 12.0, 16.0, 12.0);
   private final boolean white;

   public SecurityCameraBlock(Properties properties, boolean white) {
      super(properties);
      this.white = white;
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH)).m_61124_(MOUNT, SecurityCameraBlock.Mount.WALL)
      );
   }

   public boolean isWhite() {
      return this.white;
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, MOUNT});
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      Direction clicked = context.m_43719_();
      if (clicked == Direction.UP) {
         return null;
      } else {
         BlockState state;
         if (clicked == Direction.DOWN) {
            state = (BlockState)((BlockState)this.m_49966_().m_61124_(MOUNT, SecurityCameraBlock.Mount.CEILING)).m_61124_(FACING, context.m_8125_());
         } else {
            state = (BlockState)((BlockState)this.m_49966_().m_61124_(MOUNT, SecurityCameraBlock.Mount.WALL)).m_61124_(FACING, clicked);
         }

         return state.m_60710_(context.m_43725_(), context.m_8083_()) ? state : null;
      }
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      if (state.m_61143_(MOUNT) == SecurityCameraBlock.Mount.CEILING) {
         BlockPos above = pos.m_7494_();
         return level.m_8055_(above).m_60783_(level, above, Direction.DOWN);
      } else {
         Direction behind = ((Direction)state.m_61143_(FACING)).m_122424_();
         BlockPos support = pos.m_121945_(behind);
         return level.m_8055_(support).m_60783_(level, support, (Direction)state.m_61143_(FACING));
      }
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return state.m_60710_(level, pos) ? super.m_7417_(state, direction, neighbor, level, pos, neighborPos) : Blocks.f_50016_.m_49966_();
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return state.m_61143_(MOUNT) == SecurityCameraBlock.Mount.CEILING ? CEILING_SHAPE : WALL_SHAPES[((Direction)state.m_61143_(FACING)).m_122416_()];
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new SecurityCameraBlockEntity(pos, state);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.m_6402_(level, pos, state, placer, stack);
      if (level instanceof ServerLevel sl) {
         SecurityCameraHub hub = SecurityCameraHub.get(sl);
         CameraInfo info = hub.register(pos, "", "", false);
         if (level.m_7702_(pos) instanceof SecurityCameraBlockEntity be) {
            be.applyEdit(sl, info.name(), info.description(), info.rotate());
         }

         if (placer instanceof ServerPlayer player) {
            ModMessages.sendToPlayer(player, new OpenCameraEditPacket(pos));
         }
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openCameraEditScreen(pos));
      }

      return InteractionResult.m_19078_(level.f_46443_);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      if (!state.m_60713_(newState.m_60734_()) && level instanceof ServerLevel sl) {
         SecurityCameraHub.get(sl).remove(sl, pos);
      }

      super.m_6810_(state, level, pos, newState, moving);
   }

   public static enum Mount implements StringRepresentable {
      WALL("wall"),
      CEILING("ceiling");

      private final String id;

      private Mount(String id) {
         this.id = id;
      }

      public String m_7912_() {
         return this.id;
      }
   }
}
