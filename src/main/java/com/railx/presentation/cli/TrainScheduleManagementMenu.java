package com.railx.presentation.cli;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.railx.model.Station;
import com.railx.model.Train;
import com.railx.model.TrainRun;
import com.railx.model.TrainStop;
import com.railx.model.enums.StationStatus;
import com.railx.model.enums.TrainRunStatus;
import com.railx.model.enums.TrainStatus;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.station.StationService;
import com.railx.service.train.TrainRunService;
import com.railx.service.train.TrainService;

public class TrainScheduleManagementMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final TrainRunService trainRunService;
    private final TrainService trainService;
    private final StationService stationService;

    public TrainScheduleManagementMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer,TrainRunService trainRunService, TrainService trainService, StationService stationService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.trainRunService = trainRunService;
        this.trainService = trainService;
        this.stationService = stationService;
    }

    public void show() throws IOException {
        boolean running = true;

        List<MenuOption> options = List.of(
                new MenuOption("create", "Create Train Run"),
                new MenuOption("view", "View Train Runs"),
                new MenuOption("update", "Update Train Run"),
                new MenuOption("stops", "Add Route Stops"),
                new MenuOption("cancel", "Cancel Train Run"),
                new MenuOption("back", "Back"));

        while (running) {
            String selected = menuRenderer.showMenu("trainScheduleMenu", "TRAIN SCHEDULE MANAGEMENT", options);

            if (selected == null) break;

            switch (selected) {
                case "create" -> createTrainRun();
                case "view" -> viewTrainRuns();
                case "update" -> updateTrainRun();
                case "stops" -> addRouteStops();
                case "cancel" -> cancelTrainRun();
                case "back" -> running = false;
                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }

    private void createTrainRun() {
        try {
            viewTrains();

            Long trainId = readPositiveLong("Enter Train ID: ");
            Train train = trainService.getTrainById(trainId);

            if (train.getStatus() != TrainStatus.ACTIVE) {
                inputRenderer.printMsg("Cannot schedule an inactive train.");
                return;
            }

            viewStations();

            Long sourceStationId = selectActiveStation("Enter Source Station ID: ");
            Long destinationStationId = selectActiveStation("Enter Destination Station ID: ");

            if (sourceStationId.equals(destinationStationId)) {
                inputRenderer.printMsg("Source and destination stations cannot be the same.");
                return;
            }

            LocalDate journeyDate = readDate("Enter Journey Date (yyyy-MM-dd): ");
            LocalDateTime departureDatetime = readDateTime("Enter Departure DateTime (yyyy-MM-dd HH:mm): ");
            LocalDateTime arrivalDatetime = readDateTime("Enter Arrival DateTime (yyyy-MM-dd HH:mm): ");

            TrainRun trainRun = new TrainRun(null,trainId,journeyDate,arrivalDatetime,departureDatetime,TrainRunStatus.SCHEDULED,sourceStationId,destinationStationId);

            trainRunService.createTrainRun(trainRun);
            inputRenderer.printMsg("Train run created successfully.");
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg(e.getMessage());
        }
    }

    private void viewTrainRuns() {
        try {
            List<TrainRun> trainRuns = trainRunService.getAllTrainRuns();

            if (trainRuns.isEmpty()) {
                inputRenderer.printMsg("No train runs found.");
                return;
            }

            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("TRAIN RUNS"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            for (TrainRun run : trainRuns) {
                inputRenderer.printMsg("Train Run ID       : " + run.getTrainRunId());
                inputRenderer.printMsg("Train ID           : " + run.getTrainId());
                inputRenderer.printMsg("Journey Date       : " + run.getJourneyDate());
                inputRenderer.printMsg("Departure          : " + run.getDepartureDatetime());
                inputRenderer.printMsg("Arrival            : " + run.getArrivalDatetime());
                inputRenderer.printMsg("Source Station ID  : " + run.getSourceStationId());
                inputRenderer.printMsg("Destination ID     : " + run.getDestinationStationId());
                inputRenderer.printMsg("Status             : " + run.getStatus());
                inputRenderer.printMsg(CLIDesign.DIVIDER);
            }

            inputRenderer.printMsg(CLIDesign.BOTTOM);
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg(e.getMessage());
        }
    }

    private void updateTrainRun() {
        try {
            viewTrainRuns();

            Long trainRunId = readPositiveLong("Enter Train Run ID: ");
            TrainRun trainRun = findTrainRun(trainRunId);

            if (trainRun == null) {
                inputRenderer.printMsg("Train run not found.");
                return;
            }

            if (trainRun.getStatus() != TrainRunStatus.SCHEDULED) {
                inputRenderer.printMsg("Only scheduled train runs can be updated.");
                return;
            }

            inputRenderer.printMsg("Source and destination stations cannot be changed here.");
            inputRenderer.printMsg("Only the journey date and schedule times can be updated.");

            LocalDate journeyDate = readDate("Enter New Journey Date (yyyy-MM-dd): ");
            LocalDateTime departureDatetime = readDateTime("Enter New Departure DateTime (yyyy-MM-dd HH:mm): ");
            LocalDateTime arrivalDatetime = readDateTime("Enter New Arrival DateTime (yyyy-MM-dd HH:mm): ");

            trainRun.setJourneyDate(journeyDate);
            trainRun.setDepartureDatetime(departureDatetime);
            trainRun.setArrivalDatetime(arrivalDatetime);

            if (trainRunService.updateTrainRun(trainRun)) inputRenderer.printMsg("Train run updated successfully.");
            else inputRenderer.printMsg("Train run was not updated.");
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg(e.getMessage());
        }
    }

    private void addRouteStops() {
        try {
            viewTrainRuns();
            Long trainRunId = readPositiveLong("Enter Train Run ID: ");
            TrainRun trainRun = findTrainRun(trainRunId);

            if (trainRun == null) {
                inputRenderer.printMsg("Train run not found.");
                return;
            }

            if (trainRun.getStatus() != TrainRunStatus.SCHEDULED) {
                inputRenderer.printMsg("Route stops can only be added to scheduled train runs.");
                return;
            }

            viewStations();

            int stopCount = readPositiveInt("Enter Total Number of Route Stops: ");
            List<TrainStop> stops = new ArrayList<>();

            for (int i=1;i<=stopCount;i++) {
                inputRenderer.printMsg("Enter details for Stop " + i);

                Long stationId = selectActiveStation("Enter Station ID: ");
                if (stationId == null) {
                    return;
                }

                LocalTime arrivalTime = readOptionalTime("Enter Arrival Time (HH:mm), leave blank if unavailable: ");
                LocalTime departureTime = readOptionalTime("Enter Departure Time (HH:mm), leave blank if unavailable: ");
                int dayOffset = readNonNegativeInt("Enter Day Offset: ");

                TrainStop stop = new TrainStop(null,trainRunId,stationId,i,arrivalTime,departureTime,dayOffset);
                stops.add(stop);
            }

            trainRunService.addRouteStops(trainRunId, stops);
            inputRenderer.printMsg("Route stops added successfully.");
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg(e.getMessage());
        }
    }

    private void cancelTrainRun() {
        try {
            viewTrainRuns();

            Long trainRunId = readPositiveLong("Enter Train Run ID: ");
            TrainRun trainRun = findTrainRun(trainRunId);

            if (trainRun == null) {
                inputRenderer.printMsg("Train run not found.");
                return;
            }

            if (trainRun.getStatus() == TrainRunStatus.CANCELLED) {
                inputRenderer.printMsg("This train run is already cancelled.");
                return;
            }

            if (!confirm("Are you sure you want to cancel this train run?")) {
                inputRenderer.printMsg("Cancellation aborted.");
                return;
            }

            trainRunService.cancelTrainRun(trainRunId);
            inputRenderer.printMsg("Train run cancelled successfully.");
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg(e.getMessage());
        }
        catch (IOException e) {
            inputRenderer.printMsg("Unable to read confirmation.");
        }
    }

    private void viewTrains() {
        List<Train> trains = trainService.getAllTrains();

        if (trains.isEmpty()) {
            inputRenderer.printMsg("No trains found.");
            return;
        }

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("TRAINS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        for (Train train : trains) {
            inputRenderer.printMsg("Train ID     : " + train.getId());
            inputRenderer.printMsg("Train Number : " + train.getTrainNumber());
            inputRenderer.printMsg("Train Name   : " + train.getTrainName());
            inputRenderer.printMsg("Train Type   : " + train.getTrainType());
            inputRenderer.printMsg("Status       : " + train.getStatus());
            inputRenderer.printMsg(CLIDesign.DIVIDER);
        }

        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void viewStations() {
        List<Station> stations = stationService.getAllStations();

        if (stations.isEmpty()) {
            inputRenderer.printMsg("No stations found.");
            return;
        }

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("STATIONS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        for (Station station : stations) {
            inputRenderer.printMsg("Station ID   : " + station.getStationId());
            inputRenderer.printMsg("Station Code : " + station.getStationCode());
            inputRenderer.printMsg("Station Name : " + station.getStationName());
            inputRenderer.printMsg("City         : " + station.getCity());
            inputRenderer.printMsg("Status       : " + station.getStatus());
            inputRenderer.printMsg(CLIDesign.DIVIDER);
        }

        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private Long selectActiveStation(String message) {
        while (true) {
            Long stationId = readPositiveLong(message);
            Station station = stationService.getStationById(stationId);

            if (station == null) {
                inputRenderer.printMsg("Station not found. Try again.");
                continue;
            }

            if (station.getStatus() != StationStatus.ACTIVE) {
                inputRenderer.printMsg("Station is inactive. Select an active station.");
                continue;
            }

            return stationId;
        }
    }

    private TrainRun findTrainRun(Long trainRunId) {
        List<TrainRun> trainRuns = trainRunService.getAllTrainRuns();

        for (TrainRun trainRun : trainRuns) {
            if (trainRun.getTrainRunId().equals(trainRunId)) {
                return trainRun;
            }
        }

        return null;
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

    private int readNonNegativeInt(String message) {
        while (true) {
            try {
                int value = Integer.parseInt(inputRenderer.readRequiredText(message));
                if (value < 0) {
                    inputRenderer.printMsg("Value cannot be negative. Try again.");
                    continue;
                }
                return value;
            }
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Invalid input. Please enter a valid number.");
            }
        }
    }

    private LocalDate readDate(String message) {
        while (true) {
            try {
                return LocalDate.parse(inputRenderer.readRequiredText(message));
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use yyyy-MM-dd.");
            }
        }
    }

    private LocalDateTime readDateTime(String message) {
        while (true) {
            try {
                return LocalDateTime.parse(inputRenderer.readRequiredText(message).replace(" ", "T"));
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date and time. Use yyyy-MM-dd HH:mm.");
            }
        }
    }

    private LocalTime readOptionalTime(String message) {
        while (true) {
            String value = inputRenderer.readRequiredText(message);
            if (value.isBlank()) return null;
            try {
                return LocalTime.parse(value);
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid time. Use HH:mm.");
            }
        }
    }

    private boolean confirm(String message) throws IOException {
        String selected = menuRenderer.showMenu("confirmation", message, List.of(new MenuOption("yes", "Yes"),new MenuOption("no", "No")));
        return "yes".equals(selected);
    }
}
