package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.client.option.GameOptions;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Implements chat_timestamps, chat_antispam (collapsing duplicates with (xN)), and chat_opacity.
 */
@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    @Shadow
    @Final
    private List<ChatHudLine> messages;

    @Shadow
    public abstract void refresh();

    @Unique
    private static final DateTimeFormatter CROW_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @Unique
    private String crowclient$lastRawMessage = "";

    @Unique
    private int crowclient$lastRepeatCount = 1;

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Text crowclient$transformIncomingChat(Text message) {
        if (CrowClientMod.MODULES == null || message == null) return message;

        String raw = message.getString();
        MutableText out = message.copy();

        if (CrowClientMod.MODULES.isEnabled("chat_antispam") && !raw.isEmpty()) {
            if (raw.equals(crowclient$lastRawMessage) && !messages.isEmpty()) {
                crowclient$lastRepeatCount++;
                messages.remove(0);
                refresh();
                out.append(Text.literal(" (x" + crowclient$lastRepeatCount + ")").formatted(Formatting.GRAY));
            } else {
                crowclient$lastRawMessage = raw;
                crowclient$lastRepeatCount = 1;
            }
        } else {
            crowclient$lastRawMessage = "";
            crowclient$lastRepeatCount = 1;
        }

        if (CrowClientMod.MODULES.isEnabled("chat_timestamps")) {
            Text prefix = Text.literal("[" + LocalTime.now().format(CROW_TIME_FMT) + "] ").formatted(Formatting.DARK_GRAY);
            out = prefix.copy().append(out);
        }

        return out;
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/option/GameOptions;getTextBackgroundOpacity(F)F"
            )
    )
    private float crowclient$chatBgOpacity(GameOptions options, float fallback) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("chat_opacity")) {
            var mod = CrowClientMod.MODULES.get("chat_opacity");
            if (mod != null && mod.getSetting("alpha") != null) {
                return (float) Math.max(0.0, Math.min(1.0, mod.getSetting("alpha").getNumber()));
            }
        }
        return options.getTextBackgroundOpacity(fallback);
    }
}
