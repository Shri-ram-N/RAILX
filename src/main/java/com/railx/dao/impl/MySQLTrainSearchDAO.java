package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.TrainSearchDAO;
import com.railx.dto.TrainSearchRequestDTO;
import com.railx.dto.TrainSearchResponseDTO;
import com.railx.model.enums.TrainRunStatus;
import com.railx.model.enums.TrainType;

public class MySQLTrainSearchDAO implements TrainSearchDAO {

    private static final String SEARCH_TRAINS_SQL = "select tr.train_run_id, t.train_number, t.train_name, s.station_code as source, s.station_name as source_station_name, s1.station_code as destination, s1.station_name as destination_station_name, tr.journey_date, ts.departure_time, ts1.arrival_time, ts.day_offset as departure_day_offset, ts1.day_offset as arrival_day_offset, tr.status, t.train_type as train_type from train_stops ts join train_stops ts1 on ts.train_run_id = ts1.train_run_id join train_runs tr on tr.train_run_id = ts.train_run_id join trains t on t.id = tr.train_id join stations s on ts.station_id = s.station_id join stations s1 on s1.station_id = ts1.station_id where ts.stop_sequence < ts1.stop_sequence and s.station_code = ? and s1.station_code = ? and tr.journey_date = ? and tr.status = 'SCHEDULED' and t.status = 'ACTIVE'";

    @Override
    public List<TrainSearchResponseDTO> searchTrains(Connection connection, TrainSearchRequestDTO request) throws SQLException {
        List<TrainSearchResponseDTO> list = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(SEARCH_TRAINS_SQL)) {
            ps.setString(1, request.getSourceStationCode());
            ps.setString(2, request.getDestinationStationCode());
            ps.setDate(3, java.sql.Date.valueOf(request.getJourneyDate()));

            try(ResultSet rs = ps.executeQuery()){
                while(rs.next()){
                    LocalDate journeyDate = rs.getDate("journey_date").toLocalDate();
                    LocalTime departureTime = rs.getTime("departure_time").toLocalTime();
                    LocalTime arrivalTime = rs.getTime("arrival_time").toLocalTime();
                    int departureDayOffset = rs.getInt("departure_day_offset");
                    int arrivalDayOffset = rs.getInt("arrival_day_offset");
                    LocalDateTime departureDatetime = LocalDateTime.of(journeyDate.plusDays(departureDayOffset), departureTime);
                    LocalDateTime arrivalDatetime = LocalDateTime.of(journeyDate.plusDays(arrivalDayOffset), arrivalTime);

                    TrainSearchResponseDTO train = new TrainSearchResponseDTO(rs.getLong("train_run_id"), rs.getString("train_number"), rs.getString("train_name"), TrainType.valueOf(rs.getString("train_type")), journeyDate, rs.getString("source"), rs.getString("source_station_name"), rs.getString("destination"), rs.getString("destination_station_name"), departureDatetime, arrivalDatetime, TrainRunStatus.valueOf(rs.getString("status")));

                    list.add(train);
                }
            }   
        }
        return list;
    }
}
