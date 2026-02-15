package padej.soup.implement.features.modules.client;

import com.mojang.authlib.GameProfile;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import net.minecraft.util.hit.EntityHitResult;
import padej.soup.api.event.EventHandler;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.BooleanSetting;
import padej.soup.api.feature.module.setting.implement.MultiSelectSetting;
import padej.soup.base.util.other.Instance;
import padej.soup.implement.events.packet.PacketEvent;
import padej.soup.implement.events.player.TickEvent;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FakePlayer extends Module {

    public static FakePlayerEntity fakePlayer;
    boolean isInitialized = false;
    int deathTime;
    int regenTicks = 0;
    boolean wasAttackKeyPressed = false;

    public static FakePlayer getInstance() {
        return Instance.get(FakePlayer.class);
    }

    public final BooleanSetting autoTotem = new BooleanSetting("setting.fakeplayer.autototem.name", "setting.fakeplayer.autototem.desc")
            .setValue(false);

    final BooleanSetting regen = new BooleanSetting("setting.fakeplayer.regen.name", "setting.fakeplayer.regen.desc")
            .setValue(true);

    final BooleanSetting invisibility = new BooleanSetting("setting.fakeplayer.invisibility.name", "setting.fakeplayer.invisibility.desc")
            .setValue(false);

    public final MultiSelectSetting armor = new MultiSelectSetting("setting.fakeplayer.armor.name", "setting.fakeplayer.armor.desc")
            .value("Helmet", "Chestplate", "Leggings", "Boots")
            .selected();

    public FakePlayer() {
        super("module.fakeplayer.name", ModuleCategory.CLIENT);
        setup(autoTotem, regen, invisibility, armor);
    }

    @Override
    public void activate() {
        super.activate();

        if (mc.world == null || mc.player == null) {
            setState(false);
            return;
        }

        summonFakePlayer(true);
    }

    private void summonFakePlayer(boolean firstTime) {
        destroyFakePlayer();

        GameProfile cloneProfile = mc.player.getGameProfile();
        fakePlayer = new FakePlayerEntity(mc.world, cloneProfile);

        fakePlayer.setPosition(mc.player.getX(), mc.player.getY(), mc.player.getZ());

        mc.world.addEntity(fakePlayer);

        isInitialized = true;

        if (firstTime) {
            summonFakePlayer(false);
        }
    }


    private void destroyFakePlayer() {
        if (fakePlayer == null) return;

        try {
            if (mc.world != null) {
                fakePlayer.remove(net.minecraft.entity.Entity.RemovalReason.DISCARDED);
            }
        } catch (Exception ignored) {
        }
        fakePlayer = null;
        isInitialized = false;
    }

    @Override
    public void deactivate() {
        super.deactivate();
        destroyFakePlayer();
        deathTime = 0;
        regenTicks = 0;
        wasAttackKeyPressed = false;
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (fakePlayer != null && isInitialized && mc.world != null && mc.player != null) {
            if (autoTotem.isValue() && fakePlayer.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING) {
                fakePlayer.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            } else if (!autoTotem.isValue() && fakePlayer.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) {
                fakePlayer.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
            }

            if (regen.isValue()) {
                regenTicks++;
                if (regenTicks >= 10) {
                    regenTicks = 0;
                    float currentHealth = fakePlayer.getHealth();
                    float newHealth = Math.min(currentHealth + 10.0f, 20.0f);
                    if (fakePlayer.getHealth() >= 0 && fakePlayer.isAlive()) {
                        fakePlayer.setHealth(newHealth);
                    }
                }
            }

            fakePlayer.setInvisible(invisibility.isValue());

            fakePlayer.applyArmor();

            boolean isAttackKeyPressed = mc.options.attackKey.isPressed();
            if (mc.crosshairTarget instanceof EntityHitResult entityHit) {
                if (entityHit.getEntity() == fakePlayer && fakePlayer.hurtTime == 0) {
                    if (isAttackKeyPressed && !wasAttackKeyPressed) {
                        fakePlayer.handleAttack();
                    }
                }
            }
            wasAttackKeyPressed = isAttackKeyPressed;

            if (fakePlayer.isDead()) {
                deathTime++;
                if (deathTime > 10) setState(false);
            }
        }
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        // Packet handling removed
    }
}
