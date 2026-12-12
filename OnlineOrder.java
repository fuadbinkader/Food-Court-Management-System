import java.util.ArrayList;
import java.util.Locale;

/** An order placed online: waits for the admin, then is delivered by a driver. */
public class OnlineOrder {
    public enum Status { PENDING, ON_THE_WAY, DELIVERED }

    private Order order;
    private String customerName;
    private String address;
    private Status status;
    private String driver = "-";
    private double distanceKm = 0;
    private long dispatchMillis = 0;
    private long travelMillis = 0;

    public OnlineOrder(Order order, String customerName, String address) {
        this.order = order;
        this.customerName = clean(customerName);
        this.address = clean(address);
        this.status = Status.PENDING;
    }

    // '|' and ',' are used in the save files
    private static String clean(String s) {
        return s.replace("|", " ").replace(",", " ").trim();
    }

    public Order getOrder() { return order; }
    public String getCustomerName() { return customerName; }
    public String getAddress() { return address; }
    public Status getStatus() { return status; }
    public String getDriver() { return driver; }
    public double getDistanceKm() { return distanceKm; }

    /** Admin pressed "Finish Order": a driver picks it up and the trip starts. */
    public void dispatch(String driver, double distanceKm, long travelMillis) {
        this.driver = driver;
        this.distanceKm = distanceKm;
        this.travelMillis = travelMillis;
        this.dispatchMillis = System.currentTimeMillis();
        this.status = Status.ON_THE_WAY;
    }

    public void markDelivered() {
        this.status = Status.DELIVERED;
    }

    public long remainingMillis() {
        if (status == Status.DELIVERED) return 0;
        if (status == Status.PENDING) return travelMillis;
        long elapsed = System.currentTimeMillis() - dispatchMillis;
        return Math.max(0, travelMillis - elapsed);
    }

    public double remainingKm() {
        if (status == Status.DELIVERED) return 0;
        if (status == Status.PENDING || travelMillis == 0) return distanceKm;
        return distanceKm * remainingMillis() / (double) travelMillis;
    }

    /** 0.0 (just left) to 1.0 (arrived) */
    public double progress() {
        if (status == Status.DELIVERED) return 1.0;
        if (status == Status.PENDING || travelMillis == 0) return 0.0;
        return 1.0 - (remainingMillis() / (double) travelMillis);
    }

    public boolean hasArrived() {
        return status == Status.ON_THE_WAY && remainingMillis() <= 0;
    }

    public String itemsText() {
        StringBuilder sb = new StringBuilder();
        for (OrderItem i : order.getItems()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(i.getFoodItem().getName()).append(" x").append(i.getQuantity());
        }
        return sb.toString();
    }

    // ---- file format: status|customer|address|driver|distance|dispatchMillis|travelMillis|orderLine
    public String toString() {
        return status.name() + "|" + customerName + "|" + address + "|" + driver + "|"
                + String.format(Locale.US, "%.1f", distanceKm) + "|" + dispatchMillis + "|"
                + travelMillis + "|" + order.toString();
    }

    public static OnlineOrder fromString(String str, ArrayList<FoodItem> menu) {
        try {
            String[] p = str.split("\\|", 8);
            if (p.length < 8) return null;
            Order o = Order.fromString(p[7], menu);
            if (o == null) return null;
            OnlineOrder oo = new OnlineOrder(o, p[1], p[2]);
            oo.status = Status.valueOf(p[0]);
            oo.driver = p[3];
            oo.distanceKm = Double.parseDouble(p[4]);
            oo.dispatchMillis = Long.parseLong(p[5]);
            oo.travelMillis = Long.parseLong(p[6]);
            return oo;
        } catch (Exception e) {
            System.out.println("Skipped a bad online order line.");
            return null;
        }
    }
}
