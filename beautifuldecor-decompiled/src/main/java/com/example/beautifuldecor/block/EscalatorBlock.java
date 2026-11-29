package com.example.beautifuldecor.block;

import com.example.beautifuldecor.init.ModSounds;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EscalatorBlock extends Block {
   public static final EnumProperty<EscalatorBlock.Side> SIDE = EnumProperty.m_61587_("side", EscalatorBlock.Side.class);
   public static final DirectionProperty FACING = BlockStateProperties.f_61374_;
   public static final EnumProperty<EscalatorBlock.Shape> SHAPE = EnumProperty.m_61587_("shape", EscalatorBlock.Shape.class);
   public static final BooleanProperty REVERSE = BooleanProperty.m_61465_("reverse");
   public static final IntegerProperty SPEED = IntegerProperty.m_61631_("speed", 1, 5);
   public static final IntegerProperty AD = IntegerProperty.m_61631_("ad", 0, 7);
   public static final int MAX_CHAIN = 600;
   private static final double[] TERMINAL = new double[]{0.0125, 0.0156, 0.0208, 0.031, 0.0625};
   private static final VoxelShape[][][] SHAPES = new VoxelShape[4][2][3];
   private static final Direction[] ORDER = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

   private static VoxelShape turn(int f, double x1, double y1, double z1, double x2, double y2, double z2) {
      double a1;
      double a2;
      double b1;
      double b2;
      switch (f) {
         case 1:
            a1 = 16.0 - z2;
            a2 = 16.0 - z1;
            b1 = x1;
            b2 = x2;
            break;
         case 2:
            a1 = 16.0 - x2;
            a2 = 16.0 - x1;
            b1 = 16.0 - z2;
            b2 = 16.0 - z1;
            break;
         case 3:
            a1 = z1;
            a2 = z2;
            b1 = 16.0 - x2;
            b2 = 16.0 - x1;
            break;
         default:
            a1 = x1;
            a2 = x2;
            b1 = z1;
            b2 = z2;
      }

      return Shapes.m_83048_(a1 / 16.0, y1 / 16.0, b1 / 16.0, a2 / 16.0, y2 / 16.0, b2 / 16.0);
   }

   public EscalatorBlock(Properties properties) {
      super(properties);
      this.m_49959_(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(FACING, Direction.NORTH))
                        .m_61124_(SHAPE, EscalatorBlock.Shape.FLAT))
                     .m_61124_(REVERSE, false))
                  .m_61124_(SPEED, 3))
               .m_61124_(AD, 0))
            .m_61124_(SIDE, EscalatorBlock.Side.SINGLE)
      );
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{FACING, SHAPE, REVERSE, SPEED, AD, SIDE});
   }

   private static boolean isPiece(BlockGetter level, BlockPos pos, Direction f) {
      BlockState s = level.m_8055_(pos);
      return s.m_60734_() instanceof EscalatorBlock && s.m_61143_(FACING) == f;
   }

   public static EscalatorBlock.Shape shapeFor(BlockGetter level, BlockPos pos, Direction f) {
      boolean ahead = isPiece(level, pos.m_121945_(f), f);
      boolean aheadUp = isPiece(level, pos.m_121945_(f).m_7494_(), f);
      return !ahead && aheadUp ? EscalatorBlock.Shape.UP : EscalatorBlock.Shape.FLAT;
   }

   private static void refresh(Level level, BlockPos pos, Direction f) {
      BlockPos back = pos.m_121945_(f.m_122424_());

      for (BlockPos p : new BlockPos[]{pos, back, back.m_7495_()}) {
         BlockState s = level.m_8055_(p);
         if (s.m_60734_() instanceof EscalatorBlock && s.m_61143_(FACING) == f) {
            EscalatorBlock.Shape want = shapeFor(level, p, f);
            if (s.m_61143_(SHAPE) != want) {
               level.m_7731_(p, (BlockState)s.m_61124_(SHAPE, want), 2);
            }
         }
      }
   }

   public BlockState m_5573_(BlockPlaceContext context) {
      Direction f = context.m_8125_();
      BlockPos pos = context.m_8083_();
      Level level = context.m_43725_();
      if (!level.m_8055_(pos.m_121945_(f.m_122427_())).m_60629_(context)) {
         return null;
      } else {
         BlockState st = (BlockState)((BlockState)((BlockState)((BlockState)this.m_49966_().m_61124_(FACING, f)).m_61124_(SIDE, EscalatorBlock.Side.LEFT))
               .m_61124_(SHAPE, shapeFor(level, pos, f)))
            .m_61124_(AD, Math.floorMod(pos.m_123341_() + pos.m_123343_() + 2 * pos.m_123342_(), 8));

         for (BlockPos n : new BlockPos[]{pos.m_121945_(f.m_122424_()), pos.m_121945_(f.m_122424_()).m_7495_(), pos.m_121945_(f), pos.m_121945_(f).m_7494_()}) {
            BlockState s = level.m_8055_(n);
            if (s.m_60734_() instanceof EscalatorBlock && s.m_61143_(FACING) == f) {
               return (BlockState)((BlockState)st.m_61124_(REVERSE, (Boolean)s.m_61143_(REVERSE))).m_61124_(SPEED, (Integer)s.m_61143_(SPEED));
            }
         }

         return st;
      }
   }

   public void m_6402_(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      if (state.m_61143_(SIDE) == EscalatorBlock.Side.LEFT) {
         Direction f = (Direction)state.m_61143_(FACING);
         BlockPos r = pos.m_121945_(f.m_122427_());
         level.m_7731_(
            r,
            (BlockState)((BlockState)((BlockState)state.m_61124_(SIDE, EscalatorBlock.Side.RIGHT)).m_61124_(SHAPE, shapeFor(level, r, f)))
               .m_61124_(AD, Math.floorMod(r.m_123341_() + r.m_123343_() + 2 * r.m_123342_(), 8)),
            3
         );
      }
   }

   public BlockState m_7417_(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      EscalatorBlock.Side side = (EscalatorBlock.Side)state.m_61143_(SIDE);
      if (side != EscalatorBlock.Side.SINGLE) {
         Direction f = (Direction)state.m_61143_(FACING);
         Direction toSibling = side == EscalatorBlock.Side.LEFT ? f.m_122427_() : f.m_122428_();
         if (dir == toSibling
            && (
               !(neighbor.m_60734_() instanceof EscalatorBlock)
                  || neighbor.m_61143_(FACING) != f
                  || neighbor.m_61143_(SIDE) != (side == EscalatorBlock.Side.LEFT ? EscalatorBlock.Side.RIGHT : EscalatorBlock.Side.LEFT)
            )) {
            return Blocks.f_50016_.m_49966_();
         }
      }

      return super.m_7417_(state, dir, neighbor, level, pos, neighborPos);
   }

   public void m_5707_(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.f_46443_ && !player.m_7500_() && state.m_61143_(SIDE) == EscalatorBlock.Side.RIGHT) {
         Block.m_49840_(level, pos, new ItemStack(this.m_5456_()));
      }

      super.m_5707_(level, pos, state, player);
   }

   public void m_6807_(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
      if (!level.f_46443_ && !old.m_60713_(this)) {
         refresh(level, pos, (Direction)state.m_61143_(FACING));
      }

      super.m_6807_(state, level, pos, old, moving);
   }

   public void m_6810_(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
      super.m_6810_(state, level, pos, newState, moving);
      if (!level.f_46443_ && !(newState.m_60734_() instanceof EscalatorBlock)) {
         refresh(level, pos, (Direction)state.m_61143_(FACING));
      }
   }

   public static Set<BlockPos> chain(Level level, BlockPos start) {
      BlockState first = level.m_8055_(start);
      Set<BlockPos> seen = new HashSet<>();
      if (!(first.m_60734_() instanceof EscalatorBlock)) {
         return seen;
      } else {
         Direction f = (Direction)first.m_61143_(FACING);
         ArrayDeque<BlockPos> todo = new ArrayDeque<>();
         todo.add(start);
         seen.add(start);

         while (!todo.isEmpty() && seen.size() < 600) {
            BlockPos p = todo.poll();
            BlockState ps = level.m_8055_(p);
            EscalatorBlock.Side sd = (EscalatorBlock.Side)ps.m_61143_(SIDE);
            BlockPos sibling = sd == EscalatorBlock.Side.LEFT ? p.m_121945_(f.m_122427_()) : (sd == EscalatorBlock.Side.RIGHT ? p.m_121945_(f.m_122428_()) : p);

            for (BlockPos n : new BlockPos[]{
               p.m_121945_(f), p.m_121945_(f).m_7494_(), p.m_121945_(f.m_122424_()), p.m_121945_(f.m_122424_()).m_7495_(), sibling
            }) {
               if (!seen.contains(n) && isPiece(level, n, f) && sameWidth(level, p, n, sd)) {
                  seen.add(n);
                  todo.add(n);
               }
            }
         }

         return seen;
      }
   }

   private static boolean sameWidth(Level level, BlockPos from, BlockPos to, EscalatorBlock.Side fromSide) {
      EscalatorBlock.Side other = (EscalatorBlock.Side)level.m_8055_(to).m_61143_(SIDE);
      if (fromSide != EscalatorBlock.Side.SINGLE && other != EscalatorBlock.Side.SINGLE) {
         Direction f = (Direction)level.m_8055_(from).m_61143_(FACING);
         boolean sibling = to.equals(fromSide == EscalatorBlock.Side.LEFT ? from.m_121945_(f.m_122427_()) : from.m_121945_(f.m_122428_()));
         return sibling ? other != fromSide : other == fromSide;
      } else {
         return fromSide == other;
      }
   }

   private static int dirIndex(Direction f) {
      return f == Direction.EAST ? 1 : (f == Direction.SOUTH ? 2 : (f == Direction.WEST ? 3 : 0));
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPES[dirIndex((Direction)state.m_61143_(FACING))][state.m_61143_(SHAPE) == EscalatorBlock.Shape.UP ? 1 : 0][((EscalatorBlock.Side)state.m_61143_(
            SIDE
         ))
         .ordinal()];
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.m_5940_(state, level, pos, context);
   }

   public void m_141947_(Level level, BlockPos pos, BlockState state, Entity entity) {
      boolean player = entity instanceof Player;
      if (level.f_46443_ == player) {
         boolean living = entity instanceof LivingEntity;
         if (living || entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            if (!entity.m_6144_()) {
               Direction dir = state.m_61143_(REVERSE) ? ((Direction)state.m_61143_(FACING)).m_122424_() : (Direction)state.m_61143_(FACING);
               double vt = TERMINAL[Mth.m_14045_((Integer)state.m_61143_(SPEED), 1, 5) - 1];
               Vec3 motion = entity.m_20184_();
               if (living) {
                  double push = vt / 1.2 * (state.m_61143_(SHAPE) == EscalatorBlock.Shape.UP ? 1.18 : 1.0);
                  entity.m_20334_(motion.f_82479_ + dir.m_122429_() * push, motion.f_82480_, motion.f_82481_ + dir.m_122431_() * push);
               } else {
                  entity.m_20334_(dir.m_122429_() * vt * 1.7, motion.f_82480_, dir.m_122431_() * vt * 1.7);
               }
            }
         }
      }
   }

   public void m_214162_(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (random.m_188503_(48) == 0) {
         level.m_7785_(
            pos.m_123341_() + 0.5,
            pos.m_123342_() + 0.5,
            pos.m_123343_() + 0.5,
            (SoundEvent)ModSounds.ESCALATOR_HUM.get(),
            SoundSource.BLOCKS,
            0.18F,
            0.85F + ((Integer)state.m_61143_(SPEED)).intValue() * 0.06F,
            false
         );
      }
   }

   public BlockState m_6843_(BlockState state, Rotation rotation) {
      return (BlockState)state.m_61124_(FACING, rotation.m_55954_((Direction)state.m_61143_(FACING)));
   }

   public BlockState m_6943_(BlockState state, Mirror mirror) {
      return state.m_60717_(mirror.m_54846_((Direction)state.m_61143_(FACING)));
   }

   public boolean m_7420_(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   static {
      for (int f = 0; f < 4; f++) {
         for (int side = 0; side < 3; side++) {
            boolean wl = side != 2;
            boolean wr = side != 1;
            VoxelShape flat = turn(f, 0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
            if (wl) {
               flat = Shapes.m_83110_(flat, turn(f, 0.0, 0.0, 0.0, 2.0, 24.0, 16.0));
            }

            if (wr) {
               flat = Shapes.m_83110_(flat, turn(f, 14.0, 0.0, 0.0, 16.0, 24.0, 16.0));
            }

            SHAPES[f][0][side] = flat.m_83296_();
            VoxelShape up = Shapes.m_83040_();

            for (int i = 0; i < 8; i++) {
               double z1 = 16 - 2 * (i + 1);
               double z2 = 16 - 2 * i;
               double top = 4 + 2 * i;
               up = Shapes.m_83110_(up, turn(f, 0.0, 0.0, z1, 16.0, top, z2));
               if (wl) {
                  up = Shapes.m_83110_(up, turn(f, 0.0, 0.0, z1, 2.0, Math.min(32.0, top + 22.0), z2));
               }

               if (wr) {
                  up = Shapes.m_83110_(up, turn(f, 14.0, 0.0, z1, 16.0, Math.min(32.0, top + 22.0), z2));
               }
            }

            SHAPES[f][1][side] = up.m_83296_();
         }
      }
   }

   public static enum Shape implements StringRepresentable {
      FLAT("flat"),
      UP("up");

      private final String name;

      private Shape(String name) {
         this.name = name;
      }

      public String m_7912_() {
         return this.name;
      }
   }

   public static enum Side implements StringRepresentable {
      SINGLE("single"),
      LEFT("left"),
      RIGHT("right");

      private final String name;

      private Side(String name) {
         this.name = name;
      }

      public String m_7912_() {
         return this.name;
      }
   }
}
