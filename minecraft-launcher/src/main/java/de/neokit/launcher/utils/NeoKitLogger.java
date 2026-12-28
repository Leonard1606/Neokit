package de.neokit.launcher.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NeoKitLogger {
    private static final Logger LOGGER = LogManager.getLogger(NeoKitLogger.class);


    public static void init() {
        info("Logger initialized");
    }
    
    public static void info(String msg) {
        LOGGER.info(msg);
    }
    
    public static void warning(String msg) {
        LOGGER.warn(msg);
    }
    
    public static void error(String msg, Throwable t) {
        LOGGER.error(msg, t);
    }
    
    public static void error(String msg) {
        LOGGER.error(msg);
    }
    
    public static void debug(String msg) {
        LOGGER.debug(msg);
    }
}
