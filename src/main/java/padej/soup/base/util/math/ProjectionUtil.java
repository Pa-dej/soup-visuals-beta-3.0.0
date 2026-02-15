package padej.soup.base.util.math;

import lombok.experimental.UtilityClass;
import padej.soup.base.QuickImports;
import padej.soup.base.util.render.Render3DUtil;
import net.minecraft.client.render.Frustum;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector4d;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import padej.soup.base.util.entity.VisibleUtils;

import java.util.Objects;

@UtilityClass
public class ProjectionUtil implements QuickImports {

    public Vector4d getVector4D(Entity ent) {
        Vector4d position = null;
        if (ent != null) {
            for (Vec3d vector : getVec3ds(ent, MathUtil.interpolate(ent))) {
                vector = worldSpaceToScreenSpace(new Vec3d(vector.x, vector.y, vector.z));
                if (vector.z > 0) {
                    if (position == null) position = new Vector4d(vector.x, vector.y, vector.z, 0);
                    position.x = Math.min(vector.x, position.x);
                    position.y = Math.min(vector.y, position.y);
                    position.z = Math.max(vector.x, position.z);
                    position.w = Math.max(vector.y, position.w);
                }
            }
        }
        return position;
    }

    public @NotNull Vec3d worldSpaceToScreenSpace(Vec3d pos) {
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);

        Matrix4f worldMatrix = new Matrix4f(Render3DUtil.lastWorldSpaceMatrix.getPositionMatrix());
        Matrix4f projMatrix = new Matrix4f(Render3DUtil.lastProjMat);

        Vector4f worldPos = new Vector4f((float) pos.x, (float) pos.y, (float) pos.z, 1.0f);
        worldPos.mul(worldMatrix);

        Vector4f clipPos = new Vector4f();
        projMatrix.transform(worldPos, clipPos);

        if (clipPos.w() <= 0.0f) {
            return new Vec3d(0, 0, -1);
        }

        float ndcX = clipPos.x() / clipPos.w();
        float ndcY = clipPos.y() / clipPos.w();
        float ndcZ = clipPos.z() / clipPos.w();

        float screenX = (ndcX * 0.5f + 0.5f) * viewport[2];
        float screenY = (1.0f - (ndcY * 0.5f + 0.5f)) * viewport[3];

        double depth = ndcZ * 0.5 + 0.5;

        return new Vec3d(
                screenX / mc.getWindow().getScaleFactor(),
                screenY / mc.getWindow().getScaleFactor(),
                Math.max(0, Math.min(1, depth))
        );
    }

    public @NotNull Vec3d[] getVec3ds(Entity ent, Vec3d pos) {
        Box axisAlignedBB2 = ent.getBoundingBox();
        Box axisAlignedBB = new Box(
                axisAlignedBB2.minX - ent.getX() + pos.x - 0.1F,
                axisAlignedBB2.minY - ent.getY() + pos.y - 0.1F,
                axisAlignedBB2.minZ - ent.getZ() + pos.z - 0.1F,
                axisAlignedBB2.maxX - ent.getX() + pos.x + 0.1F,
                axisAlignedBB2.maxY - ent.getY() + pos.y + 0.1F,
                axisAlignedBB2.maxZ - ent.getZ() + pos.z + 0.1F
        );
        return new Vec3d[]{
                new Vec3d(axisAlignedBB.minX, axisAlignedBB.minY, axisAlignedBB.minZ),
                new Vec3d(axisAlignedBB.minX, axisAlignedBB.maxY, axisAlignedBB.minZ),
                new Vec3d(axisAlignedBB.maxX, axisAlignedBB.minY, axisAlignedBB.minZ),
                new Vec3d(axisAlignedBB.maxX, axisAlignedBB.maxY, axisAlignedBB.minZ),
                new Vec3d(axisAlignedBB.minX, axisAlignedBB.minY, axisAlignedBB.maxZ),
                new Vec3d(axisAlignedBB.minX, axisAlignedBB.maxY, axisAlignedBB.maxZ),
                new Vec3d(axisAlignedBB.maxX, axisAlignedBB.minY, axisAlignedBB.maxZ),
                new Vec3d(axisAlignedBB.maxX, axisAlignedBB.maxY, axisAlignedBB.maxZ)
        };
    }

    public boolean canSee(Box box) {
        Frustum frustum = mc.worldRenderer.frustum;
        return box != null && frustum != null && frustum.isVisible(box);
    }

    public boolean cantSee(Vector4d vec) {
        return vec == null || (vec.x < 0 && vec.z < 1) || (vec.y < 0 && vec.w < 1);
    }

    public boolean canSeeEntity(Entity entity) {
        if (entity == null || mc.player == null) return false;

        double distance = mc.player.getPos().distanceTo(entity.getPos());
        if (distance > 16.0) return false;
        if (Objects.requireNonNull(mc.player).canSee(entity)) {
            if (entity instanceof net.minecraft.entity.LivingEntity living) {
                return VisibleUtils.canBeTargeted(living);
            }
            return !entity.isInvisible() || entity.isGlowing();
        }
        return false;
    }

    public double centerX(Vector4d vec) {
        return vec.x + (vec.z - vec.x) / 2;
    }

    public Vector4d getVector4DForAnchor(Entity ent, String anchor) {
        if (ent == null) return null;

        Vector4d fullProjection = getVector4D(ent);
        if (fullProjection == null) return null;

        Vec3d entityPos = MathUtil.interpolate(ent);
        Vec3d anchorPos = getAnchorPos(ent, anchor, entityPos);
        Vec3d screenPos = worldSpaceToScreenSpace(anchorPos);

        if (screenPos.z > 0) {
            return new Vector4d(fullProjection.x, screenPos.y, fullProjection.z, fullProjection.w);
        }

        return null;
    }

    private static @NotNull Vec3d getAnchorPos(Entity ent, String anchor, Vec3d entityPos) {
        Box boundingBox = ent.getBoundingBox();
        double height = boundingBox.maxY - boundingBox.minY;

        double yOffset = 0;

        switch (anchor) {
            case "HEAD" -> yOffset = height * 0.85;
            case "BODY" -> yOffset = height * 0.5;
            case "FEET" -> yOffset = 0.1;
        }

        return new Vec3d(entityPos.x, entityPos.y + yOffset, entityPos.z);
    }
}