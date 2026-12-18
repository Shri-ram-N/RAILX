package com.railx.service.coach;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.BerthDAO;
import com.railx.dao.CoachDAO;
import com.railx.dao.TrainDAO;
import com.railx.database.TransactionManager;
import com.railx.model.Berth;
import com.railx.model.Coach;
import com.railx.model.Train;
import com.railx.model.enums.TrainStatus;
import com.railx.service.auth.SessionManager;

public class CoachBerthManagementService {
    private static final Logger logger = LoggerFactory.getLogger(CoachBerthManagementService.class);
    private final TransactionManager transactionManager;
    private final CoachDAO coachDAO;
    private final BerthDAO berthDAO;
    private final TrainDAO trainDAO;
    private final SessionManager sessionManager;

    public CoachBerthManagementService(TransactionManager transactionManager, CoachDAO coachDAO, BerthDAO berthDAO, TrainDAO trainDAO, SessionManager sessionManager) {
        this.transactionManager = transactionManager;
        this.coachDAO = coachDAO;
        this.berthDAO = berthDAO;
        this.trainDAO = trainDAO;
        this.sessionManager = sessionManager;
    }

    public Long addCoach(Coach coach) {
        sessionManager.requireAdmin();
        if (coach == null) throw new IllegalArgumentException("Coach cannot be null");
        if (coach.getTrainId() == null || coach.getTrainId() <= 0) throw new IllegalArgumentException("Invalid train ID");
        if (coach.getCoachNumber() == null || coach.getCoachNumber().isBlank()) throw new IllegalArgumentException("Coach number is required");
        if (coach.getClassType() == null) throw new IllegalArgumentException("Coach class is required");

        coach.setCoachNumber(coach.getCoachNumber().trim().toUpperCase());

        Connection connection = null;

        try {
            connection = transactionManager.begin();
            Train train = trainDAO.findTrainById(connection, coach.getTrainId());
            if (train == null) throw new IllegalArgumentException("Train not found.");
            if (train.getStatus() != TrainStatus.ACTIVE) throw new IllegalArgumentException("Cannot add coaches to an inactive train.");
            Long coachId = coachDAO.createCoach(connection, coach);
            transactionManager.commit(connection);
            logger.info("Coach {} created with ID {} for train {}", coach.getCoachNumber(), coachId, coach.getTrainId());
            return coachId;

        }
        catch (SQLException | RuntimeException e) {
            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }

            logger.error("Failed to add coach to train {}", coach.getTrainId(), e);
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            throw new RuntimeException("Unable to add coach", e);

        }
        finally {
            if (connection != null) {
                try {
                    connection.close();
                }
                catch (SQLException e) {
                    logger.warn("Failed to close database connection", e);
                }
            }
        }
    }

    public int addBerths(Long coachId, List<Berth> berths) {
        sessionManager.requireAdmin();
        if (coachId == null || coachId <= 0) throw new IllegalArgumentException("Invalid coach ID");
        if (berths == null || berths.isEmpty()) throw new IllegalArgumentException("Berth list cannot be empty");

        Connection connection = null;

        try {
            connection = transactionManager.begin();
            Coach coach = coachDAO.findCoachById(connection, coachId);
            if (coach == null) throw new IllegalArgumentException("Coach not found");

            for (Berth berth : berths) {
                if (berth == null) throw new IllegalArgumentException("Berth cannot be null");
                if (!coachId.equals(berth.getCoachId())) throw new IllegalArgumentException("All berths must belong to the specified coach");
            }

            int insertedCount = berthDAO.createBerths(connection, berths);
            transactionManager.commit(connection);
            logger.info("{} berths added to coach {}", insertedCount, coachId);
            return insertedCount;
        }
        catch (SQLException | RuntimeException e) {
            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }

            logger.error("Failed to add berths to coach {}", coachId, e);
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            throw new RuntimeException("Unable to add berths", e);

        }
        finally {
            if (connection != null) {
                try {
                    connection.close();
                }
                catch (SQLException e) {
                    logger.warn("Failed to close database connection", e);
                }
            }
        }
    }

    public List<Coach> getCoachesByTrainId(Long trainId) {
        sessionManager.requireAdmin();
        if (trainId == null || trainId <= 0) throw new IllegalArgumentException("Invalid train ID");

        Connection connection = null;
        try {
            connection = transactionManager.begin();
            List<Coach> coaches = coachDAO.findCoachesByTrainId(connection, trainId);

            transactionManager.commit(connection);
            return coaches;
        }
        catch (SQLException | RuntimeException e) {
            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }

            logger.error("Failed to retrieve coaches for train {}", trainId, e);
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            throw new RuntimeException("Unable to retrieve coaches", e);
        }
        finally {
            if (connection != null) {
                try {
                    connection.close();
                }
                catch (SQLException e) {
                    logger.warn("Failed to close database connection", e);
                }
            }
        }
    }

    public boolean updateRacConfiguration(Long berthId, boolean racEligible, int racCapacity) {
        sessionManager.requireAdmin();
        if (berthId == null || berthId <= 0) throw new IllegalArgumentException("Invalid berth ID");
        if ((!racEligible && racCapacity != 0) || (racEligible && racCapacity <= 0)) throw new IllegalArgumentException("Invalid RAC configuration");

        Connection connection = null;
        try {
            connection = transactionManager.begin();
            Berth berth = berthDAO.findBerthById(connection, berthId);
            if (berth == null) throw new IllegalArgumentException("Berth not found");

            int rows = berthDAO.updateRacConfiguration(connection, berthId, racEligible, racCapacity);
            if (rows != 1) throw new SQLException("Failed to update RAC configuration for berth: " + berthId);

            transactionManager.commit(connection);
            logger.info("RAC configuration updated for berth {}: eligible={}, capacity={}", berthId, racEligible, racCapacity);
            return true;
        }
        catch (SQLException | RuntimeException e) {
            if (connection != null) {
                try {
                    transactionManager.rollback(connection);
                }
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
            }
            logger.error("Failed to update RAC configuration for berth {}", berthId, e);
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            throw new RuntimeException("Unable to update RAC configuration", e);

        }
        finally {
            if (connection != null) {
                try {
                    connection.close();
                }
                catch (SQLException e) {
                    logger.warn("Failed to close database connection", e);
                }
            }
        }
    }
}