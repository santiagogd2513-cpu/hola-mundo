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
   public static final DirectionProperty FACING = BlockStateProperties.f_61372_;
   private static final VoxelShape NORTH = ModBlock.m_49796_(2.0, 2.0, 13.0, 14.0, 14.0, 16.0);
   private static final VoxelShape SOUTH = ModBlock.m_49796_(2.0, 2.0, 0.0, 14.0, 14.0, 3.0);
   private static final VoxelShape WEST = ModBlock.m_49796_(13.0, 2.0, 2.0, 16.0, 14.0, 14.0);
   private static final VoxelShape EAST = ModBlock.m_49796_(0.0, 2.0, 2.0, 3.0, 14.0, 14.0);
   private static final VoxelShape UP = ModBlock.m_49796_(2.0, 0.0, 2.0, 14.0, 3.0, 14.0);
   private static final VoxelShape DOWN = ModBlock.m_49796_(2.0, 13.0, 2.0, 14.0, 16.0, 14.0);

   public ElevatorDisplayBlock(Properties properties) {
      super(properties);
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING});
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

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.m_61143_(FACING));
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return shapeFor((Direction)state.m_61143_(FACING));
   }

   @Nullable
   public BlockState m_5573_(BlockPlaceContext context) {
      BlockState state = (BlockState)this.m_49966_().m_61124_(FACING, context.m_43719_());
      return state.m_60710_(context.m_43725_(), context.m_8083_()) ? state : null;
   }

   public boolean m_7898_(BlockState state, LevelReader level, BlockPos pos) {
      Direction facing = (Direction)state.m_61143_(FACING);
      BlockPos support = pos.m_121945_(facing.m_122424_());
      return level.m_8055_(support).m_60783_(level, support, facing);
   }

   public BlockState m_7417_(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == ((Direction)state.m_61143_(FACING)).m_122424_() && !state.m_60710_(level, pos)
         ? Blocks.f_50016_.m_49966_()
         : super.m_7417_(state, direction, neighborState, level, pos, neighborPos);
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity m_142194_(BlockPos pos, BlockState state) {
      return new ElevatorDisplayBlockEntity(pos, state);
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (!level.f_46443_ && level.m_7702_(pos) instanceof ElevatorDisplayBlockEntity be) {
         be.setController(ElevatorLinkBlockItem.getLink(stack));
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.f_46443_) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer serverPlayer && level.m_7702_(pos) instanceof ElevatorDisplayBlockEntity be) {
         BlockPos controller = be.getController();
         if (controller == null) {
            player.m_5661_(Component.m_237115_("message.beautifuldecor.elevator.unlinked"), true);
            return InteractionResult.CONSUME;
         } else if (level.m_46749_(controller) && level.m_7702_(controller) instanceof ElevatorControllerBlockEntity) {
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
            player.m_5661_(Component.m_237115_("message.beautifuldecor.elevator.missing"), true);
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.CONSUME;
      }
   }
}
