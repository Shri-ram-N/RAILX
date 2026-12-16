package com.railx.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.railx.dao.BerthDAO;
import com.railx.model.Berth;
import com.railx.model.enums.BerthType;

public class MySQLBerthDAO implements BerthDAO {

    private static final String CREATE_BERTHS = "insert into berths (coach_id, berth_number, berth_type, rac_eligible, rac_capacity) values (?, ?, ?, ?, ?)";

    private static final String FIND_BERTH_BY_ID = "select id, coach_id, berth_number, berth_type, rac_eligible, rac_capacity from berths where id = ?";

    private static final String FIND_BERTHS_BY_COACH_ID = "select id, coach_id, berth_number, berth_type, rac_eligible, rac_capacity from berths where coach_id = ? order by berth_number";

    private static final String UPDATE_RAC_CONFIGURATION = "update berths set rac_eligible = ?, rac_capacity = ? where id = ?";

    @Override
    public int createBerths(Connection connection, List<Berth> berths) throws SQLException {
        if (berths == null || berths.isEmpty()) throw new IllegalArgumentException("Berth list cannot be empty");

        Long coachId = berths.get(0).getCoachId();
        if (coachId == null || coachId <= 0) throw new IllegalArgumentException("Invalid coach ID");

        try (PreparedStatement ps = connection.prepareStatement(CREATE_BERTHS)) {
            for (Berth berth : berths) {
                validateBerth(berth, coachId);

                ps.setLong(1, berth.getCoachId());
                ps.setInt(2, berth.getBerthNumber());
                ps.setString(3, berth.getBerthType().name());
                ps.setBoolean(4, berth.isRacEligible());
                ps.setInt(5, berth.getRacCapacity());

                ps.addBatch();
            }
            int results[] = ps.executeBatch();
            int insertedCount = 0;
            for (int result : results) {
                if (result == Statement.EXECUTE_FAILED) throw new SQLException("One or more berth insertions failed");
                insertedCount++;
            }
            return insertedCount;
        }
    }

    @Override
    public Berth findBerthById(Connection connection, Long berthId) throws SQLException {
        if (berthId == null || berthId <= 0) throw new IllegalArgumentException("Invalid berth ID");

        try (PreparedStatement ps = connection.prepareStatement(FIND_BERTH_BY_ID)) {
            ps.setLong(1, berthId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapBerth(rs);
            }
        }
        return null;
    }

    @Override
    public List<Berth> findBerthsByCoachId(Connection connection, Long coachId) throws SQLException {
        if (coachId == null || coachId <= 0) throw new IllegalArgumentException("Invalid coach ID");
        List<Berth> berths = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(FIND_BERTHS_BY_COACH_ID)) {
            ps.setLong(1, coachId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    berths.add(mapBerth(rs));
                }
            }
        }
        return berths;
    }

    @Override
    public int updateRacConfiguration(Connection connection,Long berthId,boolean racEligible,int racCapacity) throws SQLException {
        if (berthId == null || berthId <= 0) throw new IllegalArgumentException("Invalid berth ID");
        if ((!racEligible && racCapacity != 0) || (racEligible && racCapacity <= 0)) throw new IllegalArgumentException("Invalid RAC configuration");

        try (PreparedStatement ps = connection.prepareStatement(UPDATE_RAC_CONFIGURATION)) {
            ps.setBoolean(1, racEligible);
            ps.setInt(2, racCapacity);
            ps.setLong(3, berthId);
            return ps.executeUpdate();
        }
    }

    private void validateBerth(Berth berth, Long coachId) {
        if (berth == null) throw new IllegalArgumentException("Berth cannot be null");
        if (!coachId.equals(berth.getCoachId())) throw new IllegalArgumentException("All berths must belong to the same coach");
        if (berth.getBerthNumber() == null || berth.getBerthNumber() <= 0) throw new IllegalArgumentException("Invalid berth number");
        if (berth.getBerthType() == null) throw new IllegalArgumentException("Berth type is required");
        if (berth.getRacCapacity() == null) throw new IllegalArgumentException("RAC capacity is required");
        if ((!berth.isRacEligible() && berth.getRacCapacity() != 0) || (berth.isRacEligible() && berth.getRacCapacity() <= 0)) throw new IllegalArgumentException("Invalid RAC configuration");
    }

    private Berth mapBerth(ResultSet rs) throws SQLException {
        return new Berth(rs.getLong("id"),rs.getLong("coach_id"),rs.getInt("berth_number"),BerthType.valueOf(rs.getString("berth_type")),rs.getBoolean("rac_eligible"),rs.getInt("rac_capacity"));
    }
}
