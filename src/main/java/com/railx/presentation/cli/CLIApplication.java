package com.railx.presentation.cli;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import com.railx.config.ApplicationContext;
import com.railx.model.User;
import com.railx.model.enums.UserRole;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.scheduler.BookingExpiryScheduler;

public class CLIApplication {
    private final ApplicationContext context;

    public CLIApplication(ApplicationContext context) {
        this.context = context;
    }

    public void start(BookingExpiryScheduler scheduler) {

        try (Terminal terminal = TerminalBuilder.builder().system(true).build()) {

            LineReader reader = LineReaderBuilder.builder().terminal(terminal).build();

            InputRenderer inputRenderer = new InputRenderer(reader);
            MenuRenderer menuRenderer = new MenuRenderer(reader, terminal);

            StartupScreen startupScreen = new StartupScreen(terminal);
            startupScreen.show();

            if (!initializeAdmin(inputRenderer)) return;

            scheduler.start();

            AuthMenu authMenu = new AuthMenu(context.getAuthService(),context.getPasswordResetService(),menuRenderer,inputRenderer);

            PassengerMenu passengerMenu = new PassengerMenu(menuRenderer, inputRenderer, context.getAuthService(),context.getTrainService(), context.getStationService(),context.getBookingService(), context.getPaymentService(),context.getPassengerProfileService(), context.getCancellationService(), context.getConnectingJourneyService());

            UserManagementMenu userManagementMenu = new UserManagementMenu(menuRenderer, inputRenderer, context.getUserManagementService());

            CoachBerthManagementMenu coachBerthManagementMenu = new CoachBerthManagementMenu(menuRenderer, inputRenderer, context.getCoachBerthManagementService(),context.getTrainService());

            TrainManagementMenu trainManagementMenu = new TrainManagementMenu(menuRenderer, inputRenderer, context.getTrainService());

            StationManagementMenu stationManagementMenu = new StationManagementMenu(menuRenderer, inputRenderer, context.getStationService());

            TrainScheduleManagementMenu trainScheduleManagementMenu = new TrainScheduleManagementMenu(menuRenderer, inputRenderer, context.getTrainRunService(),context.getTrainService(), context.getStationService());

            BookingMonitoringMenu bookingMonitoringMenu = new BookingMonitoringMenu(menuRenderer, inputRenderer, context.getBookingService(), context.getTrainService());

            AdminMenu adminMenu = new AdminMenu(menuRenderer,inputRenderer,context.getAuthService(),userManagementMenu,coachBerthManagementMenu,trainManagementMenu,stationManagementMenu,trainScheduleManagementMenu,bookingMonitoringMenu,context.getTrainService(),context.getStationService(),context.getTrainRunService(),context.getBookingService());

            showMainMenu(menuRenderer, inputRenderer, authMenu, passengerMenu, adminMenu);

        }
        catch (IOException e) {
            throw new RuntimeException("Failed to initialize RAILX.", e);
        }
    }

    private boolean initializeAdmin(InputRenderer inputRenderer) {
        try {
            if (context.getAuthService().isAdminInitialized()) return true;

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("INITIAL ADMIN CONFIGURATION"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("");
            inputRenderer.printMsg("Welcome to RAILX!");
            inputRenderer.printMsg("No administrator account has been configured.");
            inputRenderer.printMsg("Create the initial administrator account to continue.");
            inputRenderer.printMsg("");

            while (true) {
                String email = inputRenderer.readEmail();
                String password = inputRenderer.readRegistrationPassword("Admin password");
                String confirmPassword = inputRenderer.readRequiredPassword("Confirm password");

                if (!password.equals(confirmPassword)) {
                    inputRenderer.printMsg("Passwords do not match. Please try again.");
                    inputRenderer.printMsg("");
                    continue;
                }

                try {
                    context.getAuthService().bootstrapAdmin(email, password);

                    inputRenderer.printMsg("");
                    inputRenderer.printMsg("Initial administrator account created successfully.");
                    inputRenderer.printMsg("You can now log in using your admin credentials.");
                    inputRenderer.printMsg("");

                    return true;
                }
                catch (SQLException | RuntimeException e) {
                    inputRenderer.printMsg("");
                    inputRenderer.printMsg("Admin setup failed: " + e.getMessage());
                    inputRenderer.printMsg("");
                    return false;
                }
            }
        }
        catch (SQLException | RuntimeException e) {
            inputRenderer.printMsg("");
            inputRenderer.printMsg("Unable to initialize RAILX: " + e.getMessage());
            return false;
        }
    }

    private void showMainMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer,AuthMenu authMenu, PassengerMenu passengerMenu, AdminMenu adminMenu) throws IOException {

        List<MenuOption> options = List.of(
                new MenuOption("login", "Login"),
                new MenuOption("register", "Register"),
                new MenuOption("forgot", "Forgot Password"),
                new MenuOption("about", "About RAILX"),
                new MenuOption("exit", "Exit"));

        boolean running = true;

        while (running) {
            String selected = menuRenderer.showMenu("mainMenu", "RAILX - Railway Reservation System", options);
            if (selected == null) break;

            switch (selected) {
                case "login" -> {
                    boolean loggedIn = authMenu.showLogin();

                    if (loggedIn) {
                        User user = context.getSessionManager().getCurrentUser();

                        if (user == null) {
                            inputRenderer.printMsg("Unable to retrieve authenticated session.");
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

                case "forgot" -> authMenu.showForgotPassword();

                case "about" -> {
                    inputRenderer.printMsg("");
                    inputRenderer.printMsg("RAILX - Railway Reservation System");
                    inputRenderer.printMsg("A CLI Railway Reservation Application.");
                    inputRenderer.printMsg("");
                }

                case "exit" -> {
                    inputRenderer.printMsg("Thank you for using RAILX!");
                    running = false;
                }

                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }
}
