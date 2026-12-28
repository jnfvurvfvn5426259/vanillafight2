package com.vanillafight;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class Net {
    /** Client to server: what the player pressed. */
    public record Action(int id) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Identifier.fromNamespaceAndPath("vanillafight", "action"));
        public static final StreamCodec<ByteBuf, Action> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::id, Action::new);
        public Type<Action> type() { return TYPE; }
    }

    /** Server to clients: which animation a player is doing. */
    public record Anim(int entity, int anim) implements CustomPacketPayload {
        public static final Type<Anim> TYPE = new Type<>(Identifier.fromNamespaceAndPath("vanillafight", "anim"));
        public static final StreamCodec<ByteBuf, Anim> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Anim::entity, ByteBufCodecs.VAR_INT, Anim::anim, Anim::new);
        public Type<Anim> type() { return TYPE; }
    }
}
