package com.railx.service.passenger;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.PassengerDAO;
import com.railx.database.TransactionManager;
import com.railx.model.PassengerProfile;
import com.railx.service.auth.SessionManager;

public class PassengerProfileService {
    private static final Logger logger = LoggerFactory.getLogger(PassengerProfileService.class);
    private final PassengerDAO passengerDAO;
    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;

    public PassengerProfileService(PassengerDAO passengerDAO, TransactionManager transactionManager, SessionManager sessionManager) {
        this.passengerDAO = passengerDAO;
        this.transactionManager = transactionManager;
        this.sessionManager = sessionManager;
    }

    public PassengerProfile createProfile(PassengerProfile profile) {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");
        validateProfile(profile);

        try (Connection connection = transactionManager.begin()) {
            try {
                profile.setPassengerProfileId(null);
                profile.setUserId(userId);

                PassengerProfile savedProfile = passengerDAO.saveProfile(connection, profile);
                transactionManager.commit(connection);
                return savedProfile;

            } 
            catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                logger.error("Passenger profile creation failed for user ID: {}", userId, e);
                if (e instanceof SQLException) throw new RuntimeException("Database error while creating passenger profile", e);
                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close passenger profile connection for user ID: {}", userId, e);
            throw new RuntimeException("Unable to create passenger profile", e);
        }
    }

    public List<PassengerProfile> getMyProfiles() {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");;

        try (Connection connection = transactionManager.begin()) {
            try {
                List<PassengerProfile> profiles = passengerDAO.findByUserId(connection, userId);

                transactionManager.commit(connection);

                logger.info("Retrieved {} passenger profiles for user ID: {}", profiles.size(), userId);

                return profiles;

            } 
            catch (SQLException | RuntimeException e) {
                rollback(connection, e);

                logger.error("Unable to retrieve passenger profiles for user ID: {}", userId, e);

                if (e instanceof SQLException) throw new RuntimeException("Database error while retrieving passenger profiles", e);

                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close passenger profile connection for user ID: {}", userId, e);
            throw new RuntimeException("Unable to retrieve passenger profiles", e);
        }
    }

    public PassengerProfile updateProfile(PassengerProfile profile) {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");
        validateProfile(profile);

        if (profile.getPassengerProfileId() == null || profile.getPassengerProfileId() <= 0) {
            throw new IllegalArgumentException("Invalid passenger profile ID");
        }

        try (Connection connection = transactionManager.begin()) {
            try {
                boolean owned = passengerDAO.existsByIdAndUserId(connection, profile.getPassengerProfileId(), userId);

                if (!owned) throw new IllegalArgumentException("Passenger profile not found.");

                profile.setUserId(userId);

                PassengerProfile updatedProfile = passengerDAO.updateProfile(connection, profile);

                transactionManager.commit(connection);

                logger.info("Passenger profile updated. Profile ID: {}, User ID: {}", profile.getPassengerProfileId(), userId);

                return updatedProfile;

            } 
            catch (SQLException | RuntimeException e) {
                rollback(connection, e);

                logger.error("Passenger profile update failed for user ID: {}", userId, e);

                if (e instanceof SQLException) throw new RuntimeException("Database error while updating passenger profile", e);

                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close passenger profile connection for user ID: {}", userId, e);
            throw new RuntimeException("Unable to update passenger profile", e);
        }
    }

    public void deleteProfile(Long passengerProfileId) {
        Long userId = sessionManager.getCurrentUserId();
        if (userId == null) throw new SecurityException("Login required.");

        if (passengerProfileId == null || passengerProfileId <= 0) {
            throw new IllegalArgumentException("Invalid passenger profile ID");
        }

        try (Connection connection = transactionManager.begin()) {
            try {
                int deleted = passengerDAO.deleteProfile(connection, passengerProfileId, userId);
                if (deleted != 1) throw new IllegalArgumentException("Passenger profile not found.");
                transactionManager.commit(connection);
                logger.info("Passenger profile deleted. Profile ID: {}, User ID: {}", passengerProfileId, userId);

            } 
            catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                logger.error("Passenger profile deletion failed for user ID: {}", userId, e);
                if (e instanceof SQLException) throw new RuntimeException("Database error while deleting passenger profile", e);
                throw e;
            }

        } 
        catch (SQLException e) {
            logger.error("Unable to establish or close passenger profile connection for user ID: {}", userId, e);
            throw new RuntimeException("Unable to delete passenger profile", e);
        }
    }

    private void validateProfile(PassengerProfile profile) {
        if (profile == null) throw new IllegalArgumentException("Passenger profile cannot be null");
        if (profile.getFullName() == null || profile.getFullName().isBlank()) throw new IllegalArgumentException("Passenger name cannot be empty");
        if (profile.getDateOfBirth() == null) throw new IllegalArgumentException("Date of birth cannot be empty");
        if (profile.getDateOfBirth().isAfter(LocalDate.now())) throw new IllegalArgumentException("Date of birth cannot be in the future");
        if (profile.getGender() == null) throw new IllegalArgumentException("Gender cannot be null");
    }

    private void rollback(Connection connection, Exception exception) {
        try {
            transactionManager.rollback(connection);
        } 
        catch (SQLException e1) {
            exception.addSuppressed(e1);
            logger.error("Passenger profile transaction rollback failed", e1);
        }
    }
}
