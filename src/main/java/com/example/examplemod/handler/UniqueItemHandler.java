package com.example.examplemod.handler;

import com.besson.endfield.screen.custom.ProtocolAnchorCoreScreenHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;

@EventBusSubscriber(modid = "endfieldstore")
public class UniqueItemHandler {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        AbstractContainerMenu container = player.containerMenu;
        if (!(container instanceof ProtocolAnchorCoreScreenHandler handler)) return;
        if (player.tickCount % 20 != 0) return;

        checkUniqueItems(handler, player);
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        if (!(event.getContainer() instanceof ProtocolAnchorCoreScreenHandler handler)) return;

        checkUniqueItems(handler, player);
    }

    private static void checkUniqueItems(ProtocolAnchorCoreScreenHandler handler, Player player) {
        Set<ItemStack> uniqueItems = new HashSet<>();

        for (int i = 0; i < 54; i++) {
            Slot slot = handler.getSlot(i);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;

            for (ItemStack existing : uniqueItems) {
                if (existing.getItem() == stack.getItem()) {
                    player.getInventory().placeItemBackInInventory(stack.copy());
                    slot.set(ItemStack.EMPTY);
                    break;
                }
            }
            uniqueItems.add(stack);
        }
    }
}