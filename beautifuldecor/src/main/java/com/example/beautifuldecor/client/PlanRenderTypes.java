package com.example.beautifuldecor.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;

public final class PlanRenderTypes extends RenderType {
   public static final RenderType LINES_THROUGH = RenderType.create(
      "beautifuldecor_plan_lines",
      DefaultVertexFormat.POSITION_COLOR_NORMAL,
      Mode.LINES,
      256,
      false,
      false,
      CompositeState.builder()
         .setShaderState(RENDERTYPE_LINES_SHADER)
         .setLineState(new LineStateShard(OptionalDouble.of(3.0)))
         .setLayeringState(VIEW_OFFSET_Z_LAYERING)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setOutputState(ITEM_ENTITY_TARGET)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setDepthTestState(NO_DEPTH_TEST)
         .createCompositeState(false)
   );
   public static final RenderType LINES_THIN = RenderType.create(
      "beautifuldecor_plan_lines_thin",
      DefaultVertexFormat.POSITION_COLOR_NORMAL,
      Mode.LINES,
      256,
      false,
      false,
      CompositeState.builder()
         .setShaderState(RENDERTYPE_LINES_SHADER)
         .setLineState(new LineStateShard(OptionalDouble.of(1.5)))
         .setLayeringState(VIEW_OFFSET_Z_LAYERING)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setOutputState(ITEM_ENTITY_TARGET)
         .setWriteMaskState(COLOR_WRITE)
         .setCullState(NO_CULL)
         .setDepthTestState(NO_DEPTH_TEST)
         .createCompositeState(false)
   );
   public static final RenderType FACES = RenderType.create(
      "beautifuldecor_plan_faces",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      262144,
      false,
      true,
      CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setDepthTestState(NO_DEPTH_TEST).createCompositeState(false)
   );
   public static final RenderType HOLO_BLOCKS = RenderType.create(
      "beautifuldecor_plan_holo_blocks",
      DefaultVertexFormat.BLOCK,
      Mode.QUADS,
      2097152,
      false,
      false,
      CompositeState.builder()
         .setShaderState(RENDERTYPE_CUTOUT_SHADER)
         .setTextureState(new TextureStateShard(PlanHolo.TEX, false, false))
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setLightmapState(LIGHTMAP)
         .setOutputState(ITEM_ENTITY_TARGET)
         .createCompositeState(false)
   );

   private PlanRenderTypes(
      String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear
   ) {
      super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
   }
}
