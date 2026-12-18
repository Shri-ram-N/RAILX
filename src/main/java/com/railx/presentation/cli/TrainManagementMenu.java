package com.railx.presentation.cli;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.railx.model.Train;
import com.railx.model.enums.TrainStatus;
import com.railx.model.enums.TrainType;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.train.TrainService;

public class TrainManagementMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final TrainService trainService;

    public TrainManagementMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, TrainService trainService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.trainService = trainService;
    }

    public void show() throws IOException {
        List<MenuOption> options = List.of(
                new MenuOption("create", "Create Train"),
                new MenuOption("view", "View All Trains"),
                new MenuOption("update", "Update Train"),
                new MenuOption("status", "Update Train Status"),
                new MenuOption("back", "Back")
        );

        boolean running = true;

        while (running) {
            String selected = menuRenderer.showMenu("trainManagement", "TRAIN MANAGEMENT", options);

            if (selected == null || selected.equals("back")) break;

            try {
                switch (selected) {
                    case "create" -> createTrain();
                    case "view" -> viewTrains();
                    case "update" -> updateTrain();
                    case "status" -> updateTrainStatus();
                    default -> inputRenderer.printMsg("Invalid selection.");
                }
            }
            catch (RuntimeException e) {
                inputRenderer.printMsg("Error: " + e.getMessage());
            }
        }
    }

    private void createTrain() throws IOException {
        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("CREATE TRAIN"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        String number = readTrainNumber("Enter Train Number: ");
        String name = inputRenderer.readRequiredText("Enter Train Name: ");

        TrainType type = selectTrainType();
        if (type == null) return;

        Train train = new Train();
        train.setTrainNumber(number);
        train.setTrainName(name);
        train.setTrainType(type);
        train.setStatus(TrainStatus.ACTIVE);

        Long trainId = trainService.createTrain(train);

        inputRenderer.printMsg("Train created successfully. Train ID: " + trainId);
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void viewTrains() {
        List<Train> trains = trainService.getAllTrains();

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("ALL TRAINS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        if (trains.isEmpty()) inputRenderer.printMsg("No trains found.");
        else {
            for (Train train : trains) {
                inputRenderer.printMsg("ID: " + train.getId()+ " | Number: " + train.getTrainNumber()+ " | Name: " + train.getTrainName()+ " | Type: " + train.getTrainType()+ " | Status: " + train.getStatus()
                );
            }
        }
        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void updateTrain() throws IOException {
        viewTrains();

        Long trainId = readPositiveLong("Enter Train ID: ");
        Train train = trainService.getTrainById(trainId);

        String number = readTrainNumber("Enter New Train Number: ");
        String name = inputRenderer.readRequiredText("Enter New Train Name: ");

        TrainType type = selectTrainType();
        if (type == null) return;

        train.setTrainNumber(number);
        train.setTrainName(name);
        train.setTrainType(type);

        if (trainService.updateTrain(train)) inputRenderer.printMsg("Train updated successfully.");
        else inputRenderer.printMsg("Train update failed.");
    }

    private void updateTrainStatus() throws IOException {
        viewTrains();

        Long trainId = readPositiveLong("Enter Train ID: ");

        List<MenuOption> options = new ArrayList<>();
        for (TrainStatus status : TrainStatus.values()) {
            options.add(new MenuOption(status.name(), status.name()));
        }

        String selected = menuRenderer.showMenu("trainStatus", "SELECT TRAIN STATUS", options);
        if (selected == null) return;

        boolean updated = trainService.updateTrainStatus(trainId, TrainStatus.valueOf(selected));

        inputRenderer.printMsg(updated ? "Train status updated successfully." : "Train not found.");
    }

    private TrainType selectTrainType() throws IOException {
        List<MenuOption> options = new ArrayList<>();

        for (TrainType type : TrainType.values()) {
            options.add(new MenuOption(type.name(), type.name()));
        }

        String selected = menuRenderer.showMenu("trainType", "SELECT TRAIN TYPE", options);
        return selected == null ? null : TrainType.valueOf(selected);
    }

    private Long readPositiveLong(String message) {
        while (true) {
            try {
                long value = Long.parseLong(inputRenderer.readRequiredText(message));
                if (value <= 0) {
                    inputRenderer.printMsg("Value must be greater than zero.");
                    continue;
                }
                return value;
            }
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Invalid input. Enter a valid number.");
            }
        }
    }

    private String readTrainNumber(String message) {
        while (true) {
            String trainNumber = inputRenderer.readRequiredText(message).trim();
            if (trainNumber.matches("\\d{5}")) return trainNumber;
            inputRenderer.printMsg("Invalid train number. Enter exactly 5 digits.");
        }
    }
}
