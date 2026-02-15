package padej.soup.api.feature.module;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import padej.soup.implement.features.modules.client.*;
import padej.soup.implement.features.modules.hud.*;
import padej.soup.implement.features.modules.client.*;
import padej.soup.implement.features.modules.hud.*;
import padej.soup.implement.features.modules.mctiers.Balancer;
import padej.soup.implement.features.modules.other.*;
import padej.soup.implement.features.modules.other.*;
import padej.soup.implement.features.modules.particles.AmbientParticles;
import padej.soup.implement.features.modules.particles.HitBubbles;
import padej.soup.implement.features.modules.particles.HitParticles;
import padej.soup.implement.features.modules.particles.TotemParticles;
import padej.soup.implement.features.modules.visuals.*;
import padej.soup.implement.features.modules.world.*;
import padej.soup.implement.features.modules.visuals.*;
import padej.soup.implement.features.modules.world.Bright;
import padej.soup.implement.features.modules.world.Fog;
import padej.soup.implement.features.modules.world.Gps;
import padej.soup.implement.features.modules.world.Light;
import padej.soup.implement.features.modules.world.Time;

import java.util.ArrayList;
import java.util.List;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ModuleRepository {
    List<Module> modules = new ArrayList<>();

    public void setup() {
        register(
                new Language(),
                new FakePlayer(),
                new KeyBind(),
                new Theme(),

                new Armor(),
                new BossBars(),
                new Consumable(),
                new CoolDowns(),
                new ModulesList(),
                new CrossHair(),
                new HotBar(),
                new HotKeys(),
                new Icons(),
                new Inventory(),
                new ItemOverlay(),
                new NoFire(),
                new Notifications(),
                new PlayerInfo(),
                new Potions(),
                new ScoreBoard(),
                new TabList(),
                new TargetHud(),
                new TotemPop(),
                new Watermark(),

                new Balancer(),

                new AspectRatio(),
                new EndCrystal(),
                new HandTweaks(),
                new HitSounds(),
                new KillEffect(),
                new NameProtect(),
                new Trinket(),

                new AmbientParticles(),
                new HitBubbles(),
                new HitParticles(),
                new TotemParticles(),

                new BlockHighLight(),
                new ChinaHat(),
                new FriendsTargetRender(),
                new HandsShader(),
                new Hitboxes(),
                new JumpCircles(),
                new TargetRender(),
                new Trails(),

                new Bright(),
                new Fog(),
                new Gps(),
                new Light(),
                new Time()
        );
    }

    public void register(Module... module) {
        modules.addAll(List.of(module));
    }

    public List<Module> modules() {
        return modules;
    }
}
