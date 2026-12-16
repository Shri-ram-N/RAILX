package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.jline.consoleui.prompt.ConsolePrompt;
import org.jline.consoleui.prompt.PromptResultItemIF;
import org.jline.consoleui.prompt.builder.ListPromptBuilder;
import org.jline.consoleui.prompt.builder.PromptBuilder;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

public class MenuRenderer {
    private final LineReader reader;
    private final Terminal terminal;

    public MenuRenderer(LineReader reader, Terminal terminal) {
        this.reader = reader;
        this.terminal = terminal;
    }

    public String showMenu(String name,String message,List<MenuOption> options) throws IOException {
        ConsolePrompt prompt = new ConsolePrompt(reader,terminal,new ConsolePrompt.UiConfig("> ", "  ", "> ", "  "));

        PromptBuilder builder = prompt.getPromptBuilder();

        ListPromptBuilder listPrompt = builder.createListPrompt().name(name).message(message);

        for (MenuOption option : options) {
            listPrompt.newItem(option.id()).text(option.label()).add();
        }

        listPrompt.addPrompt();

        Map<String, PromptResultItemIF> result = prompt.prompt(builder.build());

        terminal.writer().println();
        terminal.writer().flush();

        if (result.isEmpty() || result.get(name) == null) return null;
        return result.get(name).getResult();
    }

    public record MenuOption(String id, String label) {}
}
