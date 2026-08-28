package dev.witchassist.command;

public record CommandResult(boolean success, String message) {
    public CommandResult {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Command message must not be blank");
        }
    }

    public static CommandResult success(String message) {
        return new CommandResult(true, message);
    }

    public static CommandResult failure(String message) {
        return new CommandResult(false, message);
    }
}
