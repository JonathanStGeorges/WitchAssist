package dev.witchassist.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

public class WaCommandDispatcherTest {
    @Test
    void dispatchesEveryRequiredExactPathToTypedFacadeHandlers() {
        RecordingFacade facade = new RecordingFacade();
        WaCommandDispatcher dispatcher = new WaCommandDispatcher(facade);

        List<Expectation> expectations = List.of(
                new Expectation("/wa gui", new WaCommand.GuiCommand(WaCommand.GuiCommand.Action.OPEN), "gui:OPEN"),
                new Expectation("/wa project start", new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.START), "project:START"),
                new Expectation("/wa project pause", new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.PAUSE), "project:PAUSE"),
                new Expectation("/wa project resume", new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.RESUME), "project:RESUME"),
                new Expectation("/wa project stop", new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.STOP), "project:STOP"),
                new Expectation("/wa project status", new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.STATUS), "project:STATUS"),
                new Expectation("/wa project replan", new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.REPLAN), "project:REPLAN"),
                new Expectation("/wa gather schematic", new WaCommand.GatherSchematicCommand(), "gather:schematic"),
                new Expectation("/wa gather clay 8", new WaCommand.GatherItemCommand("clay", 8), "gather:clay:8"),
                new Expectation("/wa craft torch 16", new WaCommand.CraftItemCommand("torch", 16), "craft:torch:16"),
                new Expectation("/wa craft queue", new WaCommand.CraftQueueCommand(), "craft:queue"),
                new Expectation("/wa craft stop", new WaCommand.CraftStopCommand(), "craft:stop"),
                new Expectation("/wa build start", new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.START), "build:START"),
                new Expectation("/wa build pause", new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.PAUSE), "build:PAUSE"),
                new Expectation("/wa build resume", new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.RESUME), "build:RESUME"),
                new Expectation("/wa build stop", new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.STOP), "build:STOP"),
                new Expectation("/wa build repair", new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.REPAIR), "build:REPAIR"),
                new Expectation("/wa build status", new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.STATUS), "build:STATUS"),
                new Expectation("/wa schematic select", new WaCommand.SchematicCommand(WaCommand.SchematicCommand.Action.SELECT), "schematic:SELECT"),
                new Expectation("/wa schematic materials", new WaCommand.SchematicCommand(WaCommand.SchematicCommand.Action.MATERIALS), "schematic:MATERIALS"),
                new Expectation("/wa schematic verify", new WaCommand.SchematicCommand(WaCommand.SchematicCommand.Action.VERIFY), "schematic:VERIFY"),
                new Expectation("/wa module autoplace on", new WaCommand.ModuleSetCommand("autoplace", true), "module:autoplace:on"),
                new Expectation("/wa module autoplace off", new WaCommand.ModuleSetCommand("autoplace", false), "module:autoplace:off"),
                new Expectation("/wa module list", new WaCommand.ModuleListCommand(), "module:list"),
                new Expectation("/wa bind autoplace G", new WaCommand.BindCommand("autoplace", "G"), "bind:autoplace:G"),
                new Expectation("/wa profile save builder", new WaCommand.ProfileSaveCommand("builder"), "profile:save:builder"),
                new Expectation("/wa profile load builder", new WaCommand.ProfileLoadCommand("builder"), "profile:load:builder"),
                new Expectation("/wa profile list", new WaCommand.ProfileListCommand(), "profile:list"),
                new Expectation("/wa gui reset", new WaCommand.GuiCommand(WaCommand.GuiCommand.Action.RESET), "gui:RESET"),
                new Expectation("/wa status", new WaCommand.StatusCommand(), "status"),
                new Expectation("/wa panic", new WaCommand.PanicCommand(), "panic"));

        for (Expectation expectation : expectations) {
            CommandResult result = dispatcher.dispatch(expectation.rawInput());
            assertTrue(result.success(), expectation.rawInput());
            assertEquals(expectation.expectedCommand(), facade.lastCommand, expectation.rawInput());
            assertEquals(expectation.expectedHandler(), facade.lastHandler, expectation.rawInput());
        }
    }

    @Test
    void acceptsDocumentedAliasesWithoutReplacingTheExactPaths() {
        RecordingFacade facade = new RecordingFacade();
        WaCommandDispatcher dispatcher = new WaCommandDispatcher(facade);

        CommandResult result = dispatcher.dispatch("wa profile use \"field ops\"");

        assertTrue(result.success());
        assertEquals(new WaCommand.ProfileLoadCommand("field ops"), facade.lastCommand);
        assertEquals("profile:load:field ops", facade.lastHandler);
    }

    @Test
    void reportsClearErrorsForMissingExtraInvalidAndUnknownInputs() {
        WaCommandDispatcher dispatcher = new WaCommandDispatcher(new RecordingFacade());

        List<ErrorExpectation> expectations = List.of(
                new ErrorExpectation("", "Expected '/wa <command>'. Received an empty command."),
                new ErrorExpectation("/other gui", "Expected command prefix '/wa'. Received '/other'."),
                new ErrorExpectation("/wa", "Expected a /wa command. Supported commands: gui, project, gather, craft, build, schematic, module, bind, profile, status, panic."),
                new ErrorExpectation("/wa unknown", "Unknown /wa command 'unknown'."),
                new ErrorExpectation("/wa gui open", "Unknown gui action 'open'."),
                new ErrorExpectation("/wa project", "Expected project subcommand (start|pause|resume|stop|status|replan)."),
                new ErrorExpectation("/wa project launch", "Unknown project action 'launch'."),
                new ErrorExpectation("/wa project start now", "Unexpected argument 'now'. Expected '/wa project start'."),
                new ErrorExpectation("/wa gather", "Expected gather target after '/wa gather'."),
                new ErrorExpectation("/wa gather clay", "Expected gather amount after '/wa gather <item>'."),
                new ErrorExpectation("/wa gather clay zero", "Expected gather amount to be a positive integer, received 'zero'."),
                new ErrorExpectation("/wa gather schematic now", "Unexpected argument 'now'. Expected '/wa gather schematic'."),
                new ErrorExpectation("/wa craft", "Expected craft action or item after '/wa craft'."),
                new ErrorExpectation("/wa craft torch", "Expected craft amount after '/wa craft <item>'."),
                new ErrorExpectation("/wa craft queue now", "Unexpected argument 'now'. Expected '/wa craft queue'."),
                new ErrorExpectation("/wa craft stop now", "Unexpected argument 'now'. Expected '/wa craft stop'."),
                new ErrorExpectation("/wa build", "Expected build subcommand (start|pause|resume|stop|repair|status)."),
                new ErrorExpectation("/wa build quarry", "Unknown build action 'quarry'."),
                new ErrorExpectation("/wa schematic", "Expected schematic subcommand (select|materials|verify)."),
                new ErrorExpectation("/wa schematic load", "Unknown schematic action 'load'."),
                new ErrorExpectation("/wa module", "Expected module name or 'list' after '/wa module'."),
                new ErrorExpectation("/wa module autoplace", "Expected module state after '/wa module <module>'."),
                new ErrorExpectation("/wa module autoplace maybe", "Unknown module state 'maybe'."),
                new ErrorExpectation("/wa module list now", "Unexpected argument 'now'. Expected '/wa module list'."),
                new ErrorExpectation("/wa bind", "Expected module name after '/wa bind'."),
                new ErrorExpectation("/wa bind autoplace", "Expected key after '/wa bind <module>'."),
                new ErrorExpectation("/wa bind autoplace G extra", "Unexpected argument 'extra'. Expected '/wa bind <module> <key>'."),
                new ErrorExpectation("/wa profile", "Expected profile subcommand (save|load|list)."),
                new ErrorExpectation("/wa profile use", "Expected profile name after '/wa profile load'."),
                new ErrorExpectation("/wa profile delete builder", "Unknown profile action 'delete'."),
                new ErrorExpectation("/wa gui reset now", "Unexpected argument 'now'. Expected '/wa gui reset'."),
                new ErrorExpectation("/wa status details", "Unexpected argument 'details'. Expected '/wa status'."),
                new ErrorExpectation("/wa panic now", "Unexpected argument 'now'. Expected '/wa panic'."),
                new ErrorExpectation("/wa profile load \"broken", "Unterminated quoted argument in command: /wa profile load \"broken"));

        for (ErrorExpectation expectation : expectations) {
            CommandResult result = dispatcher.dispatch(expectation.rawInput());
            assertFalse(result.success(), expectation.rawInput());
            assertTrue(result.message().startsWith(expectation.messagePrefix()), expectation.rawInput() + " -> " + result.message());
        }
    }

    @Test
    void preservesFacadeFailuresAndWrapsUnexpectedExceptions() {
        WaCommandDispatcher failingDispatcher = new WaCommandDispatcher(new WitchAssistApplicationFacade() {
            @Override
            public CommandResult handleBuild(WaCommand.BuildCommand command) {
                return CommandResult.failure("build rejected");
            }
        });
        WaCommandDispatcher crashingDispatcher = new WaCommandDispatcher(new WitchAssistApplicationFacade() {
            @Override
            public CommandResult handleStatus(WaCommand.StatusCommand command) {
                throw new IllegalStateException("render thread offline");
            }
        });

        CommandResult failure = failingDispatcher.dispatch("/wa build repair");
        CommandResult crash = crashingDispatcher.dispatch("/wa status");

        assertFalse(failure.success());
        assertEquals("build rejected", failure.message());
        assertFalse(crash.success());
        assertTrue(crash.message().startsWith("Command execution failed: render thread offline"));
    }

    @Test
    void exposesTypedCommandsForDownstreamCoreIntegration() {
        WaCommandDispatcher dispatcher = new WaCommandDispatcher(new RecordingFacade());

        WaCommand parsedGather = dispatcher.parse("wa gather \"oak log\" 12");
        WaCommand parsedModule = dispatcher.parse("wa module logistics off");

        WaCommand.GatherItemCommand gatherCommand = assertInstanceOf(WaCommand.GatherItemCommand.class, parsedGather);
        assertEquals("oak log", gatherCommand.item());
        assertEquals(12, gatherCommand.amount());

        WaCommand.ModuleSetCommand moduleCommand = assertInstanceOf(WaCommand.ModuleSetCommand.class, parsedModule);
        assertEquals("logistics", moduleCommand.module());
        assertFalse(moduleCommand.enabled());
    }

    private record Expectation(String rawInput, WaCommand expectedCommand, String expectedHandler) {
    }

    private record ErrorExpectation(String rawInput, String messagePrefix) {
    }

    private static final class RecordingFacade implements WitchAssistApplicationFacade {
        private WaCommand lastCommand;
        private String lastHandler;

        @Override
        public CommandResult handleGui(WaCommand.GuiCommand command) {
            return record(command, "gui:" + command.action());
        }

        @Override
        public CommandResult handleProject(WaCommand.ProjectCommand command) {
            return record(command, "project:" + command.action());
        }

        @Override
        public CommandResult handleGatherItem(WaCommand.GatherItemCommand command) {
            return record(command, "gather:" + command.item() + ":" + command.amount());
        }

        @Override
        public CommandResult handleGatherSchematic(WaCommand.GatherSchematicCommand command) {
            return record(command, "gather:schematic");
        }

        @Override
        public CommandResult handleCraftItem(WaCommand.CraftItemCommand command) {
            return record(command, "craft:" + command.item() + ":" + command.amount());
        }

        @Override
        public CommandResult handleCraftQueue(WaCommand.CraftQueueCommand command) {
            return record(command, "craft:queue");
        }

        @Override
        public CommandResult handleCraftStop(WaCommand.CraftStopCommand command) {
            return record(command, "craft:stop");
        }

        @Override
        public CommandResult handleBuild(WaCommand.BuildCommand command) {
            return record(command, "build:" + command.action());
        }

        @Override
        public CommandResult handleSchematic(WaCommand.SchematicCommand command) {
            return record(command, "schematic:" + command.action());
        }

        @Override
        public CommandResult handleModuleSet(WaCommand.ModuleSetCommand command) {
            return record(command, "module:" + command.module() + ":" + (command.enabled() ? "on" : "off"));
        }

        @Override
        public CommandResult handleModuleList(WaCommand.ModuleListCommand command) {
            return record(command, "module:list");
        }

        @Override
        public CommandResult handleBind(WaCommand.BindCommand command) {
            return record(command, "bind:" + command.module() + ":" + command.key());
        }

        @Override
        public CommandResult handleProfileSave(WaCommand.ProfileSaveCommand command) {
            return record(command, "profile:save:" + command.name());
        }

        @Override
        public CommandResult handleProfileLoad(WaCommand.ProfileLoadCommand command) {
            return record(command, "profile:load:" + command.name());
        }

        @Override
        public CommandResult handleProfileList(WaCommand.ProfileListCommand command) {
            return record(command, "profile:list");
        }

        @Override
        public CommandResult handleStatus(WaCommand.StatusCommand command) {
            return record(command, "status");
        }

        @Override
        public CommandResult handlePanic(WaCommand.PanicCommand command) {
            return record(command, "panic");
        }

        private CommandResult record(WaCommand command, String handler) {
            this.lastCommand = command;
            this.lastHandler = handler;
            return CommandResult.success(handler);
        }
    }
}
