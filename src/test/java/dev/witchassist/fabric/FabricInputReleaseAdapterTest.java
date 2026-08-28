package dev.witchassist.fabric;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.input.Input;
import net.minecraft.client.option.KeyBinding;
import org.junit.jupiter.api.Test;

class FabricInputReleaseAdapterTest {
    @Test
    void releaseOwnedInputsClearsPressedMovementUseAndAttackState() {
        KeyBinding forward = key("forward");
        KeyBinding left = key("left");
        KeyBinding back = key("back");
        KeyBinding right = key("right");
        KeyBinding jump = key("jump");
        KeyBinding sneak = key("sneak");
        KeyBinding sprint = key("sprint");
        KeyBinding use = key("use");
        KeyBinding attack = key("attack");
        for (KeyBinding binding : new KeyBinding[] {forward, left, back, right, jump, sneak, sprint, use, attack}) {
            binding.setPressed(true);
        }
        Input input = new Input();
        input.movementForward = 1.0F;
        input.movementSideways = -1.0F;
        input.pressingForward = true;
        input.pressingBack = true;
        input.pressingLeft = true;
        input.pressingRight = true;
        input.jumping = true;
        input.sneaking = true;

        FabricInputReleaseAdapter.releaseOwnedInputs(
                new FabricInputReleaseAdapter.OwnedInputBindings(forward, left, back, right, jump, sneak, sprint, use, attack),
                input);

        for (KeyBinding binding : new KeyBinding[] {forward, left, back, right, jump, sneak, sprint, use, attack}) {
            assertFalse(binding.isPressed());
        }
        assertEquals(0.0F, input.movementForward);
        assertEquals(0.0F, input.movementSideways);
        assertFalse(input.pressingForward);
        assertFalse(input.pressingBack);
        assertFalse(input.pressingLeft);
        assertFalse(input.pressingRight);
        assertFalse(input.jumping);
        assertFalse(input.sneaking);
    }

    private static KeyBinding key(String name) {
        return new KeyBinding("key.witchassist.test." + name, 0, "key.categories.witchassist");
    }
}
