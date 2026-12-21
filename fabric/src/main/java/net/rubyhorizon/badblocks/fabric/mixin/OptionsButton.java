package net.rubyhorizon.badblocks.fabric.mixin;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.rubyhorizon.badblocks.fabric.client.Menu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(OptionsScreen.class)
abstract class OptionsButton extends Screen {
    OptionsButton(){super(Component.empty());}
    @Inject(method="init",at=@At("TAIL"))
    private void badblocks$menu(CallbackInfo ci){
        addRenderableWidget(Button.builder(Component.literal("BadBlocks"),b->Menu.open(this,0)).bounds(width-86,5,80,20).build());
    }
}
