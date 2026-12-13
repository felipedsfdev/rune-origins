package br.com.runeorigins;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class SatchelInventory extends SimpleContainer {
    private final ItemStack satchel;

    SatchelInventory(ItemStack satchel) {
        super(5);
        this.satchel = satchel;
        NonNullList<ItemStack> contents = NonNullList.withSize(5, ItemStack.EMPTY);
        satchel.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents);
        for (int index = 0; index < getContainerSize(); index++) setItem(index, contents.get(index));
    }

    @Override public void setChanged() {
        super.setChanged();
        if (satchel != null) satchel.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
    }

    @Override public boolean stillValid(Player player) {
        return !satchel.isEmpty() && (player.getInventory().items.stream().anyMatch(stack -> stack == satchel)
            || player.getInventory().offhand.stream().anyMatch(stack -> stack == satchel));
    }
}
