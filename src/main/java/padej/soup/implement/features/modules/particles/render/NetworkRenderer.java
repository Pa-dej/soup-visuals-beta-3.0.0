package padej.soup.implement.features.modules.particles.render;

import com.mojang.blaze3d.systems.RenderSystem;
import padej.soup.api.feature.module.IParticleModule;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.particle.ParticleColorUtil;
import padej.soup.base.util.spatial.SpatialGrid3D;
import padej.soup.implement.features.modules.particles.types.WorldParticle;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NetworkRenderer {

    public static void renderNetworkLinks(MatrixStack matrices, List<WorldParticle> networkParticles,
                                         SpatialGrid3D<WorldParticle> spatialGrid, long currentTime,
                                         float maxLinkDistance, IParticleModule module) {
        if (networkParticles.size() < 2 || spatialGrid == null) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        RenderSystem.enableDepthTest();

        int lineCount = 0;

        Set<ParticlePair> processedPairs = new HashSet<>();

        for (WorldParticle p1 : networkParticles) {
            double posX1 = MathUtil.interpolate(p1.getPx(), p1.getX());
            double posY1 = MathUtil.interpolate(p1.getPy(), p1.getY()) + 0.1;
            double posZ1 = MathUtil.interpolate(p1.getPz(), p1.getZ());

            List<SpatialGrid3D.GridEntry<WorldParticle>> nearbyEntries = spatialGrid.queryRadiusWithPositions(
                (float) posX1, (float) posY1, (float) posZ1, maxLinkDistance
            );

            for (SpatialGrid3D.GridEntry<WorldParticle> entry : nearbyEntries) {
                WorldParticle p2 = entry.getObject();

                if (p1 == p2) continue;

                ParticlePair pair = new ParticlePair(p1, p2);
                if (processedPairs.contains(pair)) continue;
                processedPairs.add(pair);

                double posX2 = MathUtil.interpolate(p2.getPx(), p2.getX());
                double posY2 = MathUtil.interpolate(p2.getPy(), p2.getY()) + 0.1;
                double posZ2 = MathUtil.interpolate(p2.getPz(), p2.getZ());

                double dx = posX2 - posX1;
                double dy = posY2 - posY1;
                double dz = posZ2 - posZ1;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

                if (dist < maxLinkDistance && dist > 0.01) {
                    float lineAlpha = (float) (1.0 - (dist / maxLinkDistance));

                    float particleAlpha1 = p1.getAlpha();
                    float particleAlpha2 = p2.getAlpha();

                    float alpha = Math.min(lineAlpha, Math.min(particleAlpha1, particleAlpha2));

                    int color1, color2;
                    if (module.getColorMode().isSelected("Sync")) {
                        int baseColor = ColorUtil.getClientColor();
                        color1 = ColorUtil.multAlpha(baseColor, alpha);
                        color2 = color1;
                    } else if (module.getColorMode().isSelected("Vanilla")) {
                        color1 = ColorUtil.multAlpha(p1.getColor().getRGB(), alpha);
                        color2 = ColorUtil.multAlpha(p2.getColor().getRGB(), alpha);
                    } else {
                        int[] colors = module.getCustomColors();
                        if (colors != null && colors.length > 0) {
                            if (module.getColorAnimation().isSelected("Vertex")) {
                                int offset1 = System.identityHashCode(p1) % 360;
                                int offset2 = System.identityHashCode(p2) % 360;
                                color1 = ParticleColorUtil.getVertexGradientColor(offset1, colors, alpha);
                                color2 = ParticleColorUtil.getVertexGradientColor(offset2, colors, alpha);
                            } else {
                                color1 = ParticleColorUtil.getWaveColor(colors, alpha, p1.getColorOffset());
                                color2 = ParticleColorUtil.getWaveColor(colors, alpha, p2.getColorOffset());
                            }
                        } else {
                            color1 = ColorUtil.multAlpha(0xFFFFFFFF, alpha);
                            color2 = color1;
                        }
                    }

                    bufferBuilder.vertex(matrix, (float) posX1, (float) posY1, (float) posZ1)
                            .color(((color1 >> 16) & 0xFF) / 255f,
                                   ((color1 >> 8) & 0xFF) / 255f,
                                   (color1 & 0xFF) / 255f,
                                   ((color1 >> 24) & 0xFF) / 255f);

                    bufferBuilder.vertex(matrix, (float) posX2, (float) posY2, (float) posZ2)
                            .color(((color2 >> 16) & 0xFF) / 255f,
                                   ((color2 >> 8) & 0xFF) / 255f,
                                   (color2 & 0xFF) / 255f,
                                   ((color2 >> 24) & 0xFF) / 255f);
                    lineCount++;
                }
            }
        }

        if (lineCount > 0) {
            BufferRenderer.drawWithGlobalProgram(bufferBuilder.end());
        }

        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
    }

    private record ParticlePair(WorldParticle p1, WorldParticle p2) {
        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof ParticlePair(WorldParticle other1, WorldParticle other2))) return false;
            return (p1 == other1 && p2 == other2) || (p1 == other2 && p2 == other1);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(p1) + System.identityHashCode(p2);
        }
    }
}
