package com.chenkong.morecopperblock.encoder;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import com.chenkong.morecopperblock.code.CopperText;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class EncoderMenu extends AbstractContainerMenu {
    public static final int INPUT = 0, OUTPUT = 1;
    private static final int INVENTORY = 2, HOTBAR = INVENTORY + 27, END = HOTBAR + 9;
    private final ContainerLevelAccess access;
    private final Container input = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            updatePreview();
        }
    };
    private final ResultContainer result = new ResultContainer();
    private @Nullable AlloyComposition encoded;

    public EncoderMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    EncoderMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(MoreCopperBlock.ENCODER_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(input, 0, 166, 25, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(MoreCopperBlock.CHISELED_ALLOY_COPPER_BLOCK_ITEM.get());
            }
        });
        addSlot(new Slot(result, 0, 166, 67, Slot.Section.RESULT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean isActive() {
                return encoded != null && !input.isEmpty();
            }

            @Override
            public boolean mayPickup(Player player) {
                return isActive() && encoded.equals(getItem().get(AlloyCopperBlockItem.CHISELED_COMPOSITION.get()));
            }

            @Override
            public void onTake(Player player, ItemStack taken) {
                input.removeItem(0, 1);
                super.onTake(player, taken);
            }
        });
        addStandardInventorySlots(inventory, 23, 118);
    }

    public void setText(String text) {
        encoded = CopperText.encode(text);
        updatePreview();
        broadcastChanges();
    }

    private void updatePreview() {
        ItemStack original = input.getItem(0);
        if (encoded == null || !getSlot(INPUT).mayPlace(original)) {
            result.setItem(0, ItemStack.EMPTY);
            return;
        }
        ItemStack output = original.copyWithCount(1);
        output.set(AlloyCopperBlockItem.CHISELED_COMPOSITION.get(), encoded);
        result.setItem(0, output);
    }

    @Override
    public void setItem(int slot, int stateId, ItemStack stack) {
        super.setItem(slot, stateId, stack);
        // A previous keystroke's server update may arrive after the player has continued typing.
        if (slot == OUTPUT) updatePreview();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, MoreCopperBlock.ENCODER.get());
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != result;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack before = source.copy();
        boolean moved;
        if (index < INVENTORY) {
            moved = moveItemStackTo(source, INVENTORY, END, index == OUTPUT);
        } else if (getSlot(INPUT).mayPlace(source)) {
            moved = moveItemStackTo(source, INPUT, OUTPUT, false);
        } else if (index < HOTBAR) {
            moved = moveItemStackTo(source, HOTBAR, END, false);
        } else {
            moved = moveItemStackTo(source, INVENTORY, HOTBAR, false);
        }
        if (!moved || source.getCount() == before.getCount()) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        result.clearContent();
        access.execute((level, pos) -> clearContainer(player, input));
    }
}
