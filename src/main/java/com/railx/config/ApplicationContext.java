package com.railx.config;

import com.railx.dao.ApplicationSetupDAO;
import com.railx.dao.BerthDAO;
import com.railx.dao.BookingDAO;
import com.railx.dao.BookingPassengerDAO;
import com.railx.dao.CoachDAO;
import com.railx.dao.PassengerDAO;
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
import com.railx.dao.impl.MySQLPaymentDAO;
import com.railx.dao.impl.MySQLSeatAllocationDAO;
import com.railx.dao.impl.MySQLStationDAO;
import com.railx.dao.impl.MySQLTrainDAO;
import com.railx.dao.impl.MySQLTrainRunDAO;
import com.railx.dao.impl.MySQLUserDAO;
import com.railx.database.DatabaseConnectionManager;
import com.railx.database.JdbcTransactionManager;
import com.railx.database.TransactionManager;
import com.railx.presentation.cli.CLIApplication;
import com.railx.scheduler.BookingExpiryScheduler;
import com.railx.security.Argon2PasswordHasher;
import com.railx.service.auth.AuthService;
import com.railx.service.auth.SessionManager;
import com.railx.service.booking.BookingExpiryService;
import com.railx.service.booking.BookingService;
import com.railx.service.cancellation.CancellationService;
import com.railx.service.coach.CoachBerthManagementService;
import com.railx.service.fare.FareService;
import com.railx.service.fare.strategy.FareStrategy;
import com.railx.service.fare.strategy.PeakFareStrategy;
import com.railx.service.fare.strategy.StandardFareStrategy;
import com.railx.service.passenger.PassengerProfileService;
import com.railx.service.payment.MockPaymentGateway;
import com.railx.service.payment.PaymentService;
import com.railx.service.reservation.ReservationPromotionService;
import com.railx.service.station.StationService;
import com.railx.service.train.TrainRunService;
import com.railx.service.train.TrainService;
import com.railx.service.user.UserManagementService;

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

        FareStrategy standardFareStrategy = new StandardFareStrategy();
        FareStrategy peakFareStrategy = new PeakFareStrategy(standardFareStrategy);
        fareService = new FareService(standardFareStrategy, peakFareStrategy);

        reservationPromotionService = new ReservationPromotionService(bookingPassengerDAO, seatAllocationDAO);

        authService = new AuthService(userDAO, passengerDAO, new Argon2PasswordHasher(), sessionManager, transactionManager,applicationSetupDAO);
        trainService = new TrainService(connectionManager, trainDAO, sessionManager);
        stationService = new StationService(connectionManager, stationDAO, sessionManager);
        trainRunService = new TrainRunService(connectionManager, transactionManager, trainRunDAO, sessionManager);
        coachBerthManagementService = new CoachBerthManagementService(transactionManager, coachDAO, berthDAO, trainDAO, sessionManager);
        bookingService = new BookingService(trainDAO, transactionManager, passengerDAO, bookingPassengerDAO, bookingDAO, fareService, seatAllocationDAO, sessionManager);
        paymentService = new PaymentService(transactionManager, bookingDAO, paymentDAO, new MockPaymentGateway(), sessionManager);
        cancellationService = new CancellationService(transactionManager, bookingDAO, bookingPassengerDAO, seatAllocationDAO, reservationPromotionService, sessionManager);
        bookingExpiryService = new BookingExpiryService(transactionManager, bookingDAO, bookingPassengerDAO, seatAllocationDAO, reservationPromotionService);
        passengerProfileService = new PassengerProfileService(passengerDAO, transactionManager, sessionManager);
        userManagementService = new UserManagementService(userDAO, transactionManager, sessionManager);
    }

    public void start() {
        BookingExpiryScheduler scheduler = new BookingExpiryScheduler(bookingExpiryService);

        try {
            CLIApplication application = new CLIApplication(this);
            application.start(scheduler);
        } 
        finally {
            scheduler.stop();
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
}
