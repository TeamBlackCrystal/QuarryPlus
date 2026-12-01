package com.yogpc.qp.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.yogpc.qp.entity.EntityLaser;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderEntityLaser extends Render {
  public static IIcon[] icons;
  public static RenderEntityLaser INSTANCE = new RenderEntityLaser();

  private RenderEntityLaser() {}

  @Override
  protected ResourceLocation getEntityTexture(final Entity entity) {
    return TextureMap.locationBlocksTexture;
  }

  @Override
  public void doRender(final Entity e, final double i, final double j, final double k,
      final float f, final float f1) {
    if (e.isDead)
      return;
    // (i, j, k) is already the entity position relative to the camera. Translating to the
    // absolute world position and back loses float precision and makes the model jitter.
    final EntityLaser ed = (EntityLaser) e;
    // A beam glows. Left to the defaults it takes the light level at its origin corner, which can
    // be 256 blocks away, underground or in an unloaded chunk, and then renders black.
    GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
    GL11.glDisable(GL11.GL_LIGHTING);
    OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
    doRender(this.renderManager.renderEngine, i, j, k, ed.iSize, ed.jSize, ed.kSize, ed.texture);
    GL11.glPopAttrib();
  }

  /**
   * Draw the quarry arm. Positions are world coordinates; (ox, oy, oz) is the offset that turns
   * them into camera-relative ones, added in double precision before anything reaches OpenGL.
   */
  static void doRender(final TextureManager tm, final double ox, final double oy, final double oz,
      final double posX, final double posY, final double posZ, final double headX,
      final double headY, final double headZ, final double armXSize, final double armZSize) {
    doRender(tm, ox + posX, oy + posY, oz + headZ + 0.25, armXSize, 0.5, 0.5, EntityLaser.DRILL);
    doRender(tm, ox + headX + 0.25, oy + headY + 1, oz + headZ + 0.25, 0.5, posY - headY - 1,
        0.5, EntityLaser.DRILL);
    doRender(tm, ox + headX + 0.25, oy + posY, oz + posZ, 0.5, 0.5, armZSize, EntityLaser.DRILL);
    doRender(tm, ox + headX + 0.4, oy + headY, oz + headZ + 0.4, 0.2, 1, 0.2,
        EntityLaser.DRILL_HEAD);
  }

  private static final RenderBlocks rb = new RenderBlocks();

  private static void doRender(final TextureManager tm, final double i, final double j,
      final double k, final double iSize, final double jSize, final double kSize, final int tex) {
    GL11.glPushMatrix();
    GL11.glTranslated(i, j, k);
    tm.bindTexture(TextureMap.locationBlocksTexture);
    IIcon texture = icons[tex];
    if (texture == null)
      texture = Blocks.sand.getBlockTextureFromSide(0);
    final Tessellator t = Tessellator.instance;
    // One draw call for the whole box. It is built from unit cubes so that the texture repeats
    // per block; issuing a draw call (plus a matrix push) per cube was the bulk of the cost, and
    // a marker beam is up to 512 cubes long.
    t.startDrawingQuads();
    for (int iBase = 0; iBase < iSize; ++iBase)
      for (int jBase = 0; jBase < jSize; ++jBase)
        for (int kBase = 0; kBase < kSize; ++kBase) {
          final double remainX = iSize - iBase;
          final double remainY = jSize - jBase;
          final double remainZ = kSize - kBase;
          rb.setRenderBounds(0, 0, 0, remainX > 1.0 ? 1.0 : remainX, remainY > 1.0 ? 1.0 : remainY,
              remainZ > 1.0 ? 1.0 : remainZ);
          // Lighting is enabled while this runs; without explicit normals every face is shaded
          // with whatever normal the previously drawn object left behind.
          t.setNormal(0, -1, 0);
          rb.renderFaceYNeg(Blocks.sand, iBase, jBase, kBase, texture);
          t.setNormal(0, 1, 0);
          rb.renderFaceYPos(Blocks.sand, iBase, jBase, kBase, texture);
          t.setNormal(0, 0, -1);
          rb.renderFaceZNeg(Blocks.sand, iBase, jBase, kBase, texture);
          t.setNormal(0, 0, 1);
          rb.renderFaceZPos(Blocks.sand, iBase, jBase, kBase, texture);
          t.setNormal(-1, 0, 0);
          rb.renderFaceXNeg(Blocks.sand, iBase, jBase, kBase, texture);
          t.setNormal(1, 0, 0);
          rb.renderFaceXPos(Blocks.sand, iBase, jBase, kBase, texture);
        }
    t.draw();
    GL11.glPopMatrix();
  }
}