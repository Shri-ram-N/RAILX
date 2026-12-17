package com.railx.presentation.cli;

import org.jline.terminal.Terminal;

public class StartupScreen {

    private final Terminal terminal;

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
                                                     
                                                     
            RAILWAY RESERVATION SYSTEM
        """;

        terminal.writer().println(logo);
        terminal.writer().println(CLIDesign.DIVIDER);
        terminal.flush();
    }

    private void animateStartup() {
        String[] frames = {"|", "/", "-", "\\"};

        String[] messages = {
                "Initializing RAILX",
                "Loading application modules",
                "Preparing railway services",
                "Starting reservation engine"
        };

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
