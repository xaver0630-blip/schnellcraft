package schnellcraft;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class SchnellcraftClient implements ClientModInitializer {
    public static KeyMapping ironKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("schnellcraft", "main"));

        ironKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.schnellcraft.iron_trade",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                category));

        // Taste gilt nur im Handelsfenster; ein Druck startet, kein Halten noetig.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof MerchantScreen) {
                ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                    if (ironKey.matches(event)) {
                        IronTrader.start(Minecraft.getInstance());
                        return false;
                    }
                    return true;
                });
            }
        });

        // Hoechstens eine Aktion pro Tick.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            IronTrader.tick(mc);
            AutoCraft.tick(mc);
        });
    }
}
