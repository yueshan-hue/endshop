package com.example.examplemod.handler;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.HashMap;
import java.util.Map;

public class LargeStackItemHandler extends ItemStackHandler {

    private static final int VANILLA_MAX_STACK = 64;
    private final int maxStackSize;

    public LargeStackItemHandler(int size, int maxStackSize) {
        super(size);
        this.maxStackSize = maxStackSize;
    }

    @Override
    public int getSlotLimit(int slot) {
        return maxStackSize;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        ListTag slots = new ListTag();
        NonNullList<ItemStack> tempStacks = NonNullList.create();

        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty()) {
                int totalCount = stack.getCount();
                int fullStacks = totalCount / VANILLA_MAX_STACK;
                int remainder = totalCount % VANILLA_MAX_STACK;

                for (int j = 0; j < fullStacks; j++) {
                    ItemStack newStack = stack.copy();
                    newStack.setCount(VANILLA_MAX_STACK);
                    tempStacks.add(newStack);
                }

                if (remainder > 0) {
                    ItemStack remainderStack = stack.copy();
                    remainderStack.setCount(remainder);
                    tempStacks.add(remainderStack);
                }
            }
        }

        for (int i = 0; i < Math.min(tempStacks.size(), stacks.size()); i++) {
            if (!tempStacks.get(i).isEmpty()) {
                CompoundTag tag = new CompoundTag();
                tag.putInt("Slot", i);
                CompoundTag itemTag = (CompoundTag) tempStacks.get(i).save(provider);
                tag.put("Item", itemTag);
                slots.add(tag);
            }
        }

        CompoundTag nbt = new CompoundTag();
        nbt.put("Items", slots);
        nbt.putInt("Size", stacks.size());
        return nbt;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        ListTag slots = nbt.getList("Items", 10);
        stacks = NonNullList.withSize(getSlots(), ItemStack.EMPTY);
        Map<ItemKey, Integer> mergeMap = new HashMap<>();

        for (int i = 0; i < slots.size(); i++) {
            CompoundTag tag = slots.getCompound(i);
            int slot = tag.getInt("Slot");
            if (slot >= 0 && slot < stacks.size()) {
                CompoundTag itemTag = tag.getCompound("Item");
                ItemStack stack = ItemStack.parse(provider, itemTag).orElse(ItemStack.EMPTY);

                if (!stack.isEmpty()) {
                    ItemKey key = new ItemKey(stack);
                    mergeMap.put(key, mergeMap.getOrDefault(key, 0) + stack.getCount());
                }
            }
        }

        int currentSlot = 0;
        for (Map.Entry<ItemKey, Integer> entry : mergeMap.entrySet()) {
            if (currentSlot >= stacks.size()) break;

            ItemKey key = entry.getKey();
            int totalCount = entry.getValue();

            while (totalCount > 0 && currentSlot < stacks.size()) {
                int count = Math.min(totalCount, maxStackSize);
                ItemStack newStack = key.createStack(count);
                stacks.set(currentSlot, newStack);
                totalCount -= count;
                currentSlot++;
            }
        }
    }

    private static class ItemKey {
        private final ItemStack prototype;

        public ItemKey(ItemStack stack) {
            this.prototype = stack.copy();
            this.prototype.setCount(1);
        }

        public ItemStack createStack(int count) {
            ItemStack stack = prototype.copy();
            stack.setCount(count);
            return stack;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof ItemKey other)) return false;
            return ItemStack.isSameItemSameComponents(prototype, other.prototype);
        }

        @Override
        public int hashCode() {
            return prototype.getItem().hashCode() * 31 + prototype.getComponents().hashCode();
        }
    }
}