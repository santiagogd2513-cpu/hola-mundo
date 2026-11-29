package com.example.beautifuldecor.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.LineStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;

public final class PlanRenderTypes extends RenderType {
   public static final RenderType LINES_THROUGH = RenderType.m_173215_(
      "beautifuldecor_plan_lines",
      DefaultVertexFormat.f_166851_,
      Mode.LINES,
      256,
      false,
      false,
      CompositeState.m_110628_()
         .m_173292_(f_173095_)
         .m_110673_(new LineStateShard(OptionalDouble.of(3.0)))
         .m_110669_(f_110119_)
         .m_110685_(f_110139_)
         .m_110675_(f_110129_)
         .m_110687_(f_110115_)
         .m_110661_(f_110110_)
         .m_110663_(f_110111_)
         .m_110691_(false)
   );
   public static final RenderType LINES_THIN = RenderType.m_173215_(
      "beautifuldecor_plan_lines_thin",
      DefaultVertexFormat.f_166851_,
      Mode.LINES,
      256,
      false,
      false,
      CompositeState.m_110628_()
         .m_173292_(f_173095_)
         .m_110673_(new LineStateShard(OptionalDouble.of(1.5)))
         .m_110669_(f_110119_)
         .m_110685_(f_110139_)
         .m_110675_(f_110129_)
         .m_110687_(f_110115_)
         .m_110661_(f_110110_)
         .m_110663_(f_110111_)
         .m_110691_(false)
   );
   public static final RenderType FACES = RenderType.m_173215_(
      "beautifuldecor_plan_faces",
      DefaultVertexFormat.f_85815_,
      Mode.QUADS,
      262144,
      false,
      true,
      CompositeState.m_110628_().m_173292_(f_173104_).m_110685_(f_110139_).m_110687_(f_110115_).m_110661_(f_110110_).m_110663_(f_110111_).m_110691_(false)
   );
   public static final RenderType HOLO_BLOCKS = RenderType.m_173215_(
      "beautifuldecor_plan_holo_blocks",
      DefaultVertexFormat.f_85811_,
      Mode.QUADS,
      2097152,
      false,
      false,
      CompositeState.m_110628_()
         .m_173292_(f_173107_)
         .m_173290_(new TextureStateShard(PlanHolo.TEX, false, false))
         .m_110685_(f_110139_)
         .m_110671_(f_110152_)
         .m_110675_(f_110129_)
         .m_110691_(false)
   );

   private PlanRenderTypes(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
   }
}
