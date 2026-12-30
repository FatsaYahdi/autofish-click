package saki.autofisht;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AutoFishTClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("autofisht");

    private enum ComboPhase { JUMP, SPIN360, NOLOOK }

    private static int hitIndex = 0;
    private static boolean wasOverlapping = false;
    private static volatile boolean combosEnabled = true;

    private static final int CLICK_DELAY_TICKS = 2;
    private static int clickDelayTicksRemaining = 0;

    private static int yawStepsRemaining = 0;
    private static final float YAW_STEP_DEGREES = 90f;
    private static final int YAW_STEP_COUNT = 4;

    private static Float originalYaw = null;
    private static boolean barActiveLastUpdate = false;

    private static final int TARGET_RGB = 0xFFFF55;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[AutoFishT] Auto-click ready.");
        AutoFishTConfig.get();
        ClientTickEvents.END_CLIENT_TICK.register(AutoFishTClient::onTick);
        AutoFishTCommands.register();
    }

    public static boolean toggleCombos() {
        combosEnabled = !combosEnabled;
        LOGGER.info("[AutoFishT] combosEnabled={}", combosEnabled);
        return combosEnabled;
    }

    private static List<ComboPhase> activePhases() {
        AutoFishTConfig cfg = AutoFishTConfig.get();
        List<ComboPhase> phases = new ArrayList<>();
        if (cfg.jumpEnabled) phases.add(ComboPhase.JUMP);
        if (cfg.spin360Enabled) phases.add(ComboPhase.SPIN360);
        if (cfg.noLookEnabled) phases.add(ComboPhase.NOLOOK);
        return phases;
    }

    public static void onTitleUpdate(Component titleText) {
        Minecraft client = Minecraft.getInstance();
        String title = titleText.getString();
        boolean hasBar = title.indexOf('▲') >= 0 && title.indexOf('■') >= 0;

        if (hasBar) {
            barActiveLastUpdate = true;

            int triangleRgb = findTriangleRgb(titleText, TARGET_RGB);
            boolean overlapping = triangleRgb == TARGET_RGB;

            if (overlapping && !wasOverlapping) {
                if (combosEnabled) {
                    performComboHit(client);
                } else {
                    click();
                    System.out.println("Clicked at index " + triangleIdx);
                }
            }
            wasOverlapping = overlapping;
        } else {
            if (barActiveLastUpdate && originalYaw != null && client.player != null) {
                client.player.setYRot(originalYaw);
                originalYaw = null;
            }
            barActiveLastUpdate = false;
            wasOverlapping = false;
        }
    }

    private static int findTriangleRgb(Component root, int targetRgb) {
        final int[] state = {-1, 0}; // [rgb, cursor]
        final boolean[] seen = {false, false}; // [tri, sq]

        root.visit((style, s) -> {
            int len = s.length();
            for (int i = 0; i < len; i++) {
                char c = s.charAt(i);
                if (c == '▲') {
                    seen[0] = true;
                    TextColor col = style.getColor();
                    state[0] = col != null ? col.getValue() : -1;
                } else if (c == '■') {
                    seen[1] = true;
                }
            }
            return (seen[0] && seen[1]) ? Optional.of(Boolean.TRUE) : Optional.empty();
        }, Style.EMPTY);

        return (seen[0] && seen[1]) ? state[0] : -2;
    }

    private static void performComboHit(Minecraft client) {
        if (client.player == null) return;

        List<ComboPhase> phases = activePhases();
        if (phases.isEmpty()) {
            click();
            return;
        }

        if (originalYaw == null) {
            originalYaw = client.player.getYRot();
        }

        ComboPhase phase = phases.get(hitIndex % phases.size());

        switch (phase) {
            case JUMP -> client.player.jumpFromGround();
            case SPIN360 -> yawStepsRemaining = YAW_STEP_COUNT;
            case NOLOOK -> client.player.setYRot(client.player.getYRot() + 180f);
        }

        clickDelayTicksRemaining = CLICK_DELAY_TICKS;
        hitIndex++;
    }

    private static void click() {
        KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(0));
    }

    private static void onTick(Minecraft client) {
        if (client.player == null) return;

        if (yawStepsRemaining > 0) {
            float newYaw = client.player.getYRot() + YAW_STEP_DEGREES;
            client.player.setYRot(newYaw);
            yawStepsRemaining--;
        }

        if (clickDelayTicksRemaining > 0) {
            clickDelayTicksRemaining--;
            if (clickDelayTicksRemaining == 0) {
                click();
            }
        }
    }
}
