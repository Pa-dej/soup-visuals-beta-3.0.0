package padej.soup.implement.features.modules.other;

import lombok.Getter;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.GroupSetting;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.api.system.sound.SoundManager;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.player.EventAttack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;

public class HitSounds extends Module {

    public static HitSounds getInstance() {
        return Instance.get(HitSounds.class);
    }

    @Getter
    private final BooleanSetting enableCustomSound = new BooleanSetting("setting.hitsounds.enablecustomsound.name", "setting.hitsounds.enablecustomsound.desc")
            .setValue(false);

    @Getter
    private final SelectSetting soundType = new SelectSetting("setting.hitsounds.soundtype.name", "setting.hitsounds.soundtype.desc")
            .value("Hit", "8Bit", "Glass", "Drum Bass", "AimBooster", "Plastic", "Blip", "Pop", "Bell", "Bonk", "Bubble", "Get", "Magic Pok", "Off", "On", "Squish").selected("Hit")
            .visible(enableCustomSound::isValue);

    @Getter
    private final ValueSetting volume = new ValueSetting("setting.hitsounds.volume.name", "setting.hitsounds.volume.desc")
            .setValue(1.0f).range(0.1f, 2.0f)
            .visible(enableCustomSound::isValue);

    @Getter
    private final ValueSetting pitch = new ValueSetting("setting.hitsounds.pitch.name", "setting.hitsounds.pitch.desc")
            .setValue(1.0f).range(0.5f, 2.0f)
            .visible(enableCustomSound::isValue);

    @Getter
    private final BooleanSetting onlyCrits = new BooleanSetting("setting.hitsounds.onlycrits.name", "setting.hitsounds.onlycrits.desc")
            .setValue(false)
            .visible(enableCustomSound::isValue);

    @Getter
    public final ValueSetting sweepVolume = new ValueSetting("setting.hitsounds.sweepvolume.name", "setting.hitsounds.sweepvolume.desc")
            .setValue(1.0f).range(0.0f, 2.0f);

    @Getter
    public final ValueSetting critVolume = new ValueSetting("setting.hitsounds.critvolume.name", "setting.hitsounds.critvolume.desc")
            .setValue(1.0f).range(0.0f, 2.0f);

    @Getter
    public final ValueSetting knockbackVolume = new ValueSetting("setting.hitsounds.knockbackvolume.name", "setting.hitsounds.knockbackvolume.desc")
            .setValue(1.0f).range(0.0f, 2.0f);

    private boolean wasLastAttackCrit = false;

    public HitSounds() {
        super("module.hitsounds.name", ModuleCategory.OTHER);
        GroupSetting customSoundGroup = new GroupSetting("group.hitsounds.customsound.name", "group.hitsounds.customsound.desc", false)
                .settings(enableCustomSound, soundType, volume, pitch, onlyCrits);
        GroupSetting vanillaGroup = new GroupSetting("group.hitsounds.vanilla.name", "group.hitsounds.vanilla.desc", false)
                .settings(sweepVolume, critVolume, knockbackVolume);
        setup(customSoundGroup, vanillaGroup);
    }

    private boolean isCrit() {
        PlayerEntity player = mc.player;
        if (player == null) return false;
        boolean bl = player.getAttackCooldownProgress(0.5f) > 0.9f;

        return bl &&
                player.fallDistance > 0.0F &&
                !player.isOnGround() &&
                !player.isClimbing() &&
                !player.isTouchingWater() &&
                !player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS) &&
                !player.hasVehicle() &&
                !player.isSprinting();
    }

    @EventHandler
    public void onAttack(EventAttack event) {
        if (mc.player == null || mc.world == null) return;

        if (event.isPre()) {
            if (mc.player.getAttackCooldownProgress(0.5f) > 0.9f) {
                wasLastAttackCrit = isCrit();
            }
            return;
        }

        if (!enableCustomSound.isValue()) return;
        if (event.getTarget() == null) return;

        if (onlyCrits.isValue() && !wasLastAttackCrit) return;

        SoundEvent sound = switch (soundType.getSelected()) {
            case "8Bit" -> SoundManager.TRINKET_8BIT;
            case "Glass" -> SoundManager.TRINKET_GLASS;
            case "Drum Bass" -> SoundManager.TRINKET_DRUM_BASS;
            case "AimBooster" -> SoundManager.TRINKET_AIMBOOSTER;
            case "Plastic" -> SoundManager.TRINKET_PLASTIC;
            case "Blip" -> SoundManager.TRINKET_BLIP;
            case "Pop" -> SoundManager.TRINKET_POP;
            case "Bell" -> SoundManager.TRINKET_BELL;
            case "Bonk" -> SoundManager.TRINKET_BONK;
            case "Bubble" -> SoundManager.TRINKET_BUBBLE;
            case "Get" -> SoundManager.TRINKET_GET;
            case "Magic Pok" -> SoundManager.TRINKET_MAGIC_POK;
            case "Off" -> SoundManager.TRINKET_OFF;
            case "On" -> SoundManager.TRINKET_ON;
            case "Squish" -> SoundManager.TRINKET_SQUISH;
            default -> SoundManager.TRINKET_HIT;
        };

        SoundManager.playSound(sound, volume.getValue(), pitch.getValue());
    }
}
