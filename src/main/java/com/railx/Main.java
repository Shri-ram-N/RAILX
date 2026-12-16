package com.railx;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.config.ApplicationContext;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    public static void main(String[] args) {
        ApplicationContext context = new ApplicationContext();
        context.start();
    }
}