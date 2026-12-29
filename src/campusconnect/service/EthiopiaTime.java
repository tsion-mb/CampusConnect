package campusconnect.service;

import campusconnect.i18n.I18n;
import java.time.*;

/** Ethiopian local time, independent of the computer's time zone setting. */
public final class EthiopiaTime {
    /** Time zone of the campus. */
    public static final ZoneId ZONE = ZoneId.of("Africa/Addis_Ababa");

    private EthiopiaTime() { }

    /**
     * Returns the current date and time in Addis Ababa.
     *
     * @return the current date and time in Addis Ababa
     */
    public static ZonedDateTime now() { return ZonedDateTime.now(ZONE); }

    /**
     * Chooses the greeting.
     *
     * @param clock source of the current instant (its own zone is ignored)
     * @return the greeting for that instant in Addis Ababa
     */
    public static String greeting(Clock clock) {
        int hour = clock.instant().atZone(ZONE).getHour();
        return I18n.t(hour >= 5 && hour < 12 ? "greet.morning" : hour >= 12 && hour < 17 ? "greet.afternoon" : "greet.evening");
    }
}
