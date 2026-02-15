package padej.soup.implement.features.modules.hud;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BindSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.keyboard.KeyEvent;
import padej.soup.implement.features.modules.particles.TotemParticles;
import padej.soup.implement.menu.MenuScreen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TotemPop extends Module {

    public static TotemPop getInstance() {
        return Instance.get(TotemPop.class);
    }

    public ValueSetting totemSize = new ValueSetting("setting.totempop.size.name", "setting.totempop.size.desc")
            .setValue(0.4f).range(0.1f, 1.0f);

    public ValueSetting totemAlpha = new ValueSetting("setting.totempop.alpha.name", "setting.totempop.alpha.desc")
            .setValue(0.9f).range(0.1f, 1.0f);

    public ValueSetting totemVolume = new ValueSetting("setting.totempop.volume.name", "setting.totempop.volume.desc")
            .setValue(1.0f).range(0.0f, 1.0f);

    BindSetting fakeTotemKey = new BindSetting("setting.totempop.fakekey.name", "setting.totempop.fakekey.desc")
            .setKey(GLFW.GLFW_KEY_P);

    public TotemPop() {
        super("module.totempop.name", ModuleCategory.HUD);
        setup(totemSize, totemAlpha, totemVolume, fakeTotemKey);
    }

    @EventHandler
    public void onKey(KeyEvent event) {
        if (mc.currentScreen instanceof MenuScreen || mc.currentScreen == null) {
            if (event.key() == fakeTotemKey.getKey() && event.action() == 1 && mc.currentScreen == null) {
                if (mc.player != null && mc.world != null) {
                    playFakeTotemEffect(mc.player);
                }
            }
        }
    }

    private void playFakeTotemEffect(LivingEntity entity) {
        TotemParticles totemModule = TotemParticles.getInstance();
        if (totemModule != null && totemModule.isEnabled()) {
            totemModule.onTotemPop(entity);
        } else {
            mc.particleManager.addEmitter(entity, ParticleTypes.TOTEM_OF_UNDYING, 30);
        }

        mc.world.playSound(
                entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.ITEM_TOTEM_USE,
                entity.getSoundCategory(),
                totemVolume.getValue(), 1.0F, false
        );

        if (entity == mc.player) {
            mc.gameRenderer.showFloatingItem(new ItemStack(Items.TOTEM_OF_UNDYING));
        }
    }
}
