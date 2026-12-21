package com.railx.service.train;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.railx.dto.ConnectingJourneyDTO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.Station;
import com.railx.service.station.StationService;

public class ConnectingJourneyService {
    private static final Duration MINIMUM_TRANSFER_TIME = Duration.ofMinutes(30);
    private final TrainService trainService;
    private final StationService stationService;

    public ConnectingJourneyService(TrainService trainService, StationService stationService) {
        this.trainService = trainService;
        this.stationService = stationService;
    }

    public List<ConnectingJourneyDTO> findConnectingJourneys(TrainSearchRequestDTO request) {
        if (request == null) throw new IllegalArgumentException("Search request cannot be null");

        List<ConnectingJourneyDTO> journeys = new ArrayList<>();
        List<Station> stations = stationService.getAllStations();
        Set<String> addedJourneys = new HashSet<>();

        for (Station station : stations) {
            String transferStationCode = station.getStationCode();

            if (transferStationCode.equalsIgnoreCase(request.getSourceStationCode()) || transferStationCode.equalsIgnoreCase(request.getDestinationStationCode())) continue;

            TrainSearchRequestDTO firstLegRequest = new TrainSearchRequestDTO(request.getSourceStationCode(), transferStationCode, request.getJourneyDate(), request.getTravelClass());

            List<TrainSearchResponseDTO> firstLegs = trainService.searchTrains(firstLegRequest);

            for (TrainSearchResponseDTO firstResponse : firstLegs) {
                LocalDate secondJourneyDate = firstResponse.getArrivalDatetime().toLocalDate();

                for (int day=0;day <= 1;day++) {
                    TrainSearchRequestDTO secondLegRequest = new TrainSearchRequestDTO(transferStationCode, request.getDestinationStationCode(),secondJourneyDate.plusDays(day), request.getTravelClass());

                    List<TrainSearchResponseDTO> secondLegs = trainService.searchTrains(secondLegRequest);

                    for (TrainSearchResponseDTO secondResponse : secondLegs) {
                        if (firstResponse.getTrainRunId().equals(secondResponse.getTrainRunId())) continue;

                        Duration transferDuration = Duration.between(firstResponse.getArrivalDatetime(),secondResponse.getDepartureDatetime());

                        if (transferDuration.compareTo(MINIMUM_TRANSFER_TIME) < 0) continue;

                        String journeyKey = firstResponse.getTrainRunId() + "-" + secondResponse.getTrainRunId();

                        if (addedJourneys.add(journeyKey)) journeys.add(new ConnectingJourneyDTO(firstResponse, secondResponse));
                    }
                }
            }
        }

        journeys.sort((first, second) -> first.getTotalJourneyDuration().compareTo(second.getTotalJourneyDuration()));

        return journeys;
    }
}
