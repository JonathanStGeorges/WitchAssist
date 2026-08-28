package dev.witchassist.command;

import java.util.ArrayList;
import java.util.List;

public final class WaCommandDispatcher {
    private static final String SUPPORTED_COMMANDS =
            "gui, project, gather, craft, build, schematic, module, bind, profile, status, panic";

    private final WitchAssistApplicationFacade application;

    public WaCommandDispatcher(WitchAssistApplicationFacade application) {
        if (application == null) {
            throw new IllegalArgumentException("Application facade must not be null");
        }
        this.application = application;
    }

    public CommandResult dispatch(String rawInput) {
        try {
            WaCommand command = parse(rawInput);
            return application.execute(command);
        } catch (CommandSyntaxException syntaxException) {
            return CommandResult.failure(syntaxException.getMessage());
        } catch (CommandExecutionException executionException) {
            return CommandResult.failure(executionException.getMessage());
        } catch (RuntimeException exception) {
            String detail = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            return CommandResult.failure("Command execution failed: " + detail);
        }
    }

    public WaCommand parse(String rawInput) {
        List<String> tokens = tokenize(rawInput);
        if (tokens.isEmpty()) {
            throw new CommandSyntaxException("Expected '/wa <command>'. Received an empty command.");
        }

        String root = tokens.removeFirst();
        if (!"/wa".equals(root) && !"wa".equals(root)) {
            throw new CommandSyntaxException("Expected command prefix '/wa'. Received '" + root + "'.");
        }
        if (tokens.isEmpty()) {
            throw new CommandSyntaxException("Expected a /wa command. Supported commands: " + SUPPORTED_COMMANDS + ".");
        }

        Cursor cursor = new Cursor(tokens);
        String commandName = cursor.take();
        return switch (commandName) {
            case "gui" -> parseGui(cursor);
            case "project" -> parseProject(cursor);
            case "gather" -> parseGather(cursor);
            case "craft" -> parseCraft(cursor);
            case "build" -> parseBuild(cursor);
            case "schematic" -> parseSchematic(cursor);
            case "module" -> parseModule(cursor);
            case "bind" -> parseBind(cursor);
            case "profile" -> parseProfile(cursor);
            case "status" -> parseStatus(cursor);
            case "panic" -> parsePanic(cursor);
            default -> throw new CommandSyntaxException("Unknown /wa command '" + commandName + "'. Supported commands: " + SUPPORTED_COMMANDS + ".");
        };
    }

    private WaCommand parseGui(Cursor cursor) {
        if (!cursor.hasNext()) {
            return new WaCommand.GuiCommand(WaCommand.GuiCommand.Action.OPEN);
        }
        String action = cursor.take();
        if ("reset".equals(action)) {
            cursor.expectNoMore("'/wa gui reset'");
            return new WaCommand.GuiCommand(WaCommand.GuiCommand.Action.RESET);
        }
        throw new CommandSyntaxException("Unknown gui action '" + action + "'. Supported forms: '/wa gui' and '/wa gui reset'.");
    }

    private WaCommand parseProject(Cursor cursor) {
        String action = cursor.require("project subcommand (start|pause|resume|stop|status|replan)");
        WaCommand.ProjectCommand.Action parsedAction = switch (action) {
            case "start" -> WaCommand.ProjectCommand.Action.START;
            case "pause" -> WaCommand.ProjectCommand.Action.PAUSE;
            case "resume" -> WaCommand.ProjectCommand.Action.RESUME;
            case "stop" -> WaCommand.ProjectCommand.Action.STOP;
            case "status" -> WaCommand.ProjectCommand.Action.STATUS;
            case "replan" -> WaCommand.ProjectCommand.Action.REPLAN;
            default -> throw new CommandSyntaxException("Unknown project action '" + action + "'. Supported actions: start, pause, resume, stop, status, replan.");
        };
        cursor.expectNoMore("'/wa project " + action + "'");
        return new WaCommand.ProjectCommand(parsedAction);
    }

    private WaCommand parseGather(Cursor cursor) {
        String first = cursor.require("gather target after '/wa gather'");
        if ("schematic".equals(first)) {
            cursor.expectNoMore("'/wa gather schematic'");
            return new WaCommand.GatherSchematicCommand();
        }

        String amountToken = cursor.require("gather amount after '/wa gather <item>'");
        int amount = parsePositiveInt(amountToken, "gather amount");
        cursor.expectNoMore("'/wa gather <item> <amount>'");
        return new WaCommand.GatherItemCommand(first, amount);
    }

    private WaCommand parseCraft(Cursor cursor) {
        String first = cursor.require("craft action or item after '/wa craft'");
        return switch (first) {
            case "queue" -> {
                cursor.expectNoMore("'/wa craft queue'");
                yield new WaCommand.CraftQueueCommand();
            }
            case "stop" -> {
                cursor.expectNoMore("'/wa craft stop'");
                yield new WaCommand.CraftStopCommand();
            }
            default -> {
                String amountToken = cursor.require("craft amount after '/wa craft <item>'");
                int amount = parsePositiveInt(amountToken, "craft amount");
                cursor.expectNoMore("'/wa craft <item> <amount>'");
                yield new WaCommand.CraftItemCommand(first, amount);
            }
        };
    }

    private WaCommand parseBuild(Cursor cursor) {
        String action = cursor.require("build subcommand (start|pause|resume|stop|repair|status)");
        WaCommand.BuildCommand.Action parsedAction = switch (action) {
            case "start" -> WaCommand.BuildCommand.Action.START;
            case "pause" -> WaCommand.BuildCommand.Action.PAUSE;
            case "resume" -> WaCommand.BuildCommand.Action.RESUME;
            case "stop" -> WaCommand.BuildCommand.Action.STOP;
            case "repair" -> WaCommand.BuildCommand.Action.REPAIR;
            case "status" -> WaCommand.BuildCommand.Action.STATUS;
            default -> throw new CommandSyntaxException("Unknown build action '" + action + "'. Supported actions: start, pause, resume, stop, repair, status.");
        };
        cursor.expectNoMore("'/wa build " + action + "'");
        return new WaCommand.BuildCommand(parsedAction);
    }

    private WaCommand parseSchematic(Cursor cursor) {
        String action = cursor.require("schematic subcommand (select|materials|verify)");
        WaCommand.SchematicCommand.Action parsedAction = switch (action) {
            case "select" -> WaCommand.SchematicCommand.Action.SELECT;
            case "materials" -> WaCommand.SchematicCommand.Action.MATERIALS;
            case "verify" -> WaCommand.SchematicCommand.Action.VERIFY;
            default -> throw new CommandSyntaxException("Unknown schematic action '" + action + "'. Supported actions: select, materials, verify.");
        };
        cursor.expectNoMore("'/wa schematic " + action + "'");
        return new WaCommand.SchematicCommand(parsedAction);
    }

    private WaCommand parseModule(Cursor cursor) {
        String first = cursor.require("module name or 'list' after '/wa module'");
        if ("list".equals(first)) {
            cursor.expectNoMore("'/wa module list'");
            return new WaCommand.ModuleListCommand();
        }

        String state = cursor.require("module state after '/wa module <module>'");
        boolean enabled = switch (state) {
            case "on" -> true;
            case "off" -> false;
            default -> throw new CommandSyntaxException("Unknown module state '" + state + "'. Supported forms: '/wa module <module> on', '/wa module <module> off', '/wa module list'.");
        };
        cursor.expectNoMore("'/wa module <module> " + state + "'");
        return new WaCommand.ModuleSetCommand(first, enabled);
    }

    private WaCommand parseBind(Cursor cursor) {
        String module = cursor.require("module name after '/wa bind'");
        String key = cursor.require("key after '/wa bind <module>'");
        cursor.expectNoMore("'/wa bind <module> <key>'");
        return new WaCommand.BindCommand(module, key);
    }

    private WaCommand parseProfile(Cursor cursor) {
        String action = cursor.require("profile subcommand (save|load|list)");
        return switch (action) {
            case "save" -> {
                String name = cursor.require("profile name after '/wa profile save'");
                cursor.expectNoMore("'/wa profile save <name>'");
                yield new WaCommand.ProfileSaveCommand(name);
            }
            case "load", "use" -> {
                String name = cursor.require("profile name after '/wa profile load'");
                cursor.expectNoMore("'/wa profile load <name>'");
                yield new WaCommand.ProfileLoadCommand(name);
            }
            case "list" -> {
                cursor.expectNoMore("'/wa profile list'");
                yield new WaCommand.ProfileListCommand();
            }
            default -> throw new CommandSyntaxException("Unknown profile action '" + action + "'. Supported actions: save, load, list.");
        };
    }

    private WaCommand parseStatus(Cursor cursor) {
        cursor.expectNoMore("'/wa status'");
        return new WaCommand.StatusCommand();
    }

    private WaCommand parsePanic(Cursor cursor) {
        cursor.expectNoMore("'/wa panic'");
        return new WaCommand.PanicCommand();
    }

    private int parsePositiveInt(String token, String label) {
        try {
            int parsed = Integer.parseInt(token);
            if (parsed <= 0) {
                throw new NumberFormatException(token);
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new CommandSyntaxException("Expected " + label + " to be a positive integer, received '" + token + "'.");
        }
    }

    private List<String> tokenize(String rawInput) {
        if (rawInput == null) {
            throw new CommandSyntaxException("Expected '/wa <command>'. Received null input.");
        }

        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean escaped = false;
        char quote = 0;
        for (int index = 0; index < rawInput.length(); index++) {
            char currentChar = rawInput.charAt(index);
            if (escaped) {
                current.append(currentChar);
                escaped = false;
                continue;
            }
            if (currentChar == '\\') {
                escaped = true;
                continue;
            }
            if (quote != 0) {
                if (currentChar == quote) {
                    quote = 0;
                } else {
                    current.append(currentChar);
                }
                continue;
            }
            if (currentChar == '\'' || currentChar == '"') {
                quote = currentChar;
                continue;
            }
            if (Character.isWhitespace(currentChar)) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(currentChar);
        }

        if (escaped) {
            current.append('\\');
        }
        if (quote != 0) {
            throw new CommandSyntaxException("Unterminated quoted argument in command: " + rawInput);
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private static final class Cursor {
        private final List<String> tokens;
        private int index;

        private Cursor(List<String> tokens) {
            this.tokens = tokens;
        }

        private boolean hasNext() {
            return index < tokens.size();
        }

        private String take() {
            return tokens.get(index++);
        }

        private String require(String expectation) {
            if (!hasNext()) {
                throw new CommandSyntaxException("Expected " + expectation + ".");
            }
            return take();
        }

        private void expectNoMore(String usage) {
            if (!hasNext()) {
                return;
            }
            throw new CommandSyntaxException("Unexpected argument '" + take() + "'. Expected " + usage + ".");
        }
    }

    public static final class CommandSyntaxException extends RuntimeException {
        private CommandSyntaxException(String message) {
            super(message);
        }
    }
}
