import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Finance segment: keeps every bill of the current day, and when the admin
 * ends the day the total income is saved to the daily income history and a
 * new day starts.
 *
 * Files:  bills_today.txt  (first line = day start, then one bill per line)
 *         daily_income.txt (one finished day per line)
 */
public class Finance {
    private static final String BILLS_FILE = "bills_today.txt";
    private static final String DAYS_FILE = "daily_income.txt";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static ArrayList<Bill> todayBills = new ArrayList<>();
    private static ArrayList<DaySummary> history = new ArrayList<>();
    private static LocalDateTime dayStart = LocalDateTime.now();

    /** Income record of one finished day. */
    public static class DaySummary {
        private final LocalDateTime start;
        private final LocalDateTime end;
        private final int orders;
        private final double income;

        public DaySummary(LocalDateTime start, LocalDateTime end, int orders, double income) {
            this.start = start;
            this.end = end;
            this.orders = orders;
            this.income = income;
        }

        public LocalDateTime getStart() { return start; }
        public LocalDateTime getEnd() { return end; }
        public int getOrders() { return orders; }
        public double getIncome() { return income; }

        public String toString() {
            return String.format(Locale.US, "%s,%s,%d,%.2f", start.format(FMT), end.format(FMT), orders, income);
        }

        public static DaySummary fromString(String str) {
            String[] p = str.split(",");
            if (p.length < 4) return null;
            return new DaySummary(LocalDateTime.parse(p[0], FMT), LocalDateTime.parse(p[1], FMT),
                    Integer.parseInt(p[2]), Double.parseDouble(p[3]));
        }
    }

    // ------------------------------------------------------------------
    public static ArrayList<Bill> getTodayBills() { return todayBills; }
    public static ArrayList<DaySummary> getHistory() { return history; }
    public static LocalDateTime getDayStart() { return dayStart; }

    public static double getTodayTotal() {
        double t = 0;
        for (Bill b : todayBills) t += b.getAmount();
        return t;
    }

    public static double getAllTimeTotal() {
        double t = getTodayTotal();
        for (DaySummary d : history) t += d.getIncome();
        return t;
    }

    /** Adds the bill of a paid order to today's finance record and saves it. */
    public static void recordBill(Order order, String type) {
        todayBills.add(new Bill(order.getOrderId(), order.getStrudentId(), type,
                LocalDateTime.now(), order.getTotalAmount()));
        save();
    }

    /** Ends the day: saves the day's income to the history and starts a new day. */
    public static DaySummary endDay() {
        LocalDateTime end = LocalDateTime.now();
        DaySummary summary = new DaySummary(dayStart, end, todayBills.size(), getTodayTotal());
        history.add(summary);
        todayBills = new ArrayList<>();
        dayStart = end;
        save();
        return summary;
    }

    // ------------------------------------------------------------------
    public static void save() {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(BILLS_FILE))) {
            w.write("DAYSTART," + dayStart.format(FMT));
            w.newLine();
            for (Bill b : todayBills) {
                w.write(b.toString());
                w.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error saving today's bills: " + e.getMessage());
        }

        try (BufferedWriter w = new BufferedWriter(new FileWriter(DAYS_FILE))) {
            for (DaySummary d : history) {
                w.write(d.toString());
                w.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error saving daily income: " + e.getMessage());
        }
    }

    public static void load() {
        todayBills = new ArrayList<>();
        history = new ArrayList<>();
        dayStart = LocalDateTime.now();

        try (BufferedReader r = new BufferedReader(new FileReader(BILLS_FILE))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                if (line.startsWith("DAYSTART,")) {
                    dayStart = LocalDateTime.parse(line.substring(9).trim(), FMT);
                } else {
                    Bill b = Bill.fromString(line);
                    if (b != null) todayBills.add(b);
                }
            }
            System.out.println("Today's bills loaded: " + todayBills.size());
        } catch (Exception e) {
            System.out.println("No bills file found. A new day starts now.");
        }

        try (BufferedReader r = new BufferedReader(new FileReader(DAYS_FILE))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                DaySummary d = DaySummary.fromString(line);
                if (d != null) history.add(d);
            }
            System.out.println("Daily income history loaded: " + history.size() + " days.");
        } catch (Exception e) {
            System.out.println("No daily income history yet.");
        }
    }
}
