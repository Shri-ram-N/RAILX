package com.railx.config;

import com.railx.dao.ApplicationSetupDAO;
import com.railx.dao.BerthDAO;
import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.CoachDAO;
import com.railx.dao.PassengerDAO;
import com.railx.dao.PasswordResetDAO;
import com.railx.dao.PaymentDAO;
import com.railx.dao.SeatAllocationDAO;
import com.railx.dao.StationDAO;
import com.railx.dao.TrainDAO;
import com.railx.dao.TrainRunDAO;
import com.railx.dao.UserDAO;
import com.railx.dao.impl.MySQLApplicationSetupDAO;
import com.railx.dao.impl.MySQLBerthDAO;
import com.railx.dao.impl.MySQLBookingDAO;
import com.railx.dao.impl.MySQLBookingPassengerDAO;
import com.railx.dao.impl.MySQLCoachDAO;
import com.railx.dao.impl.MySQLPassengerDAO;
import com.railx.dao.impl.MySQLPasswordResetDAO;
import com.railx.dao.impl.MySQLPaymentDAO;
import com.railx.dao.impl.MySQLSeatAllocationDAO;
import com.railx.dao.impl.MySQLStationDAO;
import com.railx.dao.impl.MySQLTrainDAO;
import com.railx.dao.impl.MySQLTrainRunDAO;
import com.railx.dao.impl.MySQLUserDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.database.JdbcTransactionManager;
import com.railx.database.TransactionManager;
import com.railx.event.ApplicationEventPublisher;
import com.railx.event.EventExecutor;
import com.railx.event.booking.BookingCreatedEvent;
import com.railx.event.listener.EmailNotificationListener;
import com.railx.event.listener.PaymentNotificationListener;
import com.railx.event.payment.PaymentProcessedEvent;
import com.railx.presentation.cli.CLIApplication;
import com.railx.scheduler.BookingExpiryScheduler;
import com.railx.security.Argon2PasswordHasher;
import com.railx.security.PasswordHasher;
import com.railx.service.auth.AuthService;
import com.railx.service.auth.PasswordResetService;
import com.railx.service.auth.SessionManager;
import com.railx.service.booking.BookingExpiryService;
import com.railx.service.booking.BookingService;
import com.railx.service.cancellation.CancellationService;
import com.railx.service.coach.CoachBerthManagementService;
import com.railx.service.email.EmailService;
import com.railx.service.fare.FareService;
import com.railx.service.fare.strategy.FareStrategy;
import com.railx.service.fare.strategy.PeakFareStrategy;
import com.railx.service.fare.strategy.StandardFareStrategy;
import com.railx.service.passenger.PassengerProfileService;
import com.railx.service.payment.MockPaymentGateway;
import com.railx.service.payment.PaymentService;
import com.railx.service.reservation.ReservationPromotionService;
import com.railx.service.station.StationService;
import com.railx.service.train.ConnectingJourneyService;
import com.railx.service.train.TrainRunService;
import com.railx.service.train.TrainService;
import com.railx.service.user.UserManagementService;

import io.github.cdimascio.dotenv.Dotenv;

public class ApplicationContext {
    private final DatabaseConnectionManager connectionManager;
    private final JdbcTransactionManager transactionManager;
    private final SessionManager sessionManager;

    private final UserDAO userDAO;
    private final TrainDAO trainDAO;
    private final StationDAO stationDAO;
    private final TrainRunDAO trainRunDAO;
    private final BookingDAO bookingDAO;
    private final BookingPassengerDAO bookingPassengerDAO;
    private final PassengerDAO passengerDAO;
    private final PaymentDAO paymentDAO;
    private final SeatAllocationDAO seatAllocationDAO;
    private final CoachDAO coachDAO;
    private final BerthDAO berthDAO;

    private final AuthService authService;
    private final EmailService emailService;
    private final TrainService trainService;
    private final StationService stationService;
    private final TrainRunService trainRunService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final CancellationService cancellationService;
    private final CoachBerthManagementService coachBerthManagementService;
    private final FareService fareService;
    private final ReservationPromotionService reservationPromotionService;
    private final BookingExpiryService bookingExpiryService;
    private final PassengerProfileService passengerProfileService;
    private final ApplicationSetupDAO applicationSetupDAO;
    private final UserManagementService userManagementService;
    private final PasswordResetDAO passwordResetDAO;
    private final PasswordHasher passwordHasher;
    private final PasswordResetService passwordResetService;
    private final EventExecutor eventExecutor;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final ConnectingJourneyService connectingJourneyService;

    public ApplicationContext() {
        connectionManager = new DatabaseConnectionManager();
        transactionManager = new JdbcTransactionManager(connectionManager);
        sessionManager = new SessionManager();
        userDAO = new MySQLUserDAO(connectionManager);
        applicationSetupDAO = new MySQLApplicationSetupDAO();
        trainDAO = new MySQLTrainDAO();
        stationDAO = new MySQLStationDAO();
        trainRunDAO = new MySQLTrainRunDAO();
        bookingDAO = new MySQLBookingDAO();
        bookingPassengerDAO = new MySQLBookingPassengerDAO();
        passengerDAO = new MySQLPassengerDAO();
        paymentDAO = new MySQLPaymentDAO();
        seatAllocationDAO = new MySQLSeatAllocationDAO();
        coachDAO = new MySQLCoachDAO();
        berthDAO = new MySQLBerthDAO();
        passwordResetDAO = new MySQLPasswordResetDAO();
        passwordHasher = new Argon2PasswordHasher();
        eventExecutor = new EventExecutor();
        applicationEventPublisher = new ApplicationEventPublisher(eventExecutor);

        Dotenv dotenv = Dotenv.configure().directory(".").filename(".env").load();

        String smtpHost = dotenv.get("SMTP_HOST");
        String smtpPort = dotenv.get("SMTP_PORT");
        String smtpUsername = dotenv.get("SMTP_USERNAME");
        String smtpPassword = dotenv.get("SMTP_PASSWORD");
        String smtpFrom = dotenv.get("SMTP_FROM");

        if (smtpHost == null || smtpHost.isBlank() || smtpPort == null || smtpPort.isBlank()|| smtpUsername == null || smtpUsername.isBlank()|| smtpPassword == null || smtpPassword.isBlank()|| smtpFrom == null || smtpFrom.isBlank()) throw new IllegalStateException("SMTP configuration is incomplete in .env");
        emailService = new EmailService(smtpHost, Integer.parseInt(smtpPort), smtpUsername, smtpPassword, smtpFrom);
        applicationEventPublisher.register(BookingCreatedEvent.class,new EmailNotificationListener(connectionManager, bookingDAO, bookingPassengerDAO, userDAO, emailService));
        applicationEventPublisher.register(PaymentProcessedEvent.class,new PaymentNotificationListener(emailService, userDAO, connectionManager));

        FareStrategy standardFareStrategy = new StandardFareStrategy();
        FareStrategy peakFareStrategy = new PeakFareStrategy(standardFareStrategy);
        fareService = new FareService(standardFareStrategy, peakFareStrategy);

        reservationPromotionService = new ReservationPromotionService(bookingPassengerDAO, seatAllocationDAO);

        authService = new AuthService(userDAO, passengerDAO, passwordHasher, sessionManager, transactionManager, applicationSetupDAO);
        trainService = new TrainService(connectionManager, trainDAO, sessionManager);
        stationService = new StationService(connectionManager, stationDAO, sessionManager);
        trainRunService = new TrainRunService(connectionManager, transactionManager, trainRunDAO, sessionManager);
        coachBerthManagementService = new CoachBerthManagementService(transactionManager, coachDAO, berthDAO, trainDAO, sessionManager);
        bookingService = new BookingService(trainDAO, transactionManager, passengerDAO, bookingPassengerDAO, bookingDAO, fareService, seatAllocationDAO, sessionManager, applicationEventPublisher);
        paymentService = new PaymentService(transactionManager, bookingDAO, paymentDAO, new MockPaymentGateway(), sessionManager, applicationEventPublisher);
        cancellationService = new CancellationService(transactionManager, bookingDAO, bookingPassengerDAO, seatAllocationDAO, reservationPromotionService, sessionManager);
        bookingExpiryService = new BookingExpiryService(transactionManager, bookingDAO, bookingPassengerDAO, seatAllocationDAO, reservationPromotionService);
        passengerProfileService = new PassengerProfileService(passengerDAO, transactionManager, sessionManager);
        userManagementService = new UserManagementService(userDAO, transactionManager, sessionManager);
        passwordResetService = new PasswordResetService(userDAO, passwordResetDAO, passwordHasher, emailService, transactionManager);
        connectingJourneyService = new ConnectingJourneyService(trainService, stationService);
    }

    public void start() {
        BookingExpiryScheduler scheduler = new BookingExpiryScheduler(bookingExpiryService);

        try {
            CLIApplication application = new CLIApplication(this);
            application.start(scheduler);
        } 
        finally {
            scheduler.stop();
            eventExecutor.close();
        }
    }

    public DatabaseConnectionManager getConnectionManager() {
        return connectionManager;
    }

    public TransactionManager getTransactionManager() {
        return transactionManager;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public TrainService getTrainService() {
        return trainService;
    }

    public StationService getStationService() {
        return stationService;
    }

    public TrainRunService getTrainRunService() {
        return trainRunService;
    }

    public BookingService getBookingService() {
        return bookingService;
    }

    public PaymentService getPaymentService() {
        return paymentService;
    }

    public CancellationService getCancellationService() {
        return cancellationService;
    }

    public CoachBerthManagementService getCoachBerthManagementService() {
        return coachBerthManagementService;
    }

    public FareService getFareService() {
        return fareService;
    }

    public ReservationPromotionService getReservationPromotionService() {
        return reservationPromotionService;
    }

    public BookingExpiryService getBookingExpiryService() {
        return bookingExpiryService;
    }

    public PassengerProfileService getPassengerProfileService() {
        return passengerProfileService;
    }

    public UserManagementService getUserManagementService() {
        return userManagementService;
    }

    public EmailService getEmailService() {
        return emailService;
    }

    public PasswordResetService getPasswordResetService() {
        return passwordResetService;
    }

    public ConnectingJourneyService getConnectingJourneyService() {
        return connectingJourneyService;
    }
}
