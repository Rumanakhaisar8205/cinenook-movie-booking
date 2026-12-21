package com.cinenook.service;
import java.time.*;
public final class ClockUtil {
    public static final ZoneId CINEMA_ZONE=ZoneId.of("Asia/Kolkata");
    private ClockUtil(){}
    public static LocalDateTime now(){return LocalDateTime.now(CINEMA_ZONE);}
}
