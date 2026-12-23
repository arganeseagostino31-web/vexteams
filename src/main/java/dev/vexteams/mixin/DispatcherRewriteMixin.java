package dev.vexteams.mixin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import dev.vexteams.Compat;
import dev.vexteams.ProxyCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** I non-op che scrivono "/vexbot ..." vengono dirottati su "/vt ..." (validato e con permessi elevati). */
@Mixin(value = CommandDispatcher.class, remap = false)
public abstract class DispatcherRewriteMixin {
    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Inject(method = "parse(Ljava/lang/String;Ljava/lang/Object;)Lcom/mojang/brigadier/ParseResults;",
            at = @At("HEAD"), cancellable = true)
    private void vexteams$redirect(String command, Object source, CallbackInfoReturnable<ParseResults> cir) {
        if (ProxyCommand.INSIDE.get() || !(source instanceof CommandSourceStack css)) return;
        String c = command;
        if (!(c.equals("vexbot") || c.startsWith("vexbot ") || c.startsWith("vexbot:vexbot"))) return;
        ServerPlayer p = css.getPlayer();
        if (p == null || Compat.isOp(p)) return;
        String rest = c.startsWith("vexbot:vexbot") ? c.substring(13) : c.substring(6);
        CommandDispatcher self = (CommandDispatcher) (Object) this;
        cir.setReturnValue(self.parse("vt" + (rest.isBlank() ? " team" : rest), source));
    }
}
