package com.railx.presentation.cli;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.railx.model.Station;
import com.railx.model.enums.StationStatus;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.station.StationService;

public class StationManagementMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final StationService stationService;

    public StationManagementMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, StationService stationService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.stationService = stationService;
    }

    public void show() throws IOException {
        List<MenuOption> options = List.of(
                new MenuOption("create", "Create Station"),
                new MenuOption("view", "View All Stations"),
                new MenuOption("update", "Update Station"),
                new MenuOption("back", "Back")
        );

        boolean running = true;

        while (running) {
            String selected = menuRenderer.showMenu("stationManagement", "STATION MANAGEMENT", options);

            if (selected == null || selected.equals("back")) break;

            try {
                switch (selected) {
                    case "create" -> createStation();
                    case "view" -> viewStations();
                    case "update" -> updateStation();
                    default -> inputRenderer.printMsg("Invalid selection.");
                }
            }
            catch (RuntimeException e) {
                inputRenderer.printMsg("Error: " + e.getMessage());
            }
        }
    }

    private void createStation() {
        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("CREATE STATION"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        String code = inputRenderer.readRequiredText("Enter Station Code: ").trim().toUpperCase();
        String name = inputRenderer.readRequiredText("Enter Station Name: ").trim();
        String city = inputRenderer.readRequiredText("Enter City: ").trim();

        Station station = new Station();
        station.setStationCode(code);
        station.setStationName(name);
        station.setCity(city);
        station.setStatus(StationStatus.ACTIVE);

        Long stationId = stationService.createStation(station);

        inputRenderer.printMsg("Station created successfully. Station ID: " + stationId);
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void viewStations() {
        List<Station> stations = stationService.getAllStations();

        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading("ALL STATIONS"));
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        if (stations.isEmpty()) inputRenderer.printMsg("No stations found.");
        else {
            for (Station station : stations) {
                inputRenderer.printMsg("ID: " + station.getStationId()+ " | Code: " + station.getStationCode()+ " | Name: " + station.getStationName()+ " | City: " + station.getCity()+ " | Status: " + station.getStatus()
                );
            }
        }

        inputRenderer.printMsg(CLIDesign.DIVIDER);
        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }
  
    private void updateStation() throws IOException {
        viewStations();

        Long stationId = readPositiveLong("Enter Station ID: ");
        Station station = stationService.getStationById(stationId);

        if (station == null) {
            inputRenderer.printMsg("Station not found. Please enter a valid Station ID.");
            return;
        }

        inputRenderer.printMsg("Updating Station: " + station.getStationName());

        String code = inputRenderer.readRequiredText("Enter New Station Code: ").trim().toUpperCase();
        String name = inputRenderer.readRequiredText("Enter New Station Name: ").trim();
        String city = inputRenderer.readRequiredText("Enter New City: ").trim();

        List<MenuOption> options = new ArrayList<>();
        for (StationStatus status : StationStatus.values()) {
            options.add(new MenuOption(status.name(), status.name()));
        }

        String selected = menuRenderer.showMenu("stationStatus", "SELECT STATION STATUS", options);
        if (selected == null) return;

        station.setStationCode(code);
        station.setStationName(name);
        station.setCity(city);
        station.setStatus(StationStatus.valueOf(selected));

        if (stationService.updateStation(station)) inputRenderer.printMsg("Station updated successfully.");
        else inputRenderer.printMsg("Station update failed.");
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
}
