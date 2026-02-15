package padej.soup.implement.features.modules.mctiers;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.McTiersModule;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.SelectSetting;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.other.Instance;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Balancer extends McTiersModule {

    public static Balancer getInstance() {
        return Instance.get(Balancer.class);
    }

    public final SelectSetting fixType = new SelectSetting("setting.balancer.fixtype.name", "setting.balancer.fixtype.desc")
            .value("Vanilla", "UHC", "Pot", "NethOP", "SMP", "Sword", "Axe", "Mace").selected("Vanilla");

    public Balancer() {
        super("module.balancer.name", ModuleCategory.MCTIERS);
        setup(fixType);
    }

    @Override
    protected void logActivationWithSettings() {
        LoggerUtil.protectedInfo("Balancer activated with fixType: " + fixType.getSelected());
    }

    public String rpcIcon() {
        return this.isEnabled() ? fixType.getSelected().toLowerCase() : "";
    }

    public boolean isVanilla() {
        return fixType.isSelected("Vanilla");
    }

    public boolean isUHC() {
        return fixType.isSelected("UHC");
    }

    public boolean isPot() {
        return fixType.isSelected("Pot");
    }

    public boolean isNethOP() {
        return fixType.isSelected("NethOP");
    }

    public boolean isSMP() {
        return fixType.isSelected("SMP");
    }

    public boolean isSword() {
        return fixType.isSelected("Sword");
    }

    public boolean isAxe() {
        return fixType.isSelected("Axe");
    }

    public boolean isMace() {
        return fixType.isSelected("Mace");
    }
}
