package dev.practice.crystal;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrystalPractice implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("crystalpractice");
    static Config config;
    static KeyMapping menuKey, anchorKey, practiceKey;
    static final AnchorSequence ANCHOR = new AnchorSequence();
    static final Practice PRACTICE = new Practice();

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyMapping.Category cat = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("crystalpractice", "main"));
        menuKey = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        anchorKey = key("anchor", GLFW.GLFW_KEY_R, cat);
        practiceKey = key("practice", GLFW.GLFW_KEY_P, cat);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) if (mc.screen == null) mc.setScreen(new MenuScreen());
            while (anchorKey.consumeClick()) if (allowed(mc)) ANCHOR.start(mc);
            while (practiceKey.consumeClick()) if (allowed(mc)) togglePractice(mc);
            ANCHOR.tick(mc);
        });
        ServerTickEvents.END_SERVER_TICK.register(PRACTICE::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> PRACTICE.stop());
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.crystalpractice." + name, InputConstants.Type.KEYSYM, code, cat));
    }

    /** Features work only in a private singleplayer world (not servers, not open-to-LAN). */
    static boolean allowed(Minecraft mc) {
        boolean ok = mc.player != null && mc.getSingleplayerServer() != null
                && !mc.getSingleplayerServer().isPublished();
        if (!ok) message(mc, "Only available in private singleplayer");
        return ok;
    }

    static void togglePractice(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            try {
                if (PRACTICE.running()) PRACTICE.stop();
                else PRACTICE.start(server);
            } catch (Exception e) {
                LOG.error("Practice failed", e);
                PRACTICE.stop();
            }
        });
    }

    static void message(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }
}
