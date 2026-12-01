import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class VerifyCalendar {
    static LocalDate day(String value) { return LocalDate.parse("2026-"+value); }

    public static void main(String[] args) throws Exception {
        var calendar=MarketCalendar.load(Path.of("calendar.csv"));
        var first=calendar.settlementPath("DEMO",day("11-27"),2);
        if (!first.equals(List.of(day("12-01"),day("12-03"))))
            throw new AssertionError(first);
        var saturday=calendar.settlementPath("DEMO",day("12-04"),1);
        if (!saturday.equals(List.of(day("12-05"))))
            throw new AssertionError(saturday);
        if (!calendar.settlementPath("ALT",day("11-30"),1).equals(List.of(day("12-02"))))
            throw new AssertionError("Market rules leaked");
        if (!calendar.settlementPath("ALT",day("11-30"),0).isEmpty())
            throw new AssertionError("T+0 should keep the original date");
        try {
            calendar.settlementPath("DEMO",day("11-30"),1);
            throw new AssertionError("Closed trade date accepted");
        } catch (IllegalArgumentException expected) {
            System.out.println("PASS: weekend and two closures skipped; special Saturday open; two markets isolated; closed start rejected");
        }
    }
}
