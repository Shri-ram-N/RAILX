package com.railx.presentation.cli;

import java.io.IOException;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.railx.dto.BookingPassengerResponseDTO;
import com.railx.dto.BookingRequestDTO;
import com.railx.dto.BookingResponseDTO;
import com.railx.dto.ConnectingJourneyDTO;
import com.railx.dto.PassengerDTO;
import com.railx.dto.TrainRouteStopDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.Booking;
import com.railx.model.PassengerProfile;
import com.railx.model.Payment;
import com.railx.model.Station;
import com.railx.model.enums.BookingPassengerStatus;
import com.railx.model.enums.BookingStatus;
import com.railx.model.enums.Gender;
import com.railx.model.enums.PaymentMethod;
import com.railx.model.enums.PaymentStatus;
import com.railx.model.enums.TravelClass;
import com.railx.presentation.cli.MenuRenderer.MenuOption;
import com.railx.service.auth.AuthService;
import com.railx.service.booking.BookingService;
import com.railx.service.cancellation.CancellationService;
import com.railx.service.passenger.PassengerProfileService;
import com.railx.service.payment.PaymentService;
import com.railx.service.station.StationService;
import com.railx.service.train.ConnectingJourneyService;
import com.railx.service.train.TrainService;
import com.railx.util.DashboardUtils;
import com.railx.util.DateFormats;

public class PassengerMenu {
    private final MenuRenderer menuRenderer;
    private final InputRenderer inputRenderer;
    private final AuthService authService;
    private final TrainService trainService;
    private final StationService stationService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final PassengerProfileService passengerProfileService;
    private final CancellationService cancellationService;
    private final ConnectingJourneyService connectingJourneyService;

    public PassengerMenu(MenuRenderer menuRenderer, InputRenderer inputRenderer, AuthService authService, TrainService trainService, StationService stationService, BookingService bookingService, PaymentService paymentService, PassengerProfileService passengerProfileService,CancellationService cancellationService, ConnectingJourneyService connectingJourneyService) {
        this.menuRenderer = menuRenderer;
        this.inputRenderer = inputRenderer;
        this.authService = authService;
        this.trainService = trainService;
        this.stationService = stationService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.passengerProfileService = passengerProfileService;
        this.cancellationService = cancellationService;
        this.connectingJourneyService = connectingJourneyService;
    }

    public void show() throws IOException {
        boolean running = true;

        List<MenuOption> options = List.of(
                new MenuOption("search", "Search Trains"),
                new MenuOption("book", "Book Ticket"),
                new MenuOption("profiles", "Passenger Profiles"),
                new MenuOption("bookings", "My Bookings"),
                new MenuOption("pnr", "Search Booking by PNR"),
                new MenuOption("cancel", "Cancel Booking"),
                new MenuOption("logout", "Logout")
        );

        while (running) {
            displayPassengerDashboard();
            String selected = menuRenderer.showMenu("passengerMenu", "PASSENGER DASHBOARD", options);

            if (selected == null) break;

            switch (selected) {
                case "search" -> searchTrains();
                case "book" -> bookTicket();
                case "profiles" -> managePassengerProfiles();
                case "bookings" -> showMyBookings();
                case "pnr" -> searchBookingByPnr();
                case "cancel" -> showMyBookings();
                case "logout" -> {
                    authService.logout();
                    inputRenderer.printMsg("Logged out successfully.");
                    running = false;
                }
                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }

    private void searchTrains() {
        try {
            inputRenderer.startNewLine();
            printHeader("RAILX | SEARCH TRAINS");

            List<Station> stations = stationService.getAllStations();

            if (stations.isEmpty()) {
                inputRenderer.printMsg("No stations are available.");
                return;
            }

            inputRenderer.printMsg("SELECT SOURCE STATION");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            Station sourceStation = selectStation(stations);

            if (sourceStation == null) return;

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("SELECT DESTINATION STATION");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            Station destinationStation = selectStation(stations);

            if (destinationStation == null) return;

            if (sourceStation.getStationId().equals(destinationStation.getStationId())) {
                inputRenderer.printMsg("Source and destination cannot be the same.");
                return;
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            LocalDate journeyDate = readJourneyDate();

            TrainSearchRequestDTO request = new TrainSearchRequestDTO(sourceStation.getStationCode(), destinationStation.getStationCode(), journeyDate, null);

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("Searching trains...");

            List<TrainSearchResponseDTO> trains = trainService.searchTrains(request);

            if (!trains.isEmpty()) {
                displaySearchResults(trains);
                viewTrainRoute(trains);
                return;
            }

            inputRenderer.printMsg("No direct trains found.");
            inputRenderer.printMsg("Searching connecting journeys...");

            List<ConnectingJourneyDTO> connectingJourneys = connectingJourneyService.findConnectingJourneys(request);

            if (connectingJourneys.isEmpty()) {
                inputRenderer.printMsg("No direct or connecting journeys found.");
                return;
            }

            displayConnectingJourneys(connectingJourneys);

        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Train search failed: " + e.getMessage());
        }
    }

    private Station selectStation(List<Station> stations) {
        for (int i=0;i<stations.size();i++) {
            Station station = stations.get(i);
            inputRenderer.printMsg((i + 1) + ". " + station.getStationName() + " (" + station.getStationCode() + ") - " + station.getCity());
        }

        while (true) {
            String choice = inputRenderer.readRequiredText("Enter station number");

            try {
                int idx = Integer.parseInt(choice);
                if (idx >= 1 && idx <= stations.size()) {
                    return stations.get(idx - 1);
                }
                inputRenderer.printMsg("Invalid station number. Try again.");

            }
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Please enter a valid number.");
            }
        }
    }

    private LocalDate readJourneyDate() {
        while (true) {
            String value = inputRenderer.readRequiredText("Journey date (DD-MM-YYYY)");

            try {
                LocalDate date = LocalDate.parse(value, DateFormats.DATE);
                if (date.isBefore(LocalDate.now())) {
                    inputRenderer.printMsg("Journey date cannot be in the past.");
                    continue;
                }
                return date;

            } 
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use DD-MM-YYYY format.");
            }
        }
    }

    private void displaySearchResults(List<TrainSearchResponseDTO> trains) {
        inputRenderer.startNewLine();
        printHeader("RAILX | AVAILABLE TRAINS");

        for (int i=0;i<trains.size();i++) {
            TrainSearchResponseDTO train = trains.get(i);
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg((i + 1) + ". " + train.getTrainNumber() + " - " + train.getTrainName());
            inputRenderer.printMsg("Route      : " + train.getSourceStationName() + " (" + train.getSourceStationCode() + ") -> " + train.getDestinationStationName() + " (" + train.getDestinationStationCode() + ")");
            inputRenderer.printMsg("Departure  : " + formatDateTime(train.getDepartureDatetime()));
            inputRenderer.printMsg("Arrival    : " + formatDateTime(train.getArrivalDatetime()));
        }

        inputRenderer.printMsg(CLIDesign.BOTTOM);
    }

    private void viewTrainRoute(List<TrainSearchResponseDTO> trains) {
        inputRenderer.printMsg(CLIDesign.DIVIDER);
        String choice = inputRenderer.readText("Enter train option number to view full route (Enter to skip)").trim();

        if (choice.isEmpty()) return;

        try {
            int option = Integer.parseInt(choice);

            if (option < 1 || option > trains.size()) {
                inputRenderer.printMsg("Invalid train option.");
                return;
            }

            TrainSearchResponseDTO selectedTrain = trains.get(option - 1);
            List<TrainRouteStopDTO> route = trainService.getTrainRoute(selectedTrain.getTrainRunId());

            if (route.isEmpty()) {
                inputRenderer.printMsg("No route information available.");
                return;
            }

            inputRenderer.startNewLine();
            printHeader("RAILX | TRAIN ROUTE");
            inputRenderer.printMsg(selectedTrain.getTrainNumber() + " - " + selectedTrain.getTrainName());
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            for (TrainRouteStopDTO stop : route) {
                inputRenderer.printMsg(stop.getStopSequence() + ". " + stop.getStationName() + " (" + stop.getStationCode() + ") | Day: " + (stop.getDayOffset() + 1));
            }

            inputRenderer.printMsg(CLIDesign.BOTTOM);

        } 
        catch (NumberFormatException e) {
            inputRenderer.printMsg("Please enter a valid train option number.");
        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to retrieve train route: " + e.getMessage());
        }
    }

    private void searchBookingByPnr() throws IOException {
        try {
            inputRenderer.startNewLine();
            printHeader("RAILX | SEARCH BOOKING BY PNR");

            String pnr = inputRenderer.readRequiredText("Enter PNR").trim().toUpperCase();

            Booking booking = bookingService.getBookingByPnr(pnr);

            if (booking == null) {
                inputRenderer.printMsg("No booking found for the provided PNR.");
                return;
            }

            inputRenderer.printMsg("Booking found successfully.");
            viewBookingDetails(booking);
        }
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to search booking: " + e.getMessage());
        }
    }

    private void bookTicket() throws IOException {
        try {
            inputRenderer.startNewLine();
            printHeader("RAILX | BOOK TICKET");

            List<Station> stations = stationService.getAllStations();

            if (stations.isEmpty()) {
                inputRenderer.printMsg("No stations are available.");
                return;
            }

            inputRenderer.printMsg("SELECT SOURCE STATION");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            Station sourceStation = selectStation(stations);

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("SELECT DESTINATION STATION");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            Station destinationStation = selectStation(stations);

            if (sourceStation.getStationId().equals(destinationStation.getStationId())) {
                inputRenderer.printMsg("Source and destination cannot be the same.");
                return;
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            LocalDate journeyDate = readJourneyDate();

            TrainSearchRequestDTO request = new TrainSearchRequestDTO(sourceStation.getStationCode(), destinationStation.getStationCode(), journeyDate, null);

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("Searching available trains...");

            List<TrainSearchResponseDTO> trains = trainService.searchTrains(request);

            if (trains.isEmpty()) {
                inputRenderer.printMsg("No direct trains found.");
                inputRenderer.printMsg("Searching connecting journeys...");

                List<ConnectingJourneyDTO> connectingJourneys = connectingJourneyService.findConnectingJourneys(request);

                if (connectingJourneys.isEmpty()) {
                    inputRenderer.printMsg("No direct or connecting journeys found.");
                    return;
                }

                displayConnectingJourneys(connectingJourneys);
                inputRenderer.printMsg("");
                inputRenderer.printMsg("Connecting journey booking is not supported yet.");
                return;
            }

            displaySearchResults(trains);

            TrainSearchResponseDTO selectedTrain = selectTrain(trains);

            List<TrainRouteStopDTO> route = trainService.getTrainRoute(selectedTrain.getTrainRunId());

            if (route.isEmpty()) {
                inputRenderer.printMsg("No route information available for the selected train.");
                return;
            }

            TrainRouteStopDTO sourceStop = findRouteStop(route, sourceStation.getStationCode());
            TrainRouteStopDTO destinationStop = findRouteStop(route, destinationStation.getStationCode());

            if (sourceStop == null || destinationStop == null) {
                inputRenderer.printMsg("Selected journey stations are not available in the train route.");
                return;
            }

            if (sourceStop.getStopSequence() >= destinationStop.getStopSequence()) {
                inputRenderer.printMsg("Invalid journey. Destination must come after source in the train route.");
                return;
            }

            inputRenderer.startNewLine();
            printHeader("RAILX | JOURNEY CONFIRMATION");
            inputRenderer.printMsg("Train       : " + selectedTrain.getTrainNumber() + " - " + selectedTrain.getTrainName());
            inputRenderer.printMsg("From        : " + sourceStop.getStationName() + " (" + sourceStop.getStationCode() + ")");
            inputRenderer.printMsg("To          : " + destinationStop.getStationName() + " (" + destinationStop.getStationCode() + ")");
            inputRenderer.printMsg("Journey Date: " + journeyDate.format(DateFormats.DATE));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            List<TravelClass> availableClasses = trainService.getAvailableClasses(selectedTrain.getTrainRunId());
            if (availableClasses.isEmpty()) {
                inputRenderer.printMsg("No travel classes are available.");
                return;
            }

            TravelClass selectedClass = selectTravelClass(availableClasses);

            if (selectedClass == null) {
                inputRenderer.printMsg("Travel class selection cancelled.");
                return;
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);

            List<PassengerDTO> passengers = collectPassengerDetails(journeyDate);

            if (passengers == null || passengers.isEmpty()) {
                inputRenderer.printMsg("Passenger details collection cancelled.");
                return;
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("Creating your booking...");

            BookingRequestDTO bookingRequest = new BookingRequestDTO(selectedTrain.getTrainRunId(),sourceStop.getStopId(),destinationStop.getStopId(),selectedClass,passengers);

            BookingResponseDTO booking = bookingService.bookTicket(bookingRequest);

            inputRenderer.startNewLine();
            printHeader("RAILX | BOOKING CONFIRMATION");
            inputRenderer.printMsg("Booking ID   : " + booking.getBookingId());
            inputRenderer.printMsg("PNR          : " + booking.getPnr());
            inputRenderer.printMsg("Total Fare   : " + booking.getTotalFare());
            inputRenderer.printMsg("Booking Status: " + booking.getBookingStatus());
            inputRenderer.printMsg("Payment Status: " + booking.getPaymentStatus());
            inputRenderer.printMsg(CLIDesign.BOTTOM);

            processBookingPayment(booking);
        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Booking process failed");
        }
    }

    private TrainRouteStopDTO findRouteStop(List<TrainRouteStopDTO> route, String stationCode) {
        for (TrainRouteStopDTO stop : route) {
            if (stop.getStationCode().equalsIgnoreCase(stationCode)) return stop;
        }
        return null;
    }

    private TravelClass selectTravelClass(List<TravelClass> availableClasses) throws IOException {
        List<MenuOption> options = new ArrayList<>();

        for (TravelClass travelClass : availableClasses) {
            options.add(new MenuOption(travelClass.name(), travelClass.name().replace('_', ' ')));
        }

        String selected = menuRenderer.showMenu("travelClassMenu", "SELECT TRAVEL CLASS", options);

        for (TravelClass travelClass : availableClasses) {
            if (travelClass.name().equals(selected)) {
                return travelClass;
            }
        }

        return null;
    }

    private void processBookingPayment(BookingResponseDTO booking) throws IOException {
        List<MenuOption> options = List.of( new MenuOption("pay", "Pay Now"), new MenuOption("later", "Pay Later"));

        String selected = menuRenderer.showMenu("bookingPaymentMenu", "COMPLETE YOUR PAYMENT", options);

        if (!"pay".equals(selected)) {
            inputRenderer.printMsg("Payment postponed. Your booking remains pending.");
            inputRenderer.printMsg("You can pay later before the payment deadline.");
            return;
        }

        while (true) {
            PaymentMethod paymentMethod = selectPaymentMethod();

            if (paymentMethod == null) {
                inputRenderer.printMsg("Payment postponed. Your booking remains pending.");
                return;
            }

            try {
                inputRenderer.printMsg("Processing payment...");

                String idempotencyKey = UUID.randomUUID().toString();
                Payment payment = paymentService.processPayment(booking.getBookingId(), paymentMethod, idempotencyKey);

                if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
                    inputRenderer.startNewLine();
                    printHeader("RAILX | PAYMENT SUCCESSFUL");
                    inputRenderer.printMsg("PNR             : " + booking.getPnr());
                    inputRenderer.printMsg("Booking Status  : CONFIRMED");
                    inputRenderer.printMsg("Payment Status  : SUCCESS");
                    inputRenderer.printMsg(CLIDesign.DIVIDER);
                    inputRenderer.printMsg("PAYMENT SUMMARY");
                    inputRenderer.printMsg("Passengers      : " + booking.getPassengerDetails().size());
                    inputRenderer.printMsg("Total Fare      : ₹" + booking.getTotalFare());
                    inputRenderer.printMsg(CLIDesign.DIVIDER);
                    inputRenderer.printMsg("Your booking is confirmed.");
                    inputRenderer.printMsg("Have a pleasant journey!");
                    inputRenderer.printMsg(CLIDesign.BOTTOM);
                    return;
                }

                inputRenderer.printMsg("Payment failed. Please try again.");

                List<MenuOption> retryOptions = List.of(new MenuOption("retry", "Retry Payment"), new MenuOption("later", "Pay Later"));

                String retryChoice = menuRenderer.showMenu("paymentRetryMenu", "PAYMENT FAILED", retryOptions);

                if (!"retry".equals(retryChoice)) {
                    inputRenderer.printMsg("Payment postponed. Your booking remains pending.");
                    return;
                }

            } 
            catch (SQLException e) {
                inputRenderer.printMsg("Payment processing failed due to a database error: " + e.getMessage());
                return;
            } 
        }
    }

    private TrainSearchResponseDTO selectTrain(List<TrainSearchResponseDTO> trains) {
        while (true) {
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            String choice = inputRenderer.readRequiredText("Select train option number");

            try {
                int option = Integer.parseInt(choice);

                if (option >= 1 && option <= trains.size()) {
                    return trains.get(option - 1);
                }

                inputRenderer.printMsg("Invalid train option. Try again.");

            } 
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Please enter a valid number.");
            }
        }
    }

    private void displayConnectingJourneys(List<ConnectingJourneyDTO> journeys) {
        inputRenderer.startNewLine();
        printHeader("RAILX | CONNECTING JOURNEYS");

        inputRenderer.printMsg("");
        inputRenderer.printMsg(journeys.size() + " JOURNEY OPTIONS AVAILABLE");
        inputRenderer.printMsg("");
        inputRenderer.printMsg(journeys.get(0).getFirstResponse().getSourceStationName() + "  ->  " + journeys.get(0).getSecondResponse().getDestinationStationName());

        for (int i=0;i<journeys.size();i++) {
            ConnectingJourneyDTO journey = journeys.get(i);

            TrainSearchResponseDTO first = journey.getFirstResponse();
            TrainSearchResponseDTO second = journey.getSecondResponse();

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("OPTION " + String.format("%02d", i + 1) + " | TOTAL JOURNEY: " + formatDuration(journey.getTotalJourneyDuration())));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg("FIRST LEG");
            inputRenderer.printMsg(first.getTrainNumber() + " | " + first.getTrainName());
            inputRenderer.printMsg("");

            inputRenderer.printMsg("DEPARTURE                                      ARRIVAL");
            inputRenderer.printMsg(String.format("%-46s %s",formatDateTime(first.getDepartureDatetime()),formatDateTime(first.getArrivalDatetime())));
            inputRenderer.printMsg(String.format("%-46s %s",first.getSourceStationCode() + " - " + first.getSourceStationName(),first.getDestinationStationCode() + " - " + first.getDestinationStationName()));

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("TRANSFER AT " + journey.getTransferStationName().toUpperCase());
            inputRenderer.printMsg("Waiting time: " + formatDuration(journey.getTransferDuration()));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg("SECOND LEG");
            inputRenderer.printMsg(second.getTrainNumber() + " | " + second.getTrainName());
            inputRenderer.printMsg("");

            inputRenderer.printMsg("DEPARTURE                                      ARRIVAL");
            inputRenderer.printMsg(String.format("%-46s %s",formatDateTime(second.getDepartureDatetime()),formatDateTime(second.getArrivalDatetime())));
            inputRenderer.printMsg(String.format("%-46s %s",second.getSourceStationCode() + " - " + second.getSourceStationName(),second.getDestinationStationCode() + " - " + second.getDestinationStationName()));

            inputRenderer.printMsg(CLIDesign.BOTTOM);
        }
    }

    private String formatDuration(Duration duration) {
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        return hours + "h " + minutes + "m";
    }

    private PaymentMethod selectPaymentMethod() throws IOException {
        List<MenuOption> options = new ArrayList<>();
        for (PaymentMethod method : PaymentMethod.values()) {
            options.add(new MenuOption(method.name(), method.name().replace('_', ' ')));
        }
        String selected = menuRenderer.showMenu("paymentMethodMenu", "SELECT PAYMENT METHOD", options);
        if (selected == null) return null;

        for (PaymentMethod method : PaymentMethod.values()) {
            if (method.name().equals(selected)) return method;
        }
        return null;
    }

    private List<PassengerDTO> collectPassengerDetails(LocalDate journeyDate) throws IOException {
        List<PassengerDTO> passengers = new ArrayList<>();
        List<PassengerProfile> profiles = passengerProfileService.getMyProfiles();
        int passengerCount;

        while (true) {
            String value = inputRenderer.readRequiredText("Number of passengers (1-6)");

            try {
                passengerCount = Integer.parseInt(value);
                if (passengerCount >= 1 && passengerCount <= 6) break;
                inputRenderer.printMsg("Passenger count must be between 1 and 6.");
            } 
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Please enter a valid number.");
            }
        }

        for (int i=1;i<=passengerCount;i++) {
            inputRenderer.startNewLine();
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("PASSENGER " + i + " DETAILS");

            PassengerDTO passenger;

            if (!profiles.isEmpty()) {
                List<MenuOption> options = List.of(
                        new MenuOption("saved", "Select Saved Profile"),
                        new MenuOption("manual", "Enter Details Manually")
                );

                String selected = menuRenderer.showMenu("passengerDetailsMenu", "SELECT PASSENGER TYPE", options);
                if (selected == null) return null;

                if (selected.equals("saved")) {
                    PassengerProfile profile = selectPassengerProfile(profiles);
                    if (profile == null) return null;

                    int age = Period.between(profile.getDateOfBirth(), journeyDate).getYears();
                    passenger = new PassengerDTO(profile.getPassengerProfileId(), profile.getFullName(),age,profile.getGender());
                } 
                else {
                    passenger = collectManualPassengerDetails();
                    if (passenger == null) return null;
                }
            } 
            else {
                inputRenderer.printMsg("No saved passenger profiles found. Enter details manually.");
                passenger = collectManualPassengerDetails();
                if (passenger == null) return null;
            }
            passengers.add(passenger);
        }
        return passengers;
    }

    private PassengerDTO collectManualPassengerDetails() throws IOException {
        String name = inputRenderer.readRequiredText("Passenger name");
        int age;

        while (true) {
            String value = inputRenderer.readRequiredText("Passenger age");

            try {
                age = Integer.parseInt(value);
                if (age >= 0 && age <= 120) break;
                inputRenderer.printMsg("Enter an age between 0 and 120.");
            } 
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Please enter a valid age.");
            }
        }

        Gender gender = selectGender();
        if (gender == null) return null;
        return new PassengerDTO(null, name, age, gender);
    }


    private Gender selectGender() throws IOException {
        List<MenuOption> options = new ArrayList<>();
        for (Gender gender : Gender.values()) {
            options.add(new MenuOption(gender.name(), gender.name()));
        }
        String selected = menuRenderer.showMenu("genderMenu", "SELECT GENDER", options);
        for (Gender gender : Gender.values()) {
            if (gender.name().equals(selected)) return gender;
        }
        return null;
    }

    private void managePassengerProfiles() throws IOException {
        List<MenuOption> options = List.of(
                new MenuOption("create", "Create Passenger Profile"),
                new MenuOption("view", "View Saved Profiles"),
                new MenuOption("update", "Update Passenger Profile"),
                new MenuOption("delete", "Delete Passenger Profile"),
                new MenuOption("back", "Back")
        );

        boolean running = true;

        while (running) {
            String selected = menuRenderer.showMenu("passengerProfileMenu", "PASSENGER PROFILES", options);

            if (selected == null || selected.equals("back")) break;

            switch (selected) {
                case "create" -> createPassengerProfile();
                case "view" -> viewPassengerProfiles();
                case "update" -> updatePassengerProfile();
                case "delete" -> deletePassengerProfile();
                default -> inputRenderer.printMsg("Invalid selection.");
            }
        }
    }

    private void createPassengerProfile() throws IOException {
        try {
            inputRenderer.startNewLine();
            printHeader("RAILX | CREATE PASSENGER PROFILE");

            String name = inputRenderer.readRequiredText("Full name");
            LocalDate dob = readDateOfBirth();
            Gender gender = selectGender();

            if (gender == null) return;

            String phone = inputRenderer.readRequiredText("Phone number");
            PassengerProfile profile = new PassengerProfile(null, null, name, dob, gender, phone);

            passengerProfileService.createProfile(profile);

            inputRenderer.printMsg("Passenger profile created successfully.");
            inputRenderer.printMsg("Profile ID: " + profile.getPassengerProfileId());

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Profile creation failed: " + e.getMessage());
        }
    }

    private void viewPassengerProfiles() {
        try {
            List<PassengerProfile> profiles = passengerProfileService.getMyProfiles();

            inputRenderer.startNewLine();
            printHeader("RAILX | SAVED PASSENGER PROFILES");

            if (profiles.isEmpty()) {
                inputRenderer.printMsg("No passenger profiles found.");
                return;
            }

            for (PassengerProfile profile : profiles) {
                inputRenderer.printMsg(CLIDesign.DIVIDER);
                inputRenderer.printMsg("Profile ID   : " + profile.getPassengerProfileId());
                inputRenderer.printMsg("Name         : " + profile.getFullName());
                inputRenderer.printMsg("Date of Birth: " + profile.getDateOfBirth().format(DateFormats.DATE));
                inputRenderer.printMsg("Gender       : " + profile.getGender());
                inputRenderer.printMsg("Phone        : " + profile.getPhone());
            }

            inputRenderer.printMsg(CLIDesign.BOTTOM);

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to retrieve passenger profiles: " + e.getMessage());
        }
    }

    private void updatePassengerProfile() throws IOException {
        try {
            List<PassengerProfile> profiles = passengerProfileService.getMyProfiles();

            if (profiles.isEmpty()) {
                inputRenderer.printMsg("No passenger profiles available to update.");
                return;
            }

            PassengerProfile existing = selectPassengerProfile(profiles);

            if (existing == null) return;

            inputRenderer.startNewLine();
            printHeader("RAILX | UPDATE PASSENGER PROFILE");

            String name = inputRenderer.readRequiredText("Full name");
            LocalDate dob = readDateOfBirth();
            Gender gender = selectGender();

            if (gender == null) return;

            String phone = inputRenderer.readRequiredText("Phone number");
            PassengerProfile updated = new PassengerProfile(existing.getPassengerProfileId(), existing.getUserId(), name, dob, gender, phone);

            passengerProfileService.updateProfile(updated);

            inputRenderer.printMsg("Passenger profile updated successfully.");
        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Profile update failed: " + e.getMessage());
        }
    }

    private void deletePassengerProfile() throws IOException {
        try {
            List<PassengerProfile> profiles = passengerProfileService.getMyProfiles();

            if (profiles.isEmpty()) {
                inputRenderer.printMsg("No passenger profiles available to delete.");
                return;
            }

            PassengerProfile profile = selectPassengerProfile(profiles);

            if (profile == null) return;

            inputRenderer.printMsg("Selected profile: " + profile.getFullName());
            String confirmation = inputRenderer.readText("Type DELETE to confirm");

            if (!"DELETE".equals(confirmation.trim())) {
                inputRenderer.printMsg("Profile deletion cancelled.");
                return;
            }

            passengerProfileService.deleteProfile(profile.getPassengerProfileId());
            inputRenderer.printMsg("Passenger profile deleted successfully.");

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Profile deletion failed: " + e.getMessage());
        }
    }

    private PassengerProfile selectPassengerProfile(List<PassengerProfile> profiles) {
        inputRenderer.startNewLine();
        inputRenderer.printMsg("SELECT PASSENGER PROFILE");
        inputRenderer.printMsg(CLIDesign.DIVIDER);

        for (int i=0;i<profiles.size();i++) {
            PassengerProfile profile = profiles.get(i);
            inputRenderer.printMsg((i + 1) + ". " + profile.getFullName() + " | " + profile.getGender());
        }

        while (true) {
            String choice = inputRenderer.readRequiredText("Enter profile number (Enter to skip)");

            try {
                int option = Integer.parseInt(choice);
                if (option == 0) return null;
                if (option >= 1 && option <= profiles.size()) return profiles.get(option - 1);

                inputRenderer.printMsg("Invalid profile number.");

            } 
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Please enter a valid number.");
            }
        }
    }

    private void showMyBookings() throws IOException {
        try {
            List<Booking> bookings = bookingService.getMyBookings();

            inputRenderer.startNewLine();
            printHeader("RAILX | MY BOOKINGS");

            if (bookings.isEmpty()) {
                inputRenderer.printMsg("You haven't made any bookings yet.");
                return;
            }

            for (int i=0;i<bookings.size();i++) {
                Booking booking = bookings.get(i);

                inputRenderer.printMsg(CLIDesign.DIVIDER);
                inputRenderer.printMsg((i+1) + ". PNR          : " + booking.getPnr());
                inputRenderer.printMsg("   Booking ID   : " + booking.getId());
                inputRenderer.printMsg("   Booking Status: " + booking.getBookingStatus());
                inputRenderer.printMsg("   Payment Status: " + booking.getPaymentStatus());
                inputRenderer.printMsg("   Total Fare   : ₹" + booking.getTotalFare());
                inputRenderer.printMsg("   Booked On    : " + formatDateTime(booking.getCreatedAt()));
            }

            inputRenderer.printMsg(CLIDesign.BOTTOM);
            String choice = inputRenderer.readText("Enter booking number to view details (Enter to skip)").trim();
            if (choice.isEmpty()) return;
            int option;
            try {
                option = Integer.parseInt(choice);
            } 
            catch (NumberFormatException e) {
                inputRenderer.printMsg("Please enter a valid booking number.");
                return;
            }

            if (option<1 || option>bookings.size()) {
                inputRenderer.printMsg("Invalid booking selection.");
                return;
            }

            viewBookingDetails(bookings.get(option-1));

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to retrieve your bookings. Please try again.");
        }
    }

    private void viewBookingDetails(Booking selectedBooking) throws IOException {
        try {
            BookingResponseDTO booking = bookingService.getBookingDetails(selectedBooking.getId());

            inputRenderer.startNewLine();
            printHeader("RAILX | BOOKING DETAILS");
            inputRenderer.printMsg("Booking ID    : " + booking.getBookingId());
            inputRenderer.printMsg("PNR           : " + booking.getPnr());
            inputRenderer.printMsg("Train         : " + booking.getTrainName());
            inputRenderer.printMsg("From          : " + booking.getSourceStation());
            inputRenderer.printMsg("To            : " + booking.getDestinationStation());
            inputRenderer.printMsg("Journey Date  : " + booking.getJourneyDate().format(DateFormats.DATE));
            inputRenderer.printMsg("Travel Class  : " + booking.getTravelClass());
            inputRenderer.printMsg("Total Fare    : ₹" + booking.getTotalFare());
            inputRenderer.printMsg("Booking Status: " + booking.getBookingStatus());
            inputRenderer.printMsg("Payment Status: " + booking.getPaymentStatus());

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("PASSENGER DETAILS");

            for (int i=0;i<booking.getPassengerDetails().size();i++) {
                BookingPassengerResponseDTO passenger = booking.getPassengerDetails().get(i);
                inputRenderer.printMsg(CLIDesign.DIVIDER);
                inputRenderer.printMsg("Passenger " + (i + 1));
                inputRenderer.printMsg("Name       : " + passenger.getPassengerName());
                inputRenderer.printMsg("Age        : " + passenger.getPassengerAge());
                inputRenderer.printMsg("Gender     : " + passenger.getPassengerGender());
                inputRenderer.printMsg("Reservation: " + passenger.getReservationStatus());
                if (passenger.getReservationStatus() == BookingPassengerStatus.CONFIRMED) {
                    inputRenderer.printMsg("Coach      : " + passenger.getCoachNumber());
                    inputRenderer.printMsg("Berth      : " + passenger.getBerthNumber());
                } 
                else if (passenger.getReservationStatus() == BookingPassengerStatus.RAC) {
                    inputRenderer.printMsg("Coach      : " + passenger.getCoachNumber());
                    inputRenderer.printMsg("RAC Position: " + passenger.getRacPosition());
                } 
                else if (passenger.getReservationStatus() == BookingPassengerStatus.WAITLISTED) {
                    inputRenderer.printMsg("Allocation : Not assigned yet");
                }
            }

            inputRenderer.printMsg(CLIDesign.BOTTOM);

            if (selectedBooking.getBookingStatus() == BookingStatus.PENDING_PAYMENT && selectedBooking.getPaymentStatus() == PaymentStatus.PENDING) {

                LocalDateTime deadline = selectedBooking.getPaymentDeadline();

                if (deadline != null && LocalDateTime.now().isBefore(deadline)) {
                    inputRenderer.printMsg("Payment Deadline: " + formatDateTime(deadline));

                    List<MenuOption> options = List.of(
                            new MenuOption("pay", "Complete Payment"),
                            new MenuOption("back", "Back to My Bookings")
                    );

                    String choice = menuRenderer.showMenu("pendingBookingMenu", "PENDING PAYMENT", options);

                    if ("pay".equals(choice)) processBookingPayment(booking);
                } 
                else {
                    inputRenderer.printMsg("Payment deadline has passed. This booking is awaiting expiry processing.");
                }
            }
            if (booking.getPaymentStatus() != PaymentStatus.PENDING && booking.getBookingStatus() != BookingStatus.CANCELLED && booking.getBookingStatus() != BookingStatus.EXPIRED) {
                List<MenuOption> options = List.of(
                        new MenuOption("cancel", "Cancel a Passenger"),
                        new MenuOption("back", "Back")
                );

                String choice = menuRenderer.showMenu("bookingActions", "BOOKING ACTIONS", options);

                if ("cancel".equals(choice)) cancelPassengerFromBooking(booking);
            }
        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to retrieve booking details. Please try again.");
        }
    }

    private void cancelPassengerFromBooking(BookingResponseDTO booking) throws IOException {
        if (booking.getBookingStatus() == BookingStatus.CANCELLED || booking.getBookingStatus() == BookingStatus.EXPIRED) {
            inputRenderer.printMsg("This booking cannot be cancelled.");
            return;
        }

        if (booking.getPaymentStatus() == PaymentStatus.PENDING) {
            inputRenderer.printMsg("Complete payment before cancelling passengers.");
            return;
        }

        List<MenuOption> passengerOptions = new ArrayList<>();

        for (BookingPassengerResponseDTO passenger : booking.getPassengerDetails()) {
            if (passenger.getReservationStatus() != BookingPassengerStatus.CANCELLED) {
                passengerOptions.add(new MenuOption(String.valueOf(passenger.getBookingPassengerId()),passenger.getPassengerName() + " | " + passenger.getReservationStatus()));
            }
        }

        if (passengerOptions.isEmpty()) {
            inputRenderer.printMsg("No passengers available for cancellation.");
            return;
        }

        passengerOptions.add(new MenuOption("back", "Back"));

        String choice = menuRenderer.showMenu("cancelPassenger", "SELECT PASSENGER TO CANCEL", passengerOptions);

        if ("back".equals(choice)) return;

        Long bookingPassengerId = Long.parseLong(choice);

        List<MenuOption> confirmationOptions = List.of(new MenuOption("confirm", "Confirm Cancellation"),new MenuOption("back", "Go Back"));

        String confirmation = menuRenderer.showMenu("confirmCancellation", "CONFIRM CANCELLATION", confirmationOptions);

        if (!"confirm".equals(confirmation)) return;

        try {
            cancellationService.cancelPassenger(bookingPassengerId);
            inputRenderer.printMsg("Passenger cancelled successfully.");

            BookingResponseDTO updatedBooking = bookingService.getBookingDetails(booking.getBookingId());

            inputRenderer.printMsg("");
            inputRenderer.printMsg("UPDATED PASSENGER STATUS");
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            for (BookingPassengerResponseDTO passenger : updatedBooking.getPassengerDetails()) {
                inputRenderer.printMsg(passenger.getPassengerName() + " | " + passenger.getReservationStatus());
            }

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Cancellation failed: " + e.getMessage());
        }
    }

    private void displayPassengerDashboard() {
        try {
            List<Booking> bookings = bookingService.getMyBookings();

            int confirmed = 0;
            int pendingPayments = 0;
            int upcoming = 0;

            LocalDateTime now = DashboardUtils.now();
            TrainSearchResponseDTO nextJourney = null;

            for (Booking booking : bookings) {
                if (booking.getBookingStatus() == BookingStatus.CONFIRMED) confirmed++;
                if (booking.getPaymentStatus() == PaymentStatus.PENDING) pendingPayments++;

                if (booking.getBookingStatus() != BookingStatus.CONFIRMED && booking.getBookingStatus() != BookingStatus.PARTIALLY_CANCELLED) continue;

                TrainSearchResponseDTO journey = trainService.getTrainRunDetails(booking.getTrainRunId());

                if (journey == null || journey.getDepartureDatetime() == null || !journey.getDepartureDatetime().isAfter(now)) continue;
                upcoming++;

                if (nextJourney == null || journey.getDepartureDatetime().isBefore(nextJourney.getDepartureDatetime())) nextJourney = journey;
            }

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.TOP);
            inputRenderer.printMsg(CLIDesign.heading("RAILX | MY DASHBOARD"));
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg("  "+DashboardUtils.getCurrentDate()+ "                                    " + DashboardUtils.getCurrentTime()+" IST");

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  WELCOME BACK | YOUR TRAVEL AT A GLANCE");
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            inputRenderer.printMsg("");
            inputRenderer.printMsg("  +----------------------+  +----------------------+");
            inputRenderer.printMsg("  |    TOTAL BOOKINGS    |  |  CONFIRMED BOOKINGS  |");
            inputRenderer.printMsg(String.format("  |         %-12d |  |         %-12d |", bookings.size(), confirmed));
            inputRenderer.printMsg("  +----------------------+  +----------------------+");

            inputRenderer.printMsg("");
            inputRenderer.printMsg("  +----------------------+  +----------------------+");
            inputRenderer.printMsg("  |   UPCOMING JOURNEYS  |  |   PENDING PAYMENTS   |");
            inputRenderer.printMsg(String.format("  |         %-12d |  |         %-12d |", upcoming, pendingPayments));
            inputRenderer.printMsg("  +----------------------+  +----------------------+");

            inputRenderer.printMsg("");
            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  YOUR NEXT JOURNEY");
            inputRenderer.printMsg(CLIDesign.DIVIDER);

            if (nextJourney == null) {
                inputRenderer.printMsg("  No upcoming confirmed journeys.");
                inputRenderer.printMsg("  Search trains and plan your next trip!");
            } 
            else {
                inputRenderer.printMsg("  " + nextJourney.getTrainNumber() + " | " + nextJourney.getTrainName());
                inputRenderer.printMsg("");
                inputRenderer.printMsg("  " + nextJourney.getSourceStationName()+ "  --------------------->  " + nextJourney.getDestinationStationName());
                inputRenderer.printMsg("");
                inputRenderer.printMsg("  JOURNEY DATE : " + nextJourney.getJourneyDate().format(DateFormats.DATE));
                inputRenderer.printMsg("");
                inputRenderer.printMsg("  DEPARTURE    : " + formatDateTime(nextJourney.getDepartureDatetime()));
            }

            inputRenderer.printMsg(CLIDesign.DIVIDER);
            inputRenderer.printMsg("  Thank you for choosing RAILX. Have a pleasant journey!");
            inputRenderer.printMsg(CLIDesign.BOTTOM);
            inputRenderer.printMsg("");

        } 
        catch (RuntimeException e) {
            inputRenderer.printMsg("Unable to load passenger dashboard: " + e.getMessage());
        }
    }

    private LocalDate readDateOfBirth() {
        while (true) {
            String value = inputRenderer.readRequiredText("Date of birth (DD-MM-YYYY)");

            try {
                LocalDate dob = LocalDate.parse(value, DateFormats.DATE);
                if (dob.isAfter(LocalDate.now())) {
                    inputRenderer.printMsg("Date of birth cannot be in the future.");
                    continue;
                }
                return dob;

            } 
            catch (DateTimeParseException e) {
                inputRenderer.printMsg("Invalid date. Use DD-MM-YYYY format.");
            }
        }
    }

    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return "N/A";
        return dateTime.format(DateFormats.DATE_TIME);
    }

    private void printHeader(String title) {
        inputRenderer.printMsg(CLIDesign.TOP);
        inputRenderer.printMsg(CLIDesign.heading(title));
        inputRenderer.printMsg(CLIDesign.DIVIDER);
    }
}
