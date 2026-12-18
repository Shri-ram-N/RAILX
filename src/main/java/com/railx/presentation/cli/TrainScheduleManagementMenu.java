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
import com.railx.util.DateFormats;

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
            Long trainId = selectActiveTrain();
            if (trainId == null) return;

            Long sourceStationId = selectActiveStation("Enter Source Station ID: ");
            if (sourceStationId == null) return;

            Long destinationStationId;

            while (true) {
                destinationStationId = selectActiveStation("Enter Destination Station ID: ");
                if (destinationStationId == null) return;
                if (destinationStationId.equals(sourceStationId)) {
                    inputRenderer.printMsg("Destination cannot be the same as source station.");
                    continue;
                }
                break;
            }

            LocalDate journeyDate = readJourneyDate();
            LocalDateTime departureDatetime = readDepartureDateTime(journeyDate);
            LocalDateTime arrivalDatetime = readArrivalDateTime(departureDatetime);

            TrainRun trainRun = new TrainRun(null, trainId, journeyDate, arrivalDatetime, departureDatetime,TrainRunStatus.SCHEDULED, sourceStationId, destinationStationId);

            Long trainRunId = trainRunService.createTrainRun(trainRun);

            inputRenderer.printMsg("Train run created successfully. Train Run ID: " + trainRunId);
            inputRenderer.printMsg("Now configure the route stops for this train run.");

            configureRouteStops(trainRunId, trainRun);
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to create train run: " + e.getMessage());
        }
    }

    private void configureRouteStops(Long trainRunId, TrainRun trainRun) {
        try {
            viewStations();
            int stopCount;

            while (true) {
                stopCount = readPositiveInt("Enter Total Number of Route Stops (minimum 2): ");
                if (stopCount >= 2) break;
                inputRenderer.printMsg("A route must contain at least a source and destination station.");
            }

            List<TrainStop> stops = new ArrayList<>();

            inputRenderer.printMsg("Configuring source station as the first stop.");

            LocalTime sourceDeparture = readOptionalTime("Enter Source Departure Time (HH:mm): ");

            stops.add(new TrainStop(null, trainRunId, trainRun.getSourceStationId(),1, null, sourceDeparture, 0));

            List<Long> selectedStationIds = new ArrayList<>();
            selectedStationIds.add(trainRun.getSourceStationId());
            selectedStationIds.add(trainRun.getDestinationStationId());

            for (int i=2;i<stopCount;i++) {
                inputRenderer.printMsg("Enter details for Stop " + i);
                Long stationId;
                while (true) {
                    stationId = selectActiveStation("Enter Station ID: ");
                    if (stationId == null) return;
                    if (selectedStationIds.contains(stationId)) {
                        inputRenderer.printMsg("This station is already included in the route.");
                        continue;
                    }
                    break;
                }
                selectedStationIds.add(stationId);
                LocalTime arrivalTime = readOptionalTime("Enter Arrival Time (HH:mm): ");
                LocalTime departureTime = readOptionalTime("Enter Departure Time (HH:mm): ");
                int dayOffset = readNonNegativeInt("Enter Day Offset: ");

                stops.add(new TrainStop(null, trainRunId, stationId, i,arrivalTime, departureTime, dayOffset));
            }

            inputRenderer.printMsg("Configuring destination station as the final stop.");

            LocalTime destinationArrival = readOptionalTime("Enter Destination Arrival Time (HH:mm): ");
            int destinationDayOffset = readNonNegativeInt("Enter Destination Day Offset: ");

            stops.add(new TrainStop(null, trainRunId, trainRun.getDestinationStationId(),stopCount, destinationArrival, null, destinationDayOffset));

            trainRunService.addRouteStops(trainRunId, stops);

            inputRenderer.printMsg("Route stops configured successfully.");
            inputRenderer.printMsg("Train run is now configured with its complete route.");
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Route configuration failed: " + e.getMessage());
            inputRenderer.printMsg("You can configure the route later using Add Route Stops.");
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
                inputRenderer.printMsg("Journey Date       : " + run.getJourneyDate().format(DateFormats.DATE));
                inputRenderer.printMsg("Departure          : " + run.getDepartureDatetime().format(DateFormats.DATE_TIME));
                inputRenderer.printMsg("Arrival            : " + run.getArrivalDatetime().format(DateFormats.DATE_TIME));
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

            LocalDate journeyDate = readDate("Enter New Journey Date (DD-MM-YYYY): ");
            LocalDateTime departureDatetime = readDateTime("Enter New Departure DateTime (DD-MM-YYYY HH:mm): ");
            LocalDateTime arrivalDatetime = readDateTime("Enter New Arrival DateTime (DD-MM-YYYY HH:mm): ");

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

            configureRouteStops(trainRunId, trainRun);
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

    private Long selectActiveTrain() {
        viewTrains();

        while (true) {
            Long trainId = readPositiveLong("Enter Train ID: ");
            try {
                Train train = trainService.getTrainById(trainId);

                if (train.getStatus() != TrainStatus.ACTIVE) {
                    inputRenderer.printMsg("This train is inactive. Select an active train.");
                    continue;
                }
                return trainId;
            }
            catch (IllegalArgumentException e) {
                inputRenderer.printMsg("Train not found. Enter a valid Train ID.");
            }
        }
    }

    private LocalDate readJourneyDate() {
        while (true) {
            try {
                LocalDate date = LocalDate.parse(
                        inputRenderer.readRequiredText("Enter Journey Date (DD-MM-YYYY): "),
                        DateFormats.DATE);

                if (date.isBefore(LocalDate.now())) {
                    inputRenderer.printMsg("Journey date cannot be in the past.");
                    continue;
                }

                return date;
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use DD-MM-YYYY.");
            }
        }
    }

    private LocalDateTime readDepartureDateTime(LocalDate journeyDate) {
        while (true) {
            LocalDateTime departure = readDateTime("Enter Departure DateTime (DD-MM-YYYY HH:mm): ");

            if (!departure.toLocalDate().equals(journeyDate)) {
                inputRenderer.printMsg("Departure date must match the journey date.");
                continue;
            }

            if (!departure.isAfter(LocalDateTime.now())) {
                inputRenderer.printMsg("Departure time must be in the future.");
                continue;
            }

            return departure;
        }
    }

    private LocalDateTime readArrivalDateTime(LocalDateTime departureDatetime) {
        while (true) {
            LocalDateTime arrival = readDateTime("Enter Arrival DateTime (DD-MM-YYYY HH:mm): ");

            if (!arrival.isAfter(departureDatetime)) {
                inputRenderer.printMsg("Arrival must be after departure.");
                continue;
            }

            return arrival;
        }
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
                inputRenderer.printMsg("Station not found. Enter a valid Station ID.");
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
                return LocalDate.parse(inputRenderer.readRequiredText(message), DateFormats.DATE);
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use DD-MM-YYYY.");
            }
        }
    }

    private LocalDateTime readDateTime(String message) {
        while (true) {
            try {
                return LocalDateTime.parse(inputRenderer.readRequiredText(message),DateFormats.DATE_TIME);
            }
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date and time. Use DD-MM-YYYY HH:mm.");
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
