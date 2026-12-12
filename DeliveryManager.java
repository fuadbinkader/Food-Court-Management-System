import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Random;

/**
 * Handles online orders: pending list for the admin, the two delivery drivers
 * (Karim and Rahim), live distance / time, and what happens on arrival.
 */
public class DeliveryManager {
    public static final String[] DRIVERS = {"Karim", "Rahim"};
    public static final double SPEED_KMH = 40.0;     // driver's average speed
    public static final double MIN_KM = 1.0;         // shortest trip
    public static final double MAX_KM = 4.5;         // longest trip

    private static final String FILE = "online_orders.txt";
    private static final ArrayList<OnlineOrder> orders = new ArrayList<>();
    private static final Random random = new Random();

    public static ArrayList<OnlineOrder> getOrders() { return orders; }

    public static void addOrder(OnlineOrder o) {
        orders.add(o);
    }

    public static int pendingCount() {
        int n = 0;
        for (OnlineOrder o : orders) if (o.getStatus() == OnlineOrder.Status.PENDING) n++;
        return n;
    }

    public static int onTheWayCount() {
        int n = 0;
        for (OnlineOrder o : orders) if (o.getStatus() == OnlineOrder.Status.ON_THE_WAY) n++;
        return n;
    }

    /** A driver who is not delivering right now, or null if both are busy. */
    public static String freeDriver() {
        for (String d : DRIVERS) {
            boolean busy = false;
            for (OnlineOrder o : orders) {
                if (o.getStatus() == OnlineOrder.Status.ON_THE_WAY && o.getDriver().equals(d)) busy = true;
            }
            if (!busy) return d;
        }
        return null;
    }

    /** Sends a pending order out with a free driver. Returns false if no driver is free. */
    public static boolean dispatch(OnlineOrder o) {
        if (o.getStatus() != OnlineOrder.Status.PENDING) return false;
        String driver = freeDriver();
        if (driver == null) return false;
        double km = Math.round((MIN_KM + random.nextDouble() * (MAX_KM - MIN_KM)) * 10.0) / 10.0;
        long travel = (long) (km / SPEED_KMH * 3600000.0);
        o.dispatch(driver, km, travel);
        return true;
    }

    /** Cancels a pending order and gives the reserved stock back to the menu. */
    public static void cancel(OnlineOrder o) {
        if (o.getStatus() != OnlineOrder.Status.PENDING) return;
        for (OrderItem i : o.getOrder().getItems())
            i.getFoodItem().setQuantity(i.getFoodItem().getQuantity() + i.getQuantity());
        orders.remove(o);
    }

    /**
     * Called every second. Orders whose driver has arrived are marked delivered,
     * paid, added to the order history and their bill goes into the finance segment.
     */
    public static ArrayList<OnlineOrder> updateDeliveries() {
        ArrayList<OnlineOrder> arrived = new ArrayList<>();
        for (OnlineOrder o : orders) {
            if (o.hasArrived()) {
                o.markDelivered();
                o.getOrder().markAsPaid();
                FoodCourtSystem.getOrderHistory().add(o.getOrder());
                Finance.recordBill(o.getOrder(), "Online");
                arrived.add(o);
            }
        }
        return arrived;
    }

    // ------------------------------------------------------------------
    /** Delivered orders are already in the order history, so only active ones are saved. */
    public static void save() {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(FILE))) {
            for (OnlineOrder o : orders) {
                if (o.getStatus() != OnlineOrder.Status.DELIVERED) {
                    w.write(o.toString());
                    w.newLine();
                }
            }
        } catch (Exception e) {
            System.out.println("Error saving online orders: " + e.getMessage());
        }
    }

    /** Must be called after the menu is loaded. */
    public static void load() {
        orders.clear();
        try (BufferedReader r = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                OnlineOrder o = OnlineOrder.fromString(line, FoodCourtSystem.getMenu());
                if (o != null) orders.add(o);
            }
            System.out.println("Online orders loaded: " + orders.size());
        } catch (Exception e) {
            System.out.println("No online orders file found.");
        }
    }
}
