package padej.soup.api.feature.module;

import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import net.minecraft.util.Identifier;

public interface ITargetRenderModule {
    int[] getCustomColors();
    boolean isOptimalAim();
    boolean isStaticMode();
    float getLegacySize();
    Identifier getGhostTexture();
    Identifier getLegacyTexture();
    SelectSetting getGhostsBlend();
    SelectSetting getGhostsTrajectory();
    ValueSetting getGhostsCount();
}
