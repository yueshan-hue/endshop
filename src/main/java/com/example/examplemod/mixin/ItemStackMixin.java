package com.example.examplemod.mixin;

import com.example.examplemod.common.item.SpecialUndroppableItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Shadow
    public abstract Item getItem();

    @OnlyIn(Dist.CLIENT)
    @Inject(
            method = "getTooltipLines",
            at = @At("RETURN")
    )
    private void onGetTooltipLines(Item.TooltipContext context, Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> tooltipLines = cir.getReturnValue();
        if (tooltipLines == null || tooltipLines.isEmpty()) return;

        if (!(getItem() instanceof SpecialUndroppableItem)) return;

        tooltipLines.removeIf(component -> {
            String str = component.getString();
            return str.contains("耐久度") || str.contains("Durability") ||
                    str.matches(".*\\d+\\s*/\\s*\\d+.*");
        });
    }
}