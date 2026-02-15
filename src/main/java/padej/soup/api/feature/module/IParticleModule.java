package padej.soup.api.feature.module;

import padej.soup.api.feature.module.setting.implement.SelectSetting;

public interface IParticleModule {
    SelectSetting getColorMode();
    SelectSetting getColorAnimation();
    int[] getCustomColors();

    default int getHealColor() {
        return 0xFF2FD940;
    }

    default int getDamageColor() {
        return 0xFFF12733;
    }
}
