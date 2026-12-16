package com.railx.presentation.cli;

import java.io.IOException;
import java.util.List;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import com.railx.config.ApplicationContext;
import com.railx.model.User;
import com.railx.model.enums.UserRole;
import com.railx.presentation.cli.MenuRenderer.MenuOption;

public class CLIApplication {
    private final ApplicationContext context;

    public CLIApplication(ApplicationContext context) {
        this.context = context;
    }

    public void start() {

        try (Terminal terminal = TerminalBuilder.builder().system(true).build()) {
            LineReader reader = LineReaderBuilder.builder().terminal(terminal).build();

            InputRenderer inputRenderer = new InputRenderer(reader);

            MenuRenderer menuRenderer = new MenuRenderer(reader, terminal);

            AuthMenu authMenu = new AuthMenu(context.getAuthService(),menuRenderer,inputRenderer);

            PassengerMenu passengerMenu = new PassengerMenu(menuRenderer,inputRenderer,context.getAuthService());

            AdminMenu adminMenu = new AdminMenu(menuRenderer,inputRenderer,context.getAuthService());

            showMainMenu(menuRenderer,inputRenderer,authMenu, passengerMenu, adminMenu);

        } 
        catch (IOException e) {
            throw new RuntimeException("Failed to initialize RAILX.", e);
        }
    }

    private void showMainMenu( MenuRenderer menuRenderer, InputRenderer inputRenderer, AuthMenu authMenu,PassengerMenu passengerMenu,AdminMenu adminMenu) throws IOException {

        List<MenuOption> options = List.of(
                new MenuOption("login", "Login"),
                new MenuOption("register", "Register"),
                new MenuOption("about", "About RAILX"),
                new MenuOption("exit", "Exit")
        );

        boolean running = true;

        while (running) {

            String selected = menuRenderer.showMenu("mainMenu","RAILX - Railway Reservation System",options);
            if (selected == null) break;

            switch (selected) {
                case "login" -> {

                    boolean loggedIn = authMenu.showLogin();
                    if (loggedIn) {
                        User user = context.getSessionManager().getCurrentUser();

                        if (user == null) {
                            inputRenderer.printMessage("Unable to retrieve authenticated session.");
                            break;
                        }
                        UserRole role = user.getRole();
                        switch (role) {
                            case PASSENGER -> passengerMenu.show();
                            case ADMIN -> adminMenu.show();
                        }
                    }
                }

                case "register" -> authMenu.showRegister();

                case "about" -> {
                    inputRenderer.printMessage("RAILX - Railway Reservation System");
                    inputRenderer.printMessage("A command-line railway reservation application.");
                }

                case "exit" -> {
                    inputRenderer.printMessage("Thank you for using RAILX!");
                    running = false;
                }

                default -> inputRenderer.printMessage("Invalid selection.");
            }
        }
    }
}
