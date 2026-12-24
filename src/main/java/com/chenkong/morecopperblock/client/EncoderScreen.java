package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.code.CopperText;
import com.chenkong.morecopperblock.encoder.EncoderMenu;
import com.chenkong.morecopperblock.encoder.EncoderTextPayload;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = MoreCopperBlock.MODID, value = Dist.CLIENT)
public final class EncoderScreen extends AbstractContainerScreen<EncoderMenu> {
    private static final int COPPER = 0xffffb681, MINT = 0xff89edc7, ERROR = 0xffff8d80;
    private static final int PANEL = 0xff213535, INK = 0xff0d1c20;
    private static final String KEY = "container.morecopperblock.encoder.";
    private MultiLineEditBox editor;
    private int bytes;

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(ClientRegistries.MENU_SCREEN, MoreCopperBlock.ENCODER_MENU.getId(),
                () -> (MenuScreens.ScreenConstructor<EncoderMenu, EncoderScreen>) EncoderScreen::new);
    }

    public EncoderScreen(EncoderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 206, 202);
    }

    @Override
    protected void init() {
        String previous = editor == null ? "" : editor.getValue();
        super.init();
        editor = MultiLineEditBox.builder().setX(leftPos + 11).setY(topPos + 24)
                .setPlaceholder(Component.translatable(KEY + "hint"))
                .setShowBackground(false).setShowDecorations(false).setTextShadow(false)
                .setTextColor(0xffe7fff7).setCursorColor(MINT)
                .build(font, 132, 60, Component.translatable(KEY + "hint"));
        // Allow over-limit text to remain editable instead of truncating it to a valid message.
        editor.setCharacterLimit(1024);
        editor.setValue(previous);
        editor.setValueListener(this::edited);
        addRenderableWidget(editor);
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(editor);
    }

    private void edited(String text) {
        bytes = CopperText.byteLength(text);
        String message = bytes > CopperText.MAX_BYTES ? "" : text;
        menu.setText(message);
        ClientPacketDistributor.sendToServer(new EncoderTextPayload(menu.containerId, message));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        g.pose().pushMatrix();
        g.pose().translate(leftPos, topPos);
        g.fill(0, 0, imageWidth, imageHeight, 0xff081416);
        g.fill(2, 2, imageWidth - 2, imageHeight - 2, 0xff517069);
        g.fill(3, 3, imageWidth - 3, imageHeight - 3, PANEL);
        g.fill(3, 3, imageWidth - 3, 20, 0xff16282b);
        g.fill(9, 7, 12, 16, COPPER);
        int edge = bytes > CopperText.MAX_BYTES ? ERROR : editor.isFocused() ? MINT : 0xff537b74;
        g.fill(9, 22, 145, 86, edge);
        g.fill(10, 23, 144, 85, INK);
        g.fill(10, 83, 10 + Math.min(bytes, CopperText.MAX_BYTES) * 134 / CopperText.MAX_BYTES, 85, edge);
        g.fill(9, 103, imageWidth - 9, 104, 0xff48625d);
        for (var slot : menu.slots) {
            int x = slot.x, y = slot.y;
            boolean output = slot.index == EncoderMenu.OUTPUT;
            int rim = output ? (bytes > CopperText.MAX_BYTES ? ERROR : slot.isActive() ? MINT : 0xff52615e)
                    : slot.index == EncoderMenu.INPUT ? COPPER : 0xff55736e;
            int pad = slot.index < 2 ? 3 : 1;
            g.fill(x - pad, y - pad, x + 16 + pad, y + 16 + pad, rim);
            g.fill(x - pad + 1, y - pad + 1, x + 15 + pad, y + 15 + pad, INK);
            g.fill(x, y, x + 16, y + 16, 0xff354b4b);
        }
        int arrow = bytes > CopperText.MAX_BYTES ? ERROR : menu.getSlot(EncoderMenu.OUTPUT).isActive() ? MINT : 0xff809d97;
        g.fill(172, 47, 176, 54, arrow);
        for (int i = 0; i < 5; i++) g.fill(169 + i, 54 + i, 179 - i, 55 + i, arrow);
        if (bytes > CopperText.MAX_BYTES) {
            for (int i = 0; i < 9; i++) {
                g.fill(169 + i, 70 + i, 171 + i, 72 + i, ERROR);
                g.fill(177 - i, 70 + i, 179 - i, 72 + i, ERROR);
            }
        }
        g.pose().popMatrix();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        g.text(font, title, 17, 7, COPPER, false);
        boolean overflow = bytes > CopperText.MAX_BYTES;
        var usage = Component.translatable(KEY + "bytes", bytes, CopperText.MAX_BYTES);
        g.text(font, usage, imageWidth - 10 - font.width(usage), 7, overflow ? ERROR : MINT, false);
        String status = overflow ? "overflow" : !menu.getSlot(EncoderMenu.INPUT).hasItem() ? "insert"
                : bytes == 0 ? "empty" : "ready";
        g.text(font, Component.translatable(KEY + status), 10, 90, overflow ? ERROR : MINT, false);
        g.text(font, playerInventoryTitle, 22, 106, 0xffc7dbd6, false);
    }
}
