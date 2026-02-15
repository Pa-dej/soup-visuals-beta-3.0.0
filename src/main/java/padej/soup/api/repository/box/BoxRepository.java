package padej.soup.api.repository.box;

import lombok.Getter;
import padej.soup.api.event.EventManager;
import padej.soup.base.QuickImports;
import padej.soup.base.QuickLogger;
import net.minecraft.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

@Getter
public class BoxRepository implements QuickImports, QuickLogger {

    private final Map<EntityType<?>, Boolean> entities = new HashMap<>();

    public BoxRepository(EventManager eventManager) {
        eventManager.register(this);
    }

}
