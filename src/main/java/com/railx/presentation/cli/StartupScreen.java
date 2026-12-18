package com.railx.presentation.cli;

import org.jline.terminal.Terminal;

public class StartupScreen {
    private final Terminal terminal;
    private static final String RESET = "\u001B[0m";
    private static final String CYAN = "\u001B[36m";
    private static final String BLUE = "\u001B[34m";
    private static final String YELLOW = "\u001B[33m";
    private static final String GREEN = "\u001B[32m";

    public StartupScreen(Terminal terminal) {
        this.terminal = terminal;
    }

    public void show() {
        terminal.puts(org.jline.utils.InfoCmp.Capability.clear_screen);
        terminal.flush();

        printLogo();
        animateStartup();
        printWelcome();
    }

    private void printLogo() {
        String logo = """

            ░█████████     ░███    ░██████░██         ░██    ░██
            ░██     ░██   ░██░██     ░██  ░██          ░██  ░██
            ░██     ░██  ░██  ░██    ░██  ░██           ░██░██
            ░█████████  ░█████████   ░██  ░██            ░███
            ░██   ░██   ░██    ░██   ░██  ░██           ░██░██
            ░██    ░██  ░██    ░██   ░██  ░██          ░██  ░██
            ░██     ░██ ░██    ░██ ░██████░██████████ ░██    ░██

        """;

        terminal.writer().println(CYAN + logo + RESET);
        terminal.writer().println(YELLOW + "            RAILWAY RESERVATION SYSTEM"+RESET);
        terminal.writer().println(GREEN + CLIDesign.DIVIDER + RESET);
        terminal.flush();
    }

    private void animateStartup() {
        String[] frames = {"|", "/", "-", "\\"};

        String[] messages = {"Initializing RAILX","Loading application modules","Preparing railway services","Starting reservation engine"};

        for (String message : messages) {
            for (int i=0;i<8;i++) {
                terminal.writer().print("\r"+frames[i % frames.length] + " " + message + "...");
                terminal.flush();

                try {
                    Thread.sleep(100);
                }
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            terminal.writer().print("\r✓ "+message+"\n");
            terminal.flush();
        }
    }

    private void printWelcome() {
        terminal.writer().println();
        terminal.writer().println(CLIDesign.DIVIDER);
        terminal.writer().println("        WELCOME TO RAILX");
        terminal.writer().println(" Your Journey. Your Reservation.");
        terminal.writer().println(CLIDesign.DIVIDER);
        terminal.writer().println();

        terminal.flush();
    }
}
