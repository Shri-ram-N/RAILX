package com.railx;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    public static void main(String[] args) {
        logger.info("RAILX application started.");
        logger.warn("This is a warning test.");
        logger.error("This is an error test.");
    }
}