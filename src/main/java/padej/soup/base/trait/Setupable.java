package padej.soup.base.trait;

import padej.soup.api.feature.module.setting.Setting;

public interface Setupable {
    void setup(Setting... settings);
}