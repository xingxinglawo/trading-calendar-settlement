import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.*;
import java.io.IOException;

public class MarketCalendar {
    record Day(String market, LocalDate date) {}
    private final Map<Day,Boolean> overrides;

    private MarketCalendar(Map<Day,Boolean> overrides) {
        this.overrides=Map.copyOf(overrides);
    }

    static MarketCalendar load(Path source) throws IOException {
        var overrides=new HashMap<Day,Boolean>();
        for (String line:Files.readAllLines(source).stream().skip(1).toList()) {
            String[] columns=line.split(",",-1);
            if (columns.length!=3 || columns[0].isBlank() || !Set.of("open","closed").contains(columns[2]))
                throw new IllegalArgumentException("Invalid calendar row: "+line);
            var day=new Day(columns[0],LocalDate.parse(columns[1]));
            if (overrides.putIfAbsent(day,columns[2].equals("open"))!=null)
                throw new IllegalArgumentException("Duplicate calendar date: "+day);
        }
        return new MarketCalendar(overrides);
    }

    boolean isOpen(String market,LocalDate date) {
        boolean weekday=date.getDayOfWeek()!=DayOfWeek.SATURDAY && date.getDayOfWeek()!=DayOfWeek.SUNDAY;
        return overrides.getOrDefault(new Day(market,date),weekday);
    }

    List<LocalDate> settlementPath(String market, LocalDate tradeDate, int lag) {
        if (market.isBlank() || lag<0 || lag>10 || !isOpen(market,tradeDate))
            throw new IllegalArgumentException("Invalid market, settlement lag or closed trading date");
        List<LocalDate> calculated=new ArrayList<>();
        var day=tradeDate;
        for (int visited=0;calculated.size()<lag && visited<90;visited++) {
            day=day.plusDays(1);
            if (isOpen(market,day)) calculated.add(day);
        }
        if (calculated.size()!=lag) throw new IllegalArgumentException("Calendar contains too few open days");
        return List.copyOf(calculated);
    }

    public static void main(String[] args) throws IOException {
        var calendar=load(Path.of("calendar.csv"));
        LocalDate date=LocalDate.parse(args[1]);
        var days=calendar.settlementPath(args[0],date,Integer.parseInt(args[2]));
        System.out.println("countedTradingDays="+days);
        System.out.println("settlement="+(days.isEmpty()?date:days.get(days.size()-1)));
    }
}
