package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.number.BlankNumberFormat;
import net.minecraft.scoreboard.number.NumberFormat;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Unique private float crowclient$prevYaw = 0f;
    @Unique private float crowclient$prevPitch = 0f;
    @Unique private float crowclient$blurVel = 0f;
    @Unique private boolean crowclient$hasPrevAngle = false;

    @Inject(method = "render", at = @At("HEAD"))
    private void crowclient$renderScreenEffects(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (CrowClientMod.MODULES == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();

        // 1. Custom Vignette (clean edge darkening tinted with chosen color)
        if (CrowClientMod.MODULES.isEnabled("custom_vignette")) {
            var vMod = CrowClientMod.MODULES.get("custom_vignette");
            float alpha = (vMod != null && vMod.getSetting("alpha") != null)
                    ? MathHelper.clamp((float) vMod.getSetting("alpha").getNumber(), 0.05f, 0.75f)
                    : 0.35f;
            int tint = (vMod != null && vMod.getSetting("color") != null)
                    ? (vMod.getSetting("color").getColor() & 0x00FFFFFF)
                    : 0x050811;
            int edge = (Math.round(alpha * 255f) << 24) | tint;
            int clear = tint;
            int stripH = Math.max(24, h / 5);
            context.fillGradient(0, 0, w, stripH, edge, clear);
            context.fillGradient(0, h - stripH, w, h, clear, edge);
        }

        // 2. Velocity-reactive Motion Blur (safe across vanilla, Sodium, and shaders)
        if (CrowClientMod.MODULES.isEnabled("motion_blur")) {
            float yaw = client.player.getYaw();
            float pitch = client.player.getPitch();
            if (!crowclient$hasPrevAngle) {
                crowclient$prevYaw = yaw;
                crowclient$prevPitch = pitch;
                crowclient$hasPrevAngle = true;
            }
            float dyaw = MathHelper.wrapDegrees(yaw - crowclient$prevYaw);
            float dpitch = pitch - crowclient$prevPitch;
            crowclient$prevYaw = yaw;
            crowclient$prevPitch = pitch;

            float speed = (float) Math.hypot(dyaw, dpitch);
            float target = MathHelper.clamp(speed / 28.0f, 0f, 1f);
            crowclient$blurVel += (target - crowclient$blurVel) * 0.25f;

            var bMod = CrowClientMod.MODULES.get("motion_blur");
            float strength = (bMod != null && bMod.getSetting("strength") != null)
                    ? MathHelper.clamp((float) bMod.getSetting("strength").getNumber(), 0.1f, 0.85f)
                    : 0.45f;
            int a = Math.round(crowclient$blurVel * strength * 110f);
            if (a > 2) {
                int edgeCol = (a << 24) | (CrowClientMod.accentColor & 0x00FFFFFF);
                int darkCol = (Math.round(a * 0.85f) << 24) | 0x04070D;
                int band = Math.max(18, Math.round(w * 0.08f * crowclient$blurVel + 12f));
                context.fillGradient(0, 0, w, band, darkCol, 0x0004070D);
                context.fillGradient(0, h - band, w, h, 0x0004070D, darkCol);
                context.fill(0, 0, Math.max(2, band / 3), h, edgeCol);
                context.fill(w - Math.max(2, band / 3), 0, w, h, edgeCol);
            }
        } else {
            crowclient$hasPrevAngle = false;
            crowclient$blurVel = 0f;
        }
    }

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
    private void crowclient$hidePumpkinOverlay(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("no_pumpkin")
                && texture.getPath().contains("pumpkinblur")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void crowclient$customCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("crosshair")) return;
        var mod = CrowClientMod.MODULES.get("crosshair");
        int size = (mod != null && mod.getSetting("size") != null)
                ? Math.max(2, Math.min(12, (int) Math.round(mod.getSetting("size").getNumber())))
                : 5;
        int color = mod != null && mod.getTextColor() != 0 ? mod.getTextColor() : 0xFFFFFFFF;
        int cx = context.getScaledWindowWidth() / 2;
        int cy = context.getScaledWindowHeight() / 2;
        int gap = 2;
        // Crisp outlined plus crosshair
        context.fill(cx - gap - size - 1, cy - 1, cx - gap + 1, cy + 2, 0x99000000);
        context.fill(cx + gap - 1, cy - 1, cx + gap + size + 1, cy + 2, 0x99000000);
        context.fill(cx - 1, cy - gap - size - 1, cx + 2, cy - gap + 1, 0x99000000);
        context.fill(cx - 1, cy + gap - 1, cx + 2, cy + gap + size + 1, 0x99000000);

        context.fill(cx - gap - size, cy, cx - gap, cy + 1, color);
        context.fill(cx + gap, cy, cx + gap + size, cy + 1, color);
        context.fill(cx, cy - gap - size, cx + 1, cy - gap, color);
        context.fill(cx, cy + gap, cx + 1, cy + gap + size, color);
        context.fill(cx, cy, cx + 1, cy + 1, color);
        ci.cancel();
    }

    @Redirect(
            method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/scoreboard/ScoreboardObjective;getNumberFormatOr(Lnet/minecraft/scoreboard/number/NumberFormat;)Lnet/minecraft/scoreboard/number/NumberFormat;"
            )
    )
    private NumberFormat crowclient$hideScoreboardNumbers(ScoreboardObjective objective, NumberFormat fallback) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("scoreboard_clean")) {
            return BlankNumberFormat.INSTANCE;
        }
        return objective.getNumberFormatOr(fallback);
    }
}
