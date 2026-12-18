package com.railx.presentation.cli;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.railx.model.Berth;
import com.railx.model.Coach;
import com.railx.model.Train;
import com.railx.model.enums.BerthType;
import com.railx.model.enums.TrainStatus;
import com.railx.model.enums.TravelClass;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.coach.CoachBerthManagementService;
import com.railx.service.train.TrainService;

public class CoachBerthManagementMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final CoachBerthManagementService coachBerthManagementService;
    private final TrainService trainService;

    public CoachBerthManagementMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, CoachBerthManagementService coachBerthManagementService, TrainService trainService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.coachBerthManagementService = coachBerthManagementService;
        this.trainService = trainService;
    }

    public void show() throws IOException {
        boolean running = true;

        List<MenuOption> options = List.of(
                new MenuOption("addCoach", "Add Coach to Train"),
                new MenuOption("addBerths", "Add Berths to Coach"),
                new MenuOption("rac", "Update RAC Configuration"),
                new MenuOption("back", "Back")
        );

        while (running) {
            String selected = menuRenderer.showMenu("coachBerthMenu", "COACH & BERTH MANAGEMENT", options);

            if (selected == null) break;

            switch (selected) {
                case "addCoach" -> addCoach();
                case "addBerths" -> addBerths();
                case "rac" -> updateRacConfiguration();
                case "back" -> running = false;
                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }

    private void addCoach() throws IOException{
        try {
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("ADD COACH"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            Long trainId = selectTrain();
            if (trainId == null) {
                inputRenderer.printMsg("No train selected.");
                return;
            }

            displayExistingCoaches(trainId);
            String coachNumber = inputRenderer.readRequiredText("Enter Coach Number: ").trim().toUpperCase();

            List<MenuOption> classOptions = List.of(
                new MenuOption("SL", "Sleeper (SL)"),
                new MenuOption("THREE_AC", "AC 3 Tier"),
                new MenuOption("TWO_AC", "AC 2 Tier"),
                new MenuOption("FIRST_AC", "First AC"),
                new MenuOption("SECOND_SITTING", "Second Sitting")
        );

            String selectedClass = menuRenderer.showMenu("travelClass", "SELECT TRAVEL CLASS", classOptions);
            TravelClass travelClass = TravelClass.valueOf(selectedClass);

            Coach coach = new Coach(null, trainId, coachNumber, travelClass);

            Long coachId = coachBerthManagementService.addCoach(coach);

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("Coach added successfully.");
            inputRenderer.printMsg("Coach ID: " + coachId);
            inputRenderer.printMsg(CLIDesign.BOTTOM);
        }
        catch (IllegalArgumentException e) {
            inputRenderer.printMsg("Invalid input: " + e.getMessage());
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Failed to add coach: " + e.getMessage());
        }
    }

    private void displayExistingCoaches(Long trainId) {
        List<Coach> coaches = coachBerthManagementService.getCoachesByTrainId(trainId);

        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg("EXISTING COACHES");
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        if (coaches.isEmpty()) {
            inputRenderer.printMsg("No coaches found for this train.");
            return;
        }

        inputRenderer.printMsg(String.format("%-8s %-18s %-20s", "ID", "COACH NUMBER", "CLASS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        for (Coach coach : coaches) {
            inputRenderer.printMsg(String.format("%-8d %-18s %-20s", coach.getId(), coach.getCoachNumber(), coach.getClassType()));
        }

        inputRenderer.printMsg(CLIDesign.DIVIDER);
    }

    private void addBerths() {
        try {
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("ADD BERTHS"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            Long coachId = readPositiveLong("Enter Coach ID: ");
            int berthCount = readPositiveInt("Enter number of berths: ");

            if (berthCount > 100) throw new IllegalArgumentException("Maximum 100 berths can be added at once.");

            List<Berth> berths = new ArrayList<>();

            inputRenderer.printMsg("Available Berth Types: " + List.of(BerthType.values()));

            for (int i=1;i<=berthCount;i++) {
                inputRenderer.printMsg("");
                inputRenderer.printMsg("BERTH " + i);
                int berthNumber = readPositiveInt("Enter Berth Number: ");

                BerthType berthType = BerthType.valueOf(inputRenderer.readRequiredText("Enter Berth Type: ").trim().toUpperCase());
                berths.add(new Berth(null, coachId, berthNumber, berthType, false, 0));
            }

            int insertedCount = coachBerthManagementService.addBerths(coachId, berths);

            inputRenderer.printMsg("");
            inputRenderer.printMsg(insertedCount+" berths added successfully.");
            inputRenderer.printMsg(CLIDesign.BOTTOM);
        }
        catch (IllegalArgumentException e) {
            inputRenderer.printMsg("Invalid input: " + e.getMessage());
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Failed to add berths: " + e.getMessage());
        }
    }

    private void updateRacConfiguration() throws IOException{
        try {
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("UPDATE RAC CONFIGURATION"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            Long berthId = readPositiveLong("Enter Berth ID: ");
            List<MenuOption> options = List.of(
                    new MenuOption("yes", "Yes"),
                    new MenuOption("no", "No")
            );

            String selected = menuRenderer.showMenu("racEligibility", "ENABLE RAC ELIGIBILITY", options);
            boolean racEligible = selected.equals("yes");
            int racCapacity = 0;
            if (racEligible) racCapacity = readPositiveInt("Enter RAC Capacity: ");
            boolean updated = coachBerthManagementService.updateRacConfiguration(berthId, racEligible, racCapacity);
            if (updated) {
                inputRenderer.printMsg("RAC configuration updated successfully.");
                inputRenderer.printMsg("RAC Eligible: "+racEligible);
                inputRenderer.printMsg("RAC Capacity: "+racCapacity);
            }
            inputRenderer.printMsg(CLIDesign.BOTTOM);
        }
        catch (IllegalArgumentException e) {
            inputRenderer.printMsg("Invalid input: " + e.getMessage());
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Failed to update RAC configuration: " + e.getMessage());
        }
    }

    private Long readPositiveLong(String message) {
        while (true) {
            try {
                long value = Long.parseLong(inputRenderer.readRequiredText(message));
                if (value <= 0) {
                    inputRenderer.printMsg("Value must be greater than zero. Try again.");
                    continue;
                }
                return value;
            }
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Invalid input. Please enter a valid number.");
            }
        }
    }

    private int readPositiveInt(String message) {
        while (true) {
            try {
                int value = Integer.parseInt(inputRenderer.readRequiredText(message));
                if (value <= 0) {
                    inputRenderer.printMsg("Value must be greater than zero. Try again.");
                    continue;
                }
                return value;
            }
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Invalid input. Please enter a valid number.");
            }
        }
    }

    private Long selectTrain() {
        List<Train> trains = trainService.getAllTrains();

        if (trains.isEmpty()) {
            inputRenderer.printMsg("No trains found.");
            return null;
        }

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("AVAILABLE TRAINS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg(String.format("%-6s %-15s %-30s %-15s", "ID", "NUMBER", "TRAIN NAME", "STATUS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        for (Train train : trains) {
            inputRenderer.printMsg(String.format("%-6d %-15s %-30s %-15s", train.getId(), train.getTrainNumber(), train.getTrainName(), train.getStatus()));
        }

        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg(CLIDesign.BOTTOM);

        while (true) {
            Long trainId = readPositiveLong("Select Train ID: ");

            for (Train train : trains) {
                if (train.getId().equals(trainId)) {
                    if (train.getStatus() != TrainStatus.ACTIVE) {
                        inputRenderer.printMsg("Selected train is inactive. Please select an active train.");
                        break;
                    }
                    return trainId;
                }
            }

            inputRenderer.printMsg("Invalid Train ID. Please try again.");
        }
    }
}
