package padej.soup.base.util.world;

import net.minecraft.client.world.ClientWorld;

public class LightingUtil {
    public static void forceUpdateLighting(ClientWorld world) {
        if (world != null) {
            long currentTime = world.getTimeOfDay();
            try {
                java.lang.reflect.Field propertiesField = ClientWorld.class.getDeclaredField("field_27970");
                propertiesField.setAccessible(true);
                ClientWorld.Properties properties = (ClientWorld.Properties) propertiesField.get(world);

                java.lang.reflect.Method setTimeMethod = ClientWorld.Properties.class.getDeclaredMethod("method_239", long.class);
                setTimeMethod.setAccessible(true);

                setTimeMethod.invoke(properties, currentTime + 1);
                setTimeMethod.invoke(properties, currentTime);
            } catch (Exception ignored) {
            }
        }
    }
}
