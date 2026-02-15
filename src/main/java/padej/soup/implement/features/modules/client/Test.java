package padej.soup.implement.features.modules.client;

import lombok.Getter;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.ValueSetting;
import padej.soup.base.util.other.Instance;

public class Test extends Module {
    public static Test getInstance() {
        return Instance.get(Test.class);
    }

    @Getter
    final ValueSetting valA = new ValueSetting("setting.test.vala.name", "setting.test.vala.desc").setValue(-30).range(-60, -10);
    @Getter
    final ValueSetting valB = new ValueSetting("setting.test.valb.name", "setting.test.valb.desc").setValue(20).range(10, 40);

    public Test() {
        super("module.test.name", ModuleCategory.CLIENT);
        setup(valA, valB);
    }
}
