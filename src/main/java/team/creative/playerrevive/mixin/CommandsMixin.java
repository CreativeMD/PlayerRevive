package team.creative.playerrevive.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import team.creative.playerrevive.PlayerRevive;

@Mixin(Commands.class)
public class CommandsMixin {
    
    @Inject(method = "performCommand(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/commands/ParseBox$Result;Ljava/lang/String;)V", require = 1, at = @At("HEAD"),
            cancellable = true)
    private static void performCommand(CommandSourceStack executionContext, ParseBox.Result command, String commandString, CallbackInfo info) {
        if (PlayerRevive.EVENT_SERVER.executeCommand(executionContext, command, commandString))
            info.cancel();
    }
    
}
