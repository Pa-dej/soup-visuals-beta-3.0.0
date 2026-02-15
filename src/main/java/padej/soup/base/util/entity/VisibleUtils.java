package padej.soup.base.util.entity;

import lombok.experimental.UtilityClass;
import padej.soup.core.server.ServerConfigManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;

@UtilityClass
public class VisibleUtils {

    public enum VisibilityLevel {
        FULLY_VISIBLE,
        PARTIALLY_VISIBLE,
        FULLY_INVISIBLE
    }

    public VisibilityLevel getVisibilityLevel(LivingEntity entity) {
        if (!entity.isInvisible()) {
            return VisibilityLevel.FULLY_VISIBLE;
        }

        if (entity.hasStatusEffect(StatusEffects.GLOWING) || entity.isGlowing()) {
            return VisibilityLevel.PARTIALLY_VISIBLE;
        }

        boolean hasArmor = hasEquippedItems(entity);
        if (hasArmor) {
            return VisibilityLevel.PARTIALLY_VISIBLE;
        }

        return VisibilityLevel.FULLY_INVISIBLE;
    }

    public boolean isFullyVisible(LivingEntity entity) {
        return getVisibilityLevel(entity) == VisibilityLevel.FULLY_VISIBLE;
    }

    public boolean isPartiallyVisible(LivingEntity entity) {
        return getVisibilityLevel(entity) == VisibilityLevel.PARTIALLY_VISIBLE;
    }

    public boolean isFullyInvisible(LivingEntity entity) {
        return getVisibilityLevel(entity) == VisibilityLevel.FULLY_INVISIBLE;
    }

    public boolean canBeTargeted(LivingEntity entity) {
        VisibilityLevel level = getVisibilityLevel(entity);
        String levelName = level.name();
        return ServerConfigManager.canBeTargeted(levelName);
    }

    public boolean shouldShowSkin(LivingEntity entity) {
        VisibilityLevel level = getVisibilityLevel(entity);
        String levelName = level.name();
        return ServerConfigManager.showSkin(levelName);
    }

    public boolean shouldShowName(LivingEntity entity) {
        VisibilityLevel level = getVisibilityLevel(entity);
        String levelName = level.name();
        return ServerConfigManager.showName(levelName);
    }

    public boolean shouldShowHp(LivingEntity entity) {
        VisibilityLevel level = getVisibilityLevel(entity);
        String levelName = level.name();
        return ServerConfigManager.showHp(levelName);
    }

    private boolean hasEquippedItems(LivingEntity entity) {
        for (ItemStack stack : entity.getArmorItems()) {
            if (!stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public String getDisplayName(LivingEntity entity) {
        if (!shouldShowName(entity)) {
            return "???";
        }
        return entity.getName().getString();
    }
}
