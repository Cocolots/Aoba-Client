package net.aoba.mixin;

import net.aoba.Aoba;
import net.aoba.module.modules.render.Tooltips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
    @Shadow public abstract Slot slot();

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
    private void onTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.containerMenu.getCarried().isEmpty()) return;
        Tooltips tooltips = Aoba.getInstance().moduleManager.tooltips;
        var stack = slot().getItem();
        if (tooltips.state.getValue() && ((tooltips.getMap() && stack.is(Items.FILLED_MAP))
                || (tooltips.getStorage() && stack.has(DataComponents.CONTAINER)))) {
            ci.cancel();
        }
    }
}
