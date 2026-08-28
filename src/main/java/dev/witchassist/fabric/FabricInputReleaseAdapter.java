package dev.witchassist.fabric;

import java.util.List;
import java.util.Objects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

public final class FabricInputReleaseAdapter {
    private final FabricClientThreadGuard clientThreadGuard;

    public FabricInputReleaseAdapter() {
        this(new FabricClientThreadGuard());
    }

    public FabricInputReleaseAdapter(FabricClientThreadGuard clientThreadGuard) {
        this.clientThreadGuard = Objects.requireNonNull(clientThreadGuard, "clientThreadGuard");
    }

    public void releaseForPause(MinecraftClient client) {
        release(client, InputReleaseReason.PAUSE);
    }

    public void releaseForDisable(MinecraftClient client) {
        release(client, InputReleaseReason.DISABLE);
    }

    public void releaseForDisconnect(MinecraftClient client) {
        release(client, InputReleaseReason.DISCONNECT);
    }

    public void releaseForPanic(MinecraftClient client) {
        release(client, InputReleaseReason.PANIC);
    }

    public void release(MinecraftClient client, InputReleaseReason reason) {
        Objects.requireNonNull(client, "client");
        InputReleaseReason actualReason = Objects.requireNonNull(reason, "reason");
        clientThreadGuard.run(client, "releasing owned inputs for " + actualReason.label(), () ->
                releaseOwnedInputs(OwnedInputBindings.from(client.options), client.player == null ? null : client.player.input));
    }

    static void releaseOwnedInputs(OwnedInputBindings bindings, Input input) {
        Objects.requireNonNull(bindings, "bindings");
        for (KeyBinding binding : bindings.asList()) {
            binding.setPressed(false);
        }
        if (input == null) {
            return;
        }
        input.movementForward = 0.0F;
        input.movementSideways = 0.0F;
        input.pressingForward = false;
        input.pressingBack = false;
        input.pressingLeft = false;
        input.pressingRight = false;
        input.jumping = false;
        input.sneaking = false;
    }

    public enum InputReleaseReason {
        PAUSE("pause"),
        DISABLE("disable"),
        DISCONNECT("disconnect"),
        PANIC("panic");

        private final String label;

        InputReleaseReason(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    record OwnedInputBindings(
            KeyBinding forward,
            KeyBinding left,
            KeyBinding back,
            KeyBinding right,
            KeyBinding jump,
            KeyBinding sneak,
            KeyBinding sprint,
            KeyBinding use,
            KeyBinding attack) {

        OwnedInputBindings {
            Objects.requireNonNull(forward, "forward");
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(back, "back");
            Objects.requireNonNull(right, "right");
            Objects.requireNonNull(jump, "jump");
            Objects.requireNonNull(sneak, "sneak");
            Objects.requireNonNull(sprint, "sprint");
            Objects.requireNonNull(use, "use");
            Objects.requireNonNull(attack, "attack");
        }

        static OwnedInputBindings from(GameOptions options) {
            Objects.requireNonNull(options, "options");
            return new OwnedInputBindings(
                    options.forwardKey,
                    options.leftKey,
                    options.backKey,
                    options.rightKey,
                    options.jumpKey,
                    options.sneakKey,
                    options.sprintKey,
                    options.useKey,
                    options.attackKey);
        }

        List<KeyBinding> asList() {
            return List.of(forward, left, back, right, jump, sneak, sprint, use, attack);
        }
    }
}
