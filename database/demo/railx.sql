SET NAMES utf8mb4;

SET TIME_ZONE = '+00:00';

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `application_setup` (
  `id` tinyint NOT NULL,
  `admin_initialized` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  CONSTRAINT `chk_application_setup_id` CHECK ((`id` = 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO `application_setup` (`id`, `admin_initialized`) VALUES (1, FALSE);

CREATE TABLE IF NOT EXISTS `stations` (
  `station_id` bigint NOT NULL AUTO_INCREMENT,
  `station_code` varchar(10) NOT NULL,
  `station_name` varchar(120) NOT NULL,
  `city` varchar(100) NOT NULL,
  `status` enum('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`station_id`),
  UNIQUE KEY `stations_station_code_unique` (`station_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `trains` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `train_number` varchar(10) NOT NULL,
  `train_name` varchar(120) NOT NULL,
  `train_type` varchar(50) DEFAULT NULL,
  `status` enum('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`id`),
  UNIQUE KEY `trains_train_number_unique` (`train_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(150) NOT NULL,
  `hashed_password` varchar(255) NOT NULL,
  `role` enum('PASSENGER','ADMIN') NOT NULL DEFAULT 'PASSENGER',
  `status` enum('ACTIVE','BLOCKED') NOT NULL DEFAULT 'ACTIVE',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `users_email_unique` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `train_runs` (
  `train_run_id` bigint NOT NULL AUTO_INCREMENT,
  `train_id` bigint NOT NULL,
  `journey_date` date NOT NULL,
  `arrival_datetime` datetime NOT NULL,
  `departure_datetime` datetime NOT NULL,
  `status` enum('SCHEDULED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'SCHEDULED',
  `source_station_id` bigint NOT NULL,
  `destination_station_id` bigint NOT NULL,
  PRIMARY KEY (`train_run_id`),
  UNIQUE KEY `train_runs_train_id_journey_date_unique` (`train_id`,`journey_date`),
  KEY `train_runs_journey_date_status_index` (`journey_date`,`status`),
  KEY `train_runs_source_station_id_foreign` (`source_station_id`),
  KEY `train_runs_destination_station_id_foreign` (`destination_station_id`),
  CONSTRAINT `train_runs_destination_station_id_foreign` FOREIGN KEY (`destination_station_id`) REFERENCES `stations` (`station_id`),
  CONSTRAINT `train_runs_source_station_id_foreign` FOREIGN KEY (`source_station_id`) REFERENCES `stations` (`station_id`),
  CONSTRAINT `train_runs_train_id_foreign` FOREIGN KEY (`train_id`) REFERENCES `trains` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `train_stops` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `train_run_id` bigint NOT NULL,
  `station_id` bigint NOT NULL,
  `stop_sequence` int NOT NULL,
  `arrival_time` time DEFAULT NULL,
  `departure_time` time DEFAULT NULL,
  `day_offset` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `train_stops_train_run_id_stop_sequence_unique` (`train_run_id`,`stop_sequence`),
  UNIQUE KEY `train_stops_train_run_id_station_id_unique` (`train_run_id`,`station_id`),
  KEY `train_stops_station_id_index` (`station_id`),
  CONSTRAINT `train_stops_station_id_foreign` FOREIGN KEY (`station_id`) REFERENCES `stations` (`station_id`),
  CONSTRAINT `train_stops_train_run_id_foreign` FOREIGN KEY (`train_run_id`) REFERENCES `train_runs` (`train_run_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `coaches` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `train_id` bigint NOT NULL,
  `coach_number` varchar(10) NOT NULL,
  `class_type` enum('SL','THREE_AC','TWO_AC','FIRST_AC','SECOND_SITTING') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `coaches_train_id_coach_number_unique` (`train_id`,`coach_number`),
  CONSTRAINT `coaches_train_id_foreign` FOREIGN KEY (`train_id`) REFERENCES `trains` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `passenger_profiles` (
  `passenger_profile_id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `full_name` varchar(120) NOT NULL,
  `gender` enum('MALE','FEMALE','OTHER') NOT NULL,
  `phone` varchar(15) DEFAULT NULL,
  `date_of_birth` date NOT NULL,
  PRIMARY KEY (`passenger_profile_id`),
  KEY `passenger_profiles_user_id_index` (`user_id`),
  CONSTRAINT `passenger_profiles_user_id_foreign` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `bookings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `pnr` varchar(20) NOT NULL,
  `user_id` bigint NOT NULL,
  `train_run_id` bigint NOT NULL,
  `source_stop_id` bigint NOT NULL,
  `destination_stop_id` bigint NOT NULL,
  `travel_class` enum('SL','THREE_AC','TWO_AC','FIRST_AC','SECOND_SITTING') NOT NULL,
  `booking_status` enum('PENDING_PAYMENT','CONFIRMED','PARTIALLY_CANCELLED','CANCELLED','EXPIRED') NOT NULL DEFAULT 'PENDING_PAYMENT',
  `payment_status` enum('PENDING','SUCCESS','FAILED') NOT NULL DEFAULT 'PENDING',
  `total_fare` decimal(10,2) NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `payment_deadline` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `bookings_pnr_unique` (`pnr`),
  KEY `bookings_user_id_index` (`user_id`),
  KEY `bookings_train_run_id_index` (`train_run_id`),
  KEY `bookings_source_stop_id_foreign` (`source_stop_id`),
  KEY `bookings_destination_stop_id_foreign` (`destination_stop_id`),
  KEY `idx_bookings_expiry` (`booking_status`,`payment_deadline`),
  KEY `idx_booking_expiry` (`booking_status`,`payment_deadline`,`id`),
  CONSTRAINT `bookings_destination_stop_id_foreign` FOREIGN KEY (`destination_stop_id`) REFERENCES `train_stops` (`id`),
  CONSTRAINT `bookings_source_stop_id_foreign` FOREIGN KEY (`source_stop_id`) REFERENCES `train_stops` (`id`),
  CONSTRAINT `bookings_train_run_id_foreign` FOREIGN KEY (`train_run_id`) REFERENCES `train_runs` (`train_run_id`),
  CONSTRAINT `bookings_user_id_foreign` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `berths` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `coach_id` bigint NOT NULL,
  `berth_number` int NOT NULL,
  `berth_type` enum('LOWER','MIDDLE','UPPER','SIDE_LOWER','SIDE_UPPER','SEAT') NOT NULL,
  `rac_eligible` tinyint(1) NOT NULL DEFAULT '0',
  `rac_capacity` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `berths_coach_id_berth_number_unique` (`coach_id`,`berth_number`),
  CONSTRAINT `berths_coach_id_foreign` FOREIGN KEY (`coach_id`) REFERENCES `coaches` (`id`),
  CONSTRAINT `chk_berths_rac_capacity` CHECK ((((`rac_eligible` = false) and (`rac_capacity` = 0)) or ((`rac_eligible` = true) and (`rac_capacity` > 0))))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `booking_passengers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `passenger_profile_id` bigint DEFAULT NULL,
  `passenger_name` varchar(120) NOT NULL,
  `passenger_age` int NOT NULL,
  `passenger_gender` enum('MALE','FEMALE','OTHER') NOT NULL,
  `reservation_status` enum('CONFIRMED','RAC','WAITLISTED','CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
  `queue_position` int DEFAULT NULL,
  `fare` decimal(10,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `booking_passengers_booking_id_index` (`booking_id`),
  KEY `booking_passengers_passenger_profile_id_foreign` (`passenger_profile_id`),
  CONSTRAINT `booking_passengers_booking_id_foreign` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`id`),
  CONSTRAINT `booking_passengers_passenger_profile_id_foreign` FOREIGN KEY (`passenger_profile_id`) REFERENCES `passenger_profiles` (`passenger_profile_id`) ON DELETE SET NULL,
  CONSTRAINT `chk_booking_passengers_queue_position` CHECK ((((`reservation_status` = _utf8mb4'WAITLISTED') and (`queue_position` is not null) and (`queue_position` > 0)) or ((`reservation_status` <> _utf8mb4'WAITLISTED') and (`queue_position` is null))))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `payments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_id` bigint NOT NULL,
  `transaction_reference` varchar(50) NOT NULL,
  `idempotency_key` varchar(64) NOT NULL,
  `payment_method` enum('UPI','CARD','NET_BANKING','WALLET') NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `payment_status` enum('PENDING','SUCCESS','FAILED') NOT NULL DEFAULT 'PENDING',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `payments_transaction_reference_unique` (`transaction_reference`),
  UNIQUE KEY `payments_idempotency_key_unique` (`idempotency_key`),
  KEY `payments_booking_id_index` (`booking_id`),
  CONSTRAINT `payments_booking_id_foreign` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`id`),
  CONSTRAINT `chk_payments_amount` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `seat_allocations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `booking_passenger_id` bigint NOT NULL,
  `train_run_id` bigint NOT NULL,
  `berth_id` bigint NOT NULL,
  `allocation_type` enum('CONFIRMED','RAC') NOT NULL DEFAULT 'CONFIRMED',
  `rac_position` tinyint DEFAULT NULL,
  `from_sequence` int NOT NULL,
  `to_sequence` int NOT NULL,
  `status` enum('ACTIVE','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
  PRIMARY KEY (`id`),
  KEY `train_run_id_berth_id_status_from_sequence_to_sequence_index` (`train_run_id`,`berth_id`,`status`,`from_sequence`,`to_sequence`),
  KEY `seat_allocations_booking_passenger_id_foreign` (`booking_passenger_id`),
  KEY `seat_allocations_berth_id_foreign` (`berth_id`),
  CONSTRAINT `seat_allocations_berth_id_foreign` FOREIGN KEY (`berth_id`) REFERENCES `berths` (`id`),
  CONSTRAINT `seat_allocations_booking_passenger_id_foreign` FOREIGN KEY (`booking_passenger_id`) REFERENCES `booking_passengers` (`id`),
  CONSTRAINT `seat_allocations_train_run_id_foreign` FOREIGN KEY (`train_run_id`) REFERENCES `train_runs` (`train_run_id`),
  CONSTRAINT `chk_seat_allocations_rac_position` CHECK ((((`allocation_type` = _utf8mb4'CONFIRMED') and (`rac_position` is null)) or ((`allocation_type` = _utf8mb4'RAC') and (`rac_position` is not null) and (`rac_position` > 0)))),
  CONSTRAINT `chk_seat_allocations_valid_segment` CHECK ((`from_sequence` < `to_sequence`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `password_reset_otps` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `otp_hash` varchar(255) NOT NULL,
  `expires_at` timestamp NOT NULL,
  `attempts` int NOT NULL DEFAULT '0',
  `verified` tinyint(1) NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_password_reset_user` (`user_id`),
  CONSTRAINT `fk_password_reset_user`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET FOREIGN_KEY_CHECKS = 1;
