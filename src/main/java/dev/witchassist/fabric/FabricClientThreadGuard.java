package dev.witchassist.fabric;

import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;

public final class FabricClientThreadGuard {
    public boolean isOnClientThread(MinecraftClient client) {
        return Objects.requireNonNull(client, "client").isOnThread();
    }

    public void run(MinecraftClient client, String action, Runnable runnable) {
        Objects.requireNonNull(runnable, "runnable");
        query(client, action, () -> {
            runnable.run();
            return null;
        });
    }

    public <T> T query(MinecraftClient client, String action, Supplier<T> supplier) {
        MinecraftClient actualClient = Objects.requireNonNull(client, "client");
        String actualAction = requireAction(action);
        Supplier<T> actualSupplier = Objects.requireNonNull(supplier, "supplier");
        if (actualClient.isOnThread()) {
            return actualSupplier.get();
        }
        try {
            return actualClient.submit(actualSupplier).join();
        } catch (CancellationException exception) {
            throw new IllegalStateException("Client thread task was cancelled while " + actualAction + ".", exception);
        } catch (CompletionException exception) {
            throw rethrow(actualAction, exception.getCause());
        }
    }

    private static RuntimeException rethrow(String action, Throwable cause) {
        if (cause instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (cause instanceof Error error) {
            throw error;
        }
        return new IllegalStateException("Client thread task failed while " + action + ".", cause);
    }

    private static String requireAction(String action) {
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("action must not be blank");
        }
        return action;
    }
}
