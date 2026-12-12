import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One paid bill that goes into the daily finance record. */
public class Bill {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String orderId;
    private String studentId;
    private String type;          // "Walk-in" or "Online"
    private LocalDateTime time;
    private double amount;

    public Bill(String orderId, String studentId, String type, LocalDateTime time, double amount) {
        this.orderId = orderId;
        this.studentId = studentId;
        this.type = type;
        this.time = time;
        this.amount = amount;
    }

    public String getOrderId() { return orderId; }
    public String getStudentId() { return studentId; }
    public String getType() { return type; }
    public LocalDateTime getTime() { return time; }
    public double getAmount() { return amount; }

    public String toString() {
        return String.format(Locale.US, "%s,%s,%s,%s,%.2f", orderId, studentId, type, time.format(FMT), amount);
    }

    public static Bill fromString(String str) {
        String[] p = str.split(",");
        if (p.length < 5) return null;
        return new Bill(p[0], p[1], p[2], LocalDateTime.parse(p[3], FMT), Double.parseDouble(p[4]));
    }
}
