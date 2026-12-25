package com.crowclient.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(ChatHud.class)
public interface ChatHudAccessor {
    @Accessor("visibleMessages")
    List<ChatHudLine.Visible> crowclient$getVisibleMessages();

    @Invoker("toChatLineX")
    double crowclient$toChatLineX(double x);

    @Invoker("toChatLineY")
    double crowclient$toChatLineY(double y);

    @Invoker("getMessageLineIndex")
    int crowclient$getMessageLineIndex(double chatLineX, double chatLineY);
}
