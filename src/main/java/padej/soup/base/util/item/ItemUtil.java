package padej.soup.base.util.item;

import lombok.experimental.UtilityClass;
import net.minecraft.item.*;
import padej.soup.base.QuickImports;

@UtilityClass
public class ItemUtil implements QuickImports {

    public int maxUseTick(Item item) {
        return maxUseTick(item.getDefaultStack());
    }

    public int maxUseTick(ItemStack stack) {
        return switch (stack.getUseAction()) {
            case EAT, DRINK -> 32;
            case CROSSBOW, SPEAR -> 10;
            case BOW -> 20;
            case BLOCK -> 0;
            default -> stack.getMaxUseTime(mc.player);
        };
    }
}
