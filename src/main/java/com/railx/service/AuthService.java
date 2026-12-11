package com.railx.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.dao.PassengerDAO;
import com.railx.dao.UserDAO;
import com.railx.database.TransactionManager;
import com.railx.dto.RegisterRequestDTO;
import com.railx.model.PassengerProfile;
import com.railx.model.User;
import com.railx.model.enums.UserRole;
import com.railx.model.enums.UserStatus;

public class AuthService {
    private final UserDAO userDao;
    private final PassengerDAO passengerDao;
    private final PasswordHasher passwordHasher;
    private final SessionManager sessionManager;
    private final TransactionManager transactionManager;
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    public AuthService(UserDAO userDao, PassengerDAO passengerDao, PasswordHasher passwordHasher, SessionManager sessionManager, TransactionManager transactionManager) {
        this.userDao = userDao;
        this.passengerDao = passengerDao;
        this.passwordHasher = passwordHasher;
        this.sessionManager = sessionManager;
        this.transactionManager = transactionManager;
    }

    public void register(RegisterRequestDTO registerRequestDTO) throws SQLException{
        validateRegistration(registerRequestDTO);

        String email = registerRequestDTO.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userDao.findUserByEmail(email) != null) throw new IllegalArgumentException("Email is already registered.");
        logger.info("Passenger registration started for email: {}", email);
        String hashedPassword = passwordHasher.hash(registerRequestDTO.getPassword());

        User user = new User();
        user.setEmail(email);
        user.setHashedPassword(hashedPassword);
        user.setRole(UserRole.PASSENGER);
        user.setStatus(UserStatus.ACTIVE);

        try (Connection con = transactionManager.begin()) {
            try {
                User correctUser = userDao.saveUser(con, user);

                PassengerProfile passengerProfile = new PassengerProfile();
                passengerProfile.setUserId(correctUser.getId());
                passengerProfile.setFullName(registerRequestDTO.getFullName().trim());
                passengerProfile.setDateOfBirth(registerRequestDTO.getDateOfBirth());
                passengerProfile.setGender(registerRequestDTO.getGender());
                passengerProfile.setPhone(registerRequestDTO.getPhone() != null ? registerRequestDTO.getPhone().trim() : null);

                passengerDao.saveProfile(con, passengerProfile);
                transactionManager.commit(con);
                logger.info("Passenger registered successfully. User ID: {}", user.getId());
            } 
            catch (SQLException | RuntimeException e) {
                logger.error("Passenger registration failed for email: {}", email, e);
                try {
                    transactionManager.rollback(con);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }
                throw e;
            }
        }
    }

    public void login(String email, String password) throws SQLException {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Email cannot be empty.");
        if (password == null || password.isBlank()) throw new IllegalArgumentException("Password cannot be empty.");
        email = email.trim().toLowerCase(Locale.ROOT);

        User user = userDao.findUserByEmail(email);
        if (user == null) throw new IllegalArgumentException("Invalid email or password.");

        boolean isCorrectPassword = passwordHasher.verify(password, user.getHashedPassword());
        if (!isCorrectPassword) throw new IllegalArgumentException("Invalid email or password.");

        if (user.getStatus() != UserStatus.ACTIVE) throw new IllegalStateException("Your account is blocked. Contact the admin.");
        sessionManager.startSession(user);
        logger.info("Login successful. User ID: {}", user.getId());
    }

    public void logout(){
        User user = sessionManager.getCurrentUser();
        if (user == null) throw new IllegalStateException("No user is currently logged in.");

        Long userId = user.getId();
        logger.info("User logged out. User ID: {}", userId);

        sessionManager.endSession();
    }

    public void bootstrapAdmin(String email, String password) throws SQLException {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Email cannot be empty.");
        if (email.length() > 150) throw new IllegalArgumentException("Email cannot exceed 150 characters.");
        if (password == null || password.isBlank()) throw new IllegalArgumentException("Password cannot be empty.");
        if (password.length() < 8 || password.length() > 128) throw new IllegalArgumentException("Password must contain 8 to 128 characters.");

        email = email.trim().toLowerCase(Locale.ROOT);

        try (Connection con = transactionManager.begin()) {
            try {
                if (userDao.existsByRole(con, UserRole.ADMIN)) throw new IllegalStateException("An admin already exists.");
                if (userDao.findUserByEmail(con, email) != null) throw new IllegalArgumentException("Email is already registered.");

                String hashedPassword = passwordHasher.hash(password);
                User user = new User();
                user.setEmail(email);
                user.setHashedPassword(hashedPassword);
                user.setRole(UserRole.ADMIN);
                user.setStatus(UserStatus.ACTIVE);

                userDao.saveUser(con, user);
                transactionManager.commit(con);
                logger.info("Initial admin created successfully. User ID: {}", user.getId());
            } 
            catch (SQLException | RuntimeException e) {
                try {
                    transactionManager.rollback(con);
                } 
                catch (SQLException e1) {
                    e.addSuppressed(e1);
                }

                logger.error("Admin bootstrap failed for email: {}", email, e);
                throw e;
            }
        }
    }
    
    private void validateRegistration(RegisterRequestDTO request) {
        if (request == null) throw new IllegalArgumentException("Registration request cannot be null.");
        if (request.getEmail() == null || request.getEmail().isBlank()) throw new IllegalArgumentException("Email cannot be empty.");
        if (request.getEmail().trim().length() > 150) throw new IllegalArgumentException("Email cannot exceed 150 characters.");
        if (request.getPassword() == null || request.getPassword().isBlank()) throw new IllegalArgumentException("Password cannot be empty.");
        if (request.getPassword().length() < 8 || request.getPassword().length() > 128) throw new IllegalArgumentException("Password must contain 8 to 128 characters.");
        if (request.getFullName() == null || request.getFullName().isBlank()) throw new IllegalArgumentException("Full name cannot be empty.");
        if (request.getFullName().trim().length() > 120) throw new IllegalArgumentException("Full name cannot exceed 120 characters.");
        if (request.getDateOfBirth() == null || request.getDateOfBirth().isAfter(LocalDate.now()) || request.getDateOfBirth().isBefore(LocalDate.now().minusYears(120))) throw new IllegalArgumentException("Enter a valid date of birth.");
        if (request.getGender() == null) throw new IllegalArgumentException("Gender must be selected.");
        if (request.getPhone() != null && !request.getPhone().isBlank() && (request.getPhone().trim().length() > 15)) throw new IllegalArgumentException("Enter a valid phone number.");
    }
}
