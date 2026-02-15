package padej.soup.base.util.entity;

import lombok.experimental.UtilityClass;
import padej.soup.base.QuickImports;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

@UtilityClass
public class PlayerIntersectionUtil implements QuickImports {

    public String getHealthString(float hp) {
        return String.format("%.1f", hp).replace(",", ".").replace(".0", "");
    }

    public float getHealth(LivingEntity entity) {
        float hp = entity.getHealth() + entity.getAbsorptionAmount();
        return MathHelper.clamp(hp, 0, entity.getMaxHealth());
    }

    public InputUtil.Type getKeyType(int key) {
        return key < 8 ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM;
    }

    public boolean isChat(Screen screen) {
        return screen instanceof ChatScreen;
    }

    public boolean nullCheck() {
        return mc.player == null || mc.world == null;
    }
}
