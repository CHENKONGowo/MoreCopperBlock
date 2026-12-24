package com.chenkong.morecopperblock.encoder;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.code.CopperText;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record EncoderTextPayload(int menuId, String text) implements CustomPacketPayload {
    private static final Type<EncoderTextPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(MoreCopperBlock.MODID, "encoder_text"));

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, StreamCodec.composite(
                ByteBufCodecs.VAR_INT, EncoderTextPayload::menuId,
                ByteBufCodecs.stringUtf8(CopperText.MAX_BYTES), EncoderTextPayload::text, EncoderTextPayload::new),
                (payload, context) -> {
                    var player = context.player();
                    if (player.containerMenu instanceof EncoderMenu menu
                            && menu.containerId == payload.menuId && menu.stillValid(player)) {
                        menu.setText(payload.text);
                    }
                });
    }

    @Override
    public Type<EncoderTextPayload> type() {
        return TYPE;
    }
}
