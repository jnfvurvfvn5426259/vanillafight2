package com.vanillafight;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class FightClient implements ClientModInitializer {
    private static final String[] EMOTE_NAMES =
            {"Wave", "Bow", "Clap", "Dance", "Sit", "T-Pose", "Point", "Flex"};

    private boolean fighting, blocking;
    private int emote;
    private KeyMapping.Category category;

    @Override
    public void onInitializeClient() {
        category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("vanillafight", "main"));
        KeyMapping toggle = key("toggle", InputConstants.KEY_V);
        KeyMapping[] skills = {
                key("rush", InputConstants.KEY_R), key("launcher", InputConstants.KEY_Z),
                key("slam", InputConstants.KEY_X), key("kick", InputConstants.KEY_C),
                key("ult", InputConstants.KEY_G), key("dash", InputConstants.KEY_LALT)};
        KeyMapping block = key("block", InputConstants.KEY_H);
        KeyMapping play = key("emote", InputConstants.KEY_B);
        KeyMapping next = key("nextemote", InputConstants.KEY_N);

        ClientPlayNetworking.registerGlobalReceiver(Net.Anim.TYPE,
                (payload, context) -> Anims.play(payload.entity(), payload.anim()));

        // In fight mode left click punches and never breaks blocks
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
            if (!fighting) return false;
            if (clicks > 0) send(client.options.keyJump.isDown() ? FightMod.M1_JUMP : FightMod.M1);
            return true;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (toggle.consumeClick()) {
                fighting = !fighting;
                if (!fighting && blocking) { blocking = false; send(FightMod.BLOCK_OFF); }
                say(client, fighting ? "§cFIGHT MODE" : "§aMINING MODE");
            }
            while (next.consumeClick()) {
                emote = (emote + 1) % EMOTE_NAMES.length;
                say(client, "Emote: " + EMOTE_NAMES[emote]);
            }
            while (play.consumeClick()) send(FightMod.EMOTE + emote);

            for (int i = 0; i < skills.length; i++)
                while (skills[i].consumeClick())
                    if (fighting) send(FightMod.RUSH + i);

            boolean wants = fighting && block.isDown();
            if (wants != blocking) {
                blocking = wants;
                send(wants ? FightMod.BLOCK_ON : FightMod.BLOCK_OFF);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            fighting = blocking = false;
            Anims.clear();
        });
    }

    private KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vanillafight." + name, code, category));
    }

    private static void send(int action) {
        if (ClientPlayNetworking.canSend(Net.Action.TYPE)) ClientPlayNetworking.send(new Net.Action(action));
    }

    private static void say(Minecraft client, String text) {
        client.player.sendOverlayMessage(Component.literal(text));
    }
}
