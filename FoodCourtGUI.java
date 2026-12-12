import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Swing front-end for the Smart Food Court Management System.
 * All data and rules still come from the original classes
 * (FoodCourtSystem, Admin, Student, Order, OrderItem, FoodItem).
 */
public class FoodCourtGUI extends JFrame {

    // ---- DIU-style theme (deep blue + daffodil yellow) ----
    private static final Color NAVY   = new Color(10, 40, 90);
    private static final Color BLUE   = new Color(21, 74, 150);
    private static final Color GOLD   = new Color(255, 190, 0);
    private static final Color LIGHT  = new Color(244, 247, 252);
    private static final Color WHITE  = Color.WHITE;
    private static final Color GREEN  = new Color(30, 140, 70);
    private static final Color RED    = new Color(190, 45, 45);
    private static final Font  TITLE  = new Font("Segoe UI", Font.BOLD, 26);
    private static final Font  HEAD   = new Font("Segoe UI", Font.BOLD, 16);
    private static final Font  BODY   = new Font("Segoe UI", Font.PLAIN, 14);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    // customer screen state
    private Student student;
    private DefaultTableModel custMenuModel, custOrderModel;
    private JTable custMenuTable, custOrderTable;
    private JSpinner qtySpinner;
    private JLabel custWelcome, custTotal;

    // admin screen state
    private Admin admin;
    private DefaultTableModel adminMenuModel, historyModel;
    private JTable adminMenuTable;
    private JLabel adminWelcome;
    private JTabbedPane adminTabs;

    // admin: online orders + finance
    private DefaultTableModel onlineModel, billModel, dayModel;
    private JTable onlineTable;
    private JLabel trkTitle, trkItems, trkLive, notice;
    private JProgressBar trkBar;
    private JLabel finToday, finCount, finStart, finAll;

    public static void launch() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new FoodCourtGUI().setVisible(true));
    }

    public FoodCourtGUI() {
        super("Smart Food Court Management System - DIU");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1020, scr.width - 60), Math.min(680, scr.height - 80));
        setMinimumSize(new Dimension(Math.min(900, scr.width - 60), Math.min(600, scr.height - 80)));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);
        body.add(buildHome(), "home");
        body.add(buildCustomer(), "customer");
        body.add(buildAdmin(), "admin");
        root.add(body, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        setContentPane(root);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exitApp(); }
        });

        // live delivery clock: moves the drivers and completes arrived orders
        new javax.swing.Timer(1000, e -> liveTick()).start();
    }

    // =====================================================================
    //  Common pieces
    // =====================================================================
    private JComponent buildHeader() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(NAVY);
        top.setBorder(new EmptyBorder(14, 24, 10, 24));

        JLabel uni = new JLabel("DAFFODIL INTERNATIONAL UNIVERSITY");
        uni.setForeground(GOLD);
        uni.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel title = new JLabel("Smart Food Court Management System");
        title.setForeground(WHITE);
        title.setFont(TITLE);

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(uni);
        text.add(title);
        top.add(text, BorderLayout.WEST);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.add(top, BorderLayout.CENTER);
        JPanel stripe = new JPanel();
        stripe.setBackground(GOLD);
        stripe.setPreferredSize(new Dimension(10, 5));
        wrap.add(stripe, BorderLayout.SOUTH);
        return wrap;
    }

    private JComponent buildFooter() {
        JLabel f = new JLabel("Developed by DIU Students  |  Dept. of Computer Science & Engineering", SwingConstants.CENTER);
        f.setOpaque(true);
        f.setBackground(NAVY);
        f.setForeground(new Color(200, 212, 235));
        f.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        f.setBorder(new EmptyBorder(7, 0, 7, 0));
        return f;
    }

    private JButton button(String text, Color bg) {
        JButton b = new RoundButton(text, bg);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setForeground(bg == GOLD ? NAVY : WHITE);
        b.setBorder(new EmptyBorder(9, 20, 9, 20));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Rounded button that lightens on hover and darkens when pressed. */
    private static class RoundButton extends JButton {
        private final Color base;
        private boolean hover = false;

        RoundButton(String text, Color base) {
            super(text);
            this.base = base;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = base;
            if (!isEnabled()) c = new Color(170, 178, 190);
            else if (getModel().isPressed()) c = base.darker();
            else if (hover) c = blend(base, Color.WHITE, 0.18f);
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
            if (hover && isEnabled()) {
                g2.setColor(GOLD);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        private static Color blend(Color a, Color b, float t) {
            return new Color(
                    (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                    (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
        }
    }

    private JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setFont(BODY);
        t.setRowHeight(28);
        t.setGridColor(new Color(225, 230, 240));
        t.setSelectionBackground(new Color(255, 232, 150));
        t.setSelectionForeground(NAVY);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        JTableHeader h = t.getTableHeader();
        h.setFont(new Font("Segoe UI", Font.BOLD, 14));
        h.setBackground(BLUE);
        h.setForeground(WHITE);
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 34));
        // Custom renderer: the Windows look-and-feel ignores header colours, which hid the column names.
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public java.awt.Component getTableCellRendererComponent(JTable tbl, Object v,
                    boolean sel, boolean foc, int r, int col) {
                super.getTableCellRendererComponent(tbl, v, false, false, r, col);
                setOpaque(true);
                setBackground(BLUE);
                setForeground(WHITE);
                setFont(new Font("Segoe UI", Font.BOLD, 14));
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createMatteBorder(0, 0, 3, 1, GOLD.equals(BLUE) ? BLUE : NAVY));
                return this;
            }
        });
        DefaultTableCellRenderer c = new DefaultTableCellRenderer();
        c.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < t.getColumnCount(); i++) t.getColumnModel().getColumn(i).setCellRenderer(c);
        return t;
    }

    private DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private JPanel card(String title, JComponent content) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 222, 236)),
                new EmptyBorder(10, 12, 12, 12)));
        JLabel l = new JLabel(title);
        l.setFont(HEAD);
        l.setForeground(NAVY);
        p.add(l, BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    private String taka(double v) { return String.format("%.2f Taka", v); }

    private void info(String msg) { JOptionPane.showMessageDialog(this, msg, "Food Court", JOptionPane.INFORMATION_MESSAGE); }
    private void error(String msg) { JOptionPane.showMessageDialog(this, msg, "Food Court", JOptionPane.ERROR_MESSAGE); }

    // =====================================================================
    //  Home screen
    // =====================================================================
    private JComponent buildHome() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(LIGHT);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(5, 0, 0, 0, GOLD),
                new EmptyBorder(30, 60, 35, 60)));

        JLabel w = new JLabel("Welcome to Food Court");
        w.setFont(new Font("Segoe UI", Font.BOLD, 24));
        w.setForeground(NAVY);
        w.setAlignmentX(CENTER_ALIGNMENT);
        JLabel s = new JLabel("Please choose how you want to continue");
        s.setFont(BODY);
        s.setForeground(Color.GRAY);
        s.setAlignmentX(CENTER_ALIGNMENT);

        JButton admin = button("Admin Login", NAVY);
        JButton cust = button("Customer Login", BLUE);
        JButton exit = button("Exit", RED);
        for (JButton b : new JButton[]{admin, cust, exit}) {
            b.setAlignmentX(CENTER_ALIGNMENT);
            b.setMaximumSize(new Dimension(280, 44));
            b.setPreferredSize(new Dimension(280, 44));
        }
        admin.addActionListener(e -> adminLogin());
        cust.addActionListener(e -> studentLogin());
        exit.addActionListener(e -> exitApp());

        box.add(w);
        box.add(Box.createVerticalStrut(6));
        box.add(s);
        box.add(Box.createVerticalStrut(26));
        box.add(admin);
        box.add(Box.createVerticalStrut(12));
        box.add(cust);
        box.add(Box.createVerticalStrut(12));
        box.add(exit);
        p.add(box);
        return p;
    }

    private void exitApp() {
        FoodCourtSystem.saveData();
        System.exit(0);
    }

    // =====================================================================
    //  Customer
    // =====================================================================
    private void studentLogin() {
        JTextField id = new JTextField(16);
        JTextField name = new JTextField(16);
        JPanel f = form(new String[]{"Student ID (e.g. 252-15-690):", "Your Name:"}, new JComponent[]{id, name});
        while (true) {
            int r = JOptionPane.showConfirmDialog(this, f, "Customer Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            if (id.getText().trim().isEmpty() || name.getText().trim().isEmpty()) {
                error("Please enter both Student ID and Name.");
                continue;
            }
            if (id.getText().contains(",") || name.getText().contains(",")) {
                error("Commas are not allowed.");
                continue;
            }
            break;
        }
        student = new Student(id.getText().trim(), name.getText().trim());
        custWelcome.setText("Now serving: " + student.getName() + "   (ID: " + student.getId() + ")");
        qtySpinner.setValue(1);
        refreshCustomer();
        cards.show(body, "customer");
    }

    private JComponent buildCustomer() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(LIGHT);
        p.setBorder(new EmptyBorder(14, 18, 14, 18));

        custWelcome = new JLabel(" ");
        custWelcome.setFont(HEAD);
        custWelcome.setForeground(NAVY);
        p.add(custWelcome, BorderLayout.NORTH);

        custMenuModel = model("ID", "Name", "Price", "Available");
        custMenuTable = table(custMenuModel);
        custOrderModel = model("Item", "Qty", "Amount");
        custOrderTable = table(custOrderModel);

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        addRow.setOpaque(false);
        JLabel ql = new JLabel("Quantity:");
        ql.setFont(BODY);
        qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        qtySpinner.setFont(BODY);
        JButton add = button("Add to Order", BLUE);
        add.addActionListener(e -> addToOrder());
        addRow.add(ql);
        addRow.add(qtySpinner);
        addRow.add(add);

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.setOpaque(false);
        left.add(new JScrollPane(custMenuTable), BorderLayout.CENTER);
        left.add(addRow, BorderLayout.SOUTH);

        JPanel orderBottom = new JPanel(new BorderLayout(0, 8));
        orderBottom.setOpaque(false);
        custTotal = new JLabel("Total Amount: 0.00 Taka");
        custTotal.setFont(HEAD);
        custTotal.setForeground(NAVY);
        JButton remove = button("Remove Selected", RED);
        remove.addActionListener(e -> removeSelected());
        JPanel tr = new JPanel(new BorderLayout());
        tr.setOpaque(false);
        tr.add(custTotal, BorderLayout.WEST);
        tr.add(remove, BorderLayout.EAST);
        orderBottom.add(tr, BorderLayout.NORTH);

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setOpaque(false);
        right.add(new JScrollPane(custOrderTable), BorderLayout.CENTER);
        right.add(orderBottom, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 14, 0));
        center.setOpaque(false);
        center.add(card("Current Menu", left));
        center.add(card("Current Order", right));
        p.add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);
        JButton exit = button("Exit", NAVY);
        JButton checkout = button("Checkout", GREEN);
        JButton online = button("Order Online", GOLD);
        exit.addActionListener(e -> customerExit());
        checkout.addActionListener(e -> customerCheckout());
        online.addActionListener(e -> customerOrderOnline());
        bottom.add(exit);
        bottom.add(online);
        bottom.add(checkout);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private void refreshCustomer() {
        custMenuModel.setRowCount(0);
        for (FoodItem f : FoodCourtSystem.getMenu())
            custMenuModel.addRow(new Object[]{f.getId(), f.getName(), taka(f.getPrice()), f.getQuantity()});

        custOrderModel.setRowCount(0);
        double total = 0;
        Order o = student == null ? null : student.getCurrentOrder();
        if (o != null) {
            for (OrderItem i : o.getItems()) {
                custOrderModel.addRow(new Object[]{i.getFoodItem().getName(), i.getQuantity(), taka(i.getTotalAmount())});
                total += i.getTotalAmount();
            }
        }
        custTotal.setText("Total Amount: " + taka(total));
    }

    private void addToOrder() {
        int row = custMenuTable.getSelectedRow();
        if (row < 0) { error("Please select a food item from the menu first."); return; }
        int qty = (Integer) qtySpinner.getValue();
        FoodItem item = FoodCourtSystem.getMenu().get(row);
        if (item.getQuantity() < qty) {
            error("Item not available or insufficient quantity.\nOnly " + item.getQuantity() + " left of " + item.getName() + ".");
            return;
        }
        student.addToOrder(item, qty);
        item.setQuantity(item.getQuantity() - qty);
        refreshCustomer();
        custMenuTable.setRowSelectionInterval(row, row);
    }

    private void removeSelected() {
        int row = custOrderTable.getSelectedRow();
        Order o = student.getCurrentOrder();
        if (row < 0 || o == null) { error("Please select an item from the current order."); return; }
        OrderItem oi = o.getItems().remove(row);
        oi.getFoodItem().setQuantity(oi.getFoodItem().getQuantity() + oi.getQuantity());
        refreshCustomer();
    }

    private void customerCheckout() {
        Order o = student.getCurrentOrder();
        if (o == null || o.getItems().isEmpty()) { info("No items to checkout."); return; }
        StringBuilder sb = new StringBuilder("Final Order:\n\n");
        for (OrderItem i : o.getItems())
            sb.append(String.format("  %-18s x%-4d %s%n", i.getFoodItem().getName(), i.getQuantity(), taka(i.getTotalAmount())));
        sb.append("\nTotal Amount: ").append(taka(o.getTotalAmount())).append("\n\nProceed to payment?");
        if (JOptionPane.showConfirmDialog(this, sb.toString(), "Checkout", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        FoodCourtSystem.checkOut(student);
        FoodCourtSystem.saveData();
        info("Payment successful! Thank you for your order.");
        student = null;
        cards.show(body, "home");
    }

    private void customerOrderOnline() {
        Order o = student.getCurrentOrder();
        if (o == null || o.getItems().isEmpty()) { info("Add some items to your order first."); return; }

        StringBuilder sb = new StringBuilder("Online Order (pay on delivery):\n\n");
        for (OrderItem i : o.getItems())
            sb.append(String.format("  %-18s x%-4d %s%n", i.getFoodItem().getName(), i.getQuantity(), taka(i.getTotalAmount())));
        sb.append("\nTotal Amount: ").append(taka(o.getTotalAmount()));
        JTextArea summary = new JTextArea(sb.toString());
        summary.setEditable(false);
        summary.setFont(new Font("Monospaced", Font.PLAIN, 13));
        summary.setBackground(LIGHT);
        summary.setBorder(new EmptyBorder(8, 8, 8, 8));

        JTextField address = new JTextField(22);
        JPanel f = new JPanel(new BorderLayout(0, 10));
        f.add(summary, BorderLayout.CENTER);
        f.add(form(new String[]{"Delivery Address:"}, new JComponent[]{address}), BorderLayout.SOUTH);

        while (true) {
            int r = JOptionPane.showConfirmDialog(this, f, "Order Online", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            if (address.getText().trim().isEmpty()) { error("Please enter your delivery address."); continue; }
            break;
        }

        Order placed = student.releaseCurrentOrder();
        OnlineOrder oo = new OnlineOrder(placed, student.getName(), address.getText());
        DeliveryManager.addOrder(oo);
        FoodCourtSystem.saveData();
        info("Your online order has been sent to the admin.\n\nOrder ID: " + placed.getOrderId()
                + "\nTotal: " + taka(placed.getTotalAmount()) + " (pay on delivery)"
                + "\n\nStatus: Pending - waiting for the admin to finish your order.");
        student = null;
        cards.show(body, "home");
    }

    private void customerExit() {
        Order o = student.getCurrentOrder();
        if (o != null && !o.getItems().isEmpty()) {
            if (JOptionPane.showConfirmDialog(this, "Your current order will be cancelled. Exit anyway?",
                    "Exit", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            // give the reserved stock back
            for (OrderItem i : o.getItems())
                i.getFoodItem().setQuantity(i.getFoodItem().getQuantity() + i.getQuantity());
        }
        student = null;
        cards.show(body, "home");
    }

    // =====================================================================
    //  Admin
    // =====================================================================
    private void adminLogin() {
        JTextField id = new JTextField(16);
        JTextField name = new JTextField(16);
        JPasswordField pass = new JPasswordField(16);
        JPanel f = form(new String[]{"Admin ID:", "Admin Name:", "Admin Password:"}, new JComponent[]{id, name, pass});
        int r = JOptionPane.showConfirmDialog(this, f, "Admin Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;

        if (!Admin.checkPassword(new String(pass.getPassword()))) {
            error("Invalid password! Access denied.");
            return;
        }
        String n = name.getText().trim().isEmpty() ? "Admin" : name.getText().trim();
        String i = id.getText().trim().isEmpty() ? "admin" : id.getText().trim();
        admin = new Admin(i, n);
        adminWelcome.setText("Logged in as: " + admin.getName() + "   (ID: " + admin.getId() + ")");
        refreshAdmin();
        cards.show(body, "admin");
    }

    private JComponent buildAdmin() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(LIGHT);
        p.setBorder(new EmptyBorder(14, 18, 14, 18));

        adminWelcome = new JLabel(" ");
        adminWelcome.setFont(HEAD);
        adminWelcome.setForeground(NAVY);
        p.add(adminWelcome, BorderLayout.NORTH);

        // --- menu tab
        adminMenuModel = model("ID", "Name", "Price", "Quantity");
        adminMenuTable = table(adminMenuModel);
        JPanel menuBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        menuBtns.setOpaque(false);
        JButton addNew = button("Add New Food Item", BLUE);
        JButton incQty = button("Increase Quantity", GREEN);
        addNew.addActionListener(e -> addFoodItem());
        incQty.addActionListener(e -> increaseQuantity());
        menuBtns.add(addNew);
        menuBtns.add(incQty);
        JPanel menuTab = new JPanel(new BorderLayout(0, 8));
        menuTab.setBackground(WHITE);
        menuTab.setBorder(new EmptyBorder(10, 10, 10, 10));
        menuTab.add(new JScrollPane(adminMenuTable), BorderLayout.CENTER);
        menuTab.add(menuBtns, BorderLayout.SOUTH);

        // --- history tab
        historyModel = model("Order ID", "Student ID", "Date", "Items", "Total", "Status");
        JTable ht = table(historyModel);
        ht.getColumnModel().getColumn(0).setPreferredWidth(150);
        ht.getColumnModel().getColumn(3).setPreferredWidth(220);
        JPanel histTab = new JPanel(new BorderLayout());
        histTab.setBackground(WHITE);
        histTab.setBorder(new EmptyBorder(10, 10, 10, 10));
        histTab.add(new JScrollPane(ht), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(HEAD);
        tabs.addTab("All Items", menuTab);
        tabs.addTab("Order History", histTab);
        tabs.addTab("Online Orders", buildOnlineTab());
        tabs.addTab("Finance", buildFinanceTab());
        adminTabs = tabs;
        p.add(tabs, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);
        JButton exit = button("Exit", NAVY);
        exit.addActionListener(e -> {
            FoodCourtSystem.saveData();
            admin = null;
            cards.show(body, "home");
        });
        bottom.add(exit);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private void refreshAdmin() {
        adminMenuModel.setRowCount(0);
        for (FoodItem f : FoodCourtSystem.getMenu())
            adminMenuModel.addRow(new Object[]{f.getId(), f.getName(), taka(f.getPrice()), f.getQuantity()});

        historyModel.setRowCount(0);
        ArrayList<Order> hist = FoodCourtSystem.getOrderHistory();
        for (Order o : hist) {
            StringBuilder items = new StringBuilder();
            for (OrderItem i : o.getItems()) {
                if (items.length() > 0) items.append(", ");
                items.append(i.getFoodItem().getName()).append(" x").append(i.getQuantity());
            }
            historyModel.addRow(new Object[]{o.getOrderId(), o.getStrudentId(), o.getOrDateTime().format(DATE_FMT),
                    items.toString(), taka(o.getTotalAmount()), o.isPaid() ? "Paid" : "Pending"});
        }

        refreshOnline();
        refreshFinance();
    }

    // =====================================================================
    //  Admin: online orders (pending -> on the way -> delivered)
    // =====================================================================
    private JComponent buildOnlineTab() {
        onlineModel = model("Order ID", "Customer", "Address", "Total", "Status", "Driver", "Distance Left", "ETA");
        onlineTable = table(onlineModel);
        onlineTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        onlineTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        onlineTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateTracking();
        });

        trkTitle = new JLabel("Select an online order to see its details");
        trkTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        trkTitle.setForeground(NAVY);
        trkItems = new JLabel(" ");
        trkItems.setFont(BODY);
        trkLive = new JLabel(" ");
        trkLive.setFont(HEAD);
        trkLive.setForeground(BLUE);
        trkBar = new JProgressBar(0, 100);
        trkBar.setStringPainted(true);
        trkBar.setForeground(GREEN);
        notice = new JLabel(" ");
        notice.setFont(new Font("Segoe UI", Font.BOLD, 13));
        notice.setForeground(GREEN);

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 3));
        info.setOpaque(false);
        info.add(trkTitle);
        info.add(trkItems);
        info.add(trkLive);
        info.add(trkBar);
        info.add(notice);

        JButton finish = button("Finish Order", GREEN);
        JButton cancel = button("Cancel Order", RED);
        finish.addActionListener(e -> finishOnlineOrder());
        cancel.addActionListener(e -> cancelOnlineOrder());
        JPanel btns = new JPanel(new GridLayout(2, 1, 0, 8));
        btns.setOpaque(false);
        btns.add(finish);
        btns.add(cancel);

        JPanel trk = new JPanel(new BorderLayout(14, 0));
        trk.setOpaque(false);
        trk.add(info, BorderLayout.CENTER);
        trk.add(btns, BorderLayout.EAST);

        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setBackground(WHITE);
        tab.setBorder(new EmptyBorder(10, 10, 10, 10));
        tab.add(new JScrollPane(onlineTable), BorderLayout.CENTER);
        tab.add(card("Live Delivery Tracking", trk), BorderLayout.SOUTH);
        return tab;
    }

    private String mmss(long ms) {
        long sec = (ms + 999) / 1000;
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }

    private String statusText(OnlineOrder o) {
        switch (o.getStatus()) {
            case PENDING:    return "Pending";
            case ON_THE_WAY: return "On the way";
            default:         return "Delivered";
        }
    }

    private Object[] onlineRow(OnlineOrder o) {
        return new Object[]{o.getOrder().getOrderId(), o.getCustomerName(), o.getAddress(),
                taka(o.getOrder().getTotalAmount()), statusText(o), o.getDriver(), distanceText(o), etaText(o)};
    }

    private String distanceText(OnlineOrder o) {
        if (o.getStatus() == OnlineOrder.Status.PENDING) return "-";
        if (o.getStatus() == OnlineOrder.Status.DELIVERED) return "Arrived";
        return String.format("%.2f km", o.remainingKm());
    }

    private String etaText(OnlineOrder o) {
        if (o.getStatus() == OnlineOrder.Status.PENDING) return "-";
        if (o.getStatus() == OnlineOrder.Status.DELIVERED) return "00:00";
        return mmss(o.remainingMillis());
    }

    /** Called every second by the live timer. */
    private void liveTick() {
        ArrayList<OnlineOrder> arrived = DeliveryManager.updateDeliveries();
        if (!arrived.isEmpty()) {
            FoodCourtSystem.saveData();
            OnlineOrder last = arrived.get(arrived.size() - 1);
            notice.setText("Order " + last.getOrder().getOrderId() + " reached " + last.getCustomerName()
                    + " (driver " + last.getDriver() + "). Bill " + taka(last.getOrder().getTotalAmount())
                    + " added to Finance.");
            if (admin != null) refreshAdmin();
        } else if (admin != null) {
            refreshOnline();
        }
    }

    private void refreshOnline() {
        ArrayList<OnlineOrder> list = DeliveryManager.getOrders();
        if (onlineModel.getRowCount() != list.size()) {
            int sel = onlineTable.getSelectedRow();
            onlineModel.setRowCount(0);
            for (OnlineOrder o : list) onlineModel.addRow(onlineRow(o));
            if (sel >= 0 && sel < onlineModel.getRowCount()) onlineTable.setRowSelectionInterval(sel, sel);
        } else {
            // same rows: only update the live columns so the selection stays
            for (int r = 0; r < list.size(); r++) {
                OnlineOrder o = list.get(r);
                onlineModel.setValueAt(statusText(o), r, 4);
                onlineModel.setValueAt(o.getDriver(), r, 5);
                onlineModel.setValueAt(distanceText(o), r, 6);
                onlineModel.setValueAt(etaText(o), r, 7);
            }
        }
        updateTracking();
        int pending = DeliveryManager.pendingCount();
        adminTabs.setTitleAt(2, pending > 0 ? "Online Orders (" + pending + " pending)" : "Online Orders");
    }

    private OnlineOrder selectedOnline() {
        int row = onlineTable.getSelectedRow();
        ArrayList<OnlineOrder> list = DeliveryManager.getOrders();
        return (row >= 0 && row < list.size()) ? list.get(row) : null;
    }

    private void updateTracking() {
        OnlineOrder o = selectedOnline();
        if (o == null) {
            trkTitle.setText("Select an online order to see its details");
            trkItems.setText(" ");
            trkLive.setText(" ");
            trkBar.setValue(0);
            trkBar.setString("");
            return;
        }
        trkTitle.setText("Order " + o.getOrder().getOrderId() + "   |   " + o.getCustomerName()
                + " (" + o.getOrder().getStrudentId() + ")   |   " + o.getAddress());
        trkItems.setText("Items: " + o.itemsText() + "   |   Total: " + taka(o.getOrder().getTotalAmount())
                + " (pay on delivery)");
        switch (o.getStatus()) {
            case PENDING:
                trkLive.setText("Pending - press \"Finish Order\" to send it out with a driver.");
                trkBar.setValue(0);
                trkBar.setString("Waiting for admin");
                break;
            case ON_THE_WAY:
                trkLive.setText("Driver: " + o.getDriver() + "     Distance left: "
                        + String.format("%.2f km", o.remainingKm()) + " of " + String.format("%.1f km", o.getDistanceKm())
                        + "     Arrives in: " + mmss(o.remainingMillis()));
                trkBar.setValue((int) Math.round(o.progress() * 100));
                trkBar.setString("On the way - " + (int) Math.round(o.progress() * 100) + "%");
                break;
            default:
                trkLive.setText("Delivered by " + o.getDriver() + " - bill added to Finance.");
                trkBar.setValue(100);
                trkBar.setString("Delivered");
        }
    }

    private void finishOnlineOrder() {
        OnlineOrder o = selectedOnline();
        if (o == null) { error("Please select an online order first."); return; }
        if (o.getStatus() != OnlineOrder.Status.PENDING) {
            error(o.getStatus() == OnlineOrder.Status.ON_THE_WAY ? "This order is already on its way." : "This order is already delivered.");
            return;
        }
        if (!DeliveryManager.dispatch(o)) {
            error("Both drivers (Karim and Rahim) are on delivery.\\nPlease wait until one of them arrives.");
            return;
        }
        FoodCourtSystem.saveData();
        notice.setText(" ");
        refreshOnline();
        info(String.format("Order finished!\\n\\nDriver %s is on the way.\\nDistance: %.1f km\\nEstimated time: %s",
                o.getDriver(), o.getDistanceKm(), mmss(o.remainingMillis())));
    }

    private void cancelOnlineOrder() {
        OnlineOrder o = selectedOnline();
        if (o == null) { error("Please select an online order first."); return; }
        if (o.getStatus() != OnlineOrder.Status.PENDING) { error("Only pending orders can be cancelled."); return; }
        if (JOptionPane.showConfirmDialog(this, "Cancel order " + o.getOrder().getOrderId()
                + "? The items go back to the menu.", "Cancel Order", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        DeliveryManager.cancel(o);
        FoodCourtSystem.saveData();
        refreshAdmin();
    }

    // =====================================================================
    //  Admin: finance (bills of the day, end of day income)
    // =====================================================================
    private JPanel statBox(String title, JLabel value) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setBackground(LIGHT);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, GOLD), new EmptyBorder(8, 14, 8, 14)));
        JLabel t = new JLabel(title);
        t.setFont(BODY);
        t.setForeground(Color.GRAY);
        value.setFont(new Font("Segoe UI", Font.BOLD, 19));
        value.setForeground(NAVY);
        p.add(t);
        p.add(value);
        return p;
    }

    private JComponent buildFinanceTab() {
        finToday = new JLabel("0.00 Taka");
        finCount = new JLabel("0");
        finStart = new JLabel("-");
        finAll = new JLabel("0.00 Taka");
        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0));
        stats.setOpaque(false);
        stats.add(statBox("Today's Income", finToday));
        stats.add(statBox("Bills Today", finCount));
        stats.add(statBox("Day Started", finStart));
        stats.add(statBox("All-Time Income", finAll));

        billModel = model("Order ID", "Student ID", "Type", "Time", "Amount");
        JTable bt = table(billModel);
        bt.getColumnModel().getColumn(0).setPreferredWidth(140);
        dayModel = model("Day Started", "Day Ended", "Orders", "Income");
        JTable dt = table(dayModel);
        dt.getColumnModel().getColumn(0).setPreferredWidth(120);
        dt.getColumnModel().getColumn(1).setPreferredWidth(120);

        JPanel tables = new JPanel(new GridLayout(1, 2, 12, 0));
        tables.setOpaque(false);
        tables.add(card("Today's Bills", new JScrollPane(bt)));
        tables.add(card("Daily Income History", new JScrollPane(dt)));

        JButton endDay = button("End Day & Save Income", GOLD);
        endDay.addActionListener(e -> endDay());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(endDay);

        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setBackground(WHITE);
        tab.setBorder(new EmptyBorder(10, 10, 10, 10));
        tab.add(stats, BorderLayout.NORTH);
        tab.add(tables, BorderLayout.CENTER);
        tab.add(south, BorderLayout.SOUTH);
        return tab;
    }

    private void refreshFinance() {
        DateTimeFormatter shortFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        finToday.setText(taka(Finance.getTodayTotal()));
        finCount.setText(String.valueOf(Finance.getTodayBills().size()));
        finStart.setText(Finance.getDayStart().format(shortFmt));
        finAll.setText(taka(Finance.getAllTimeTotal()));

        billModel.setRowCount(0);
        for (Bill b : Finance.getTodayBills())
            billModel.addRow(new Object[]{b.getOrderId(), b.getStudentId(), b.getType(),
                    b.getTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")), taka(b.getAmount())});

        dayModel.setRowCount(0);
        for (Finance.DaySummary d : Finance.getHistory())
            dayModel.addRow(new Object[]{d.getStart().format(shortFmt), d.getEnd().format(shortFmt),
                    d.getOrders(), taka(d.getIncome())});
    }

    private void endDay() {
        int active = DeliveryManager.pendingCount() + DeliveryManager.onTheWayCount();
        String msg = "End the day now?\\n\\nIncome of today: " + taka(Finance.getTodayTotal())
                + " from " + Finance.getTodayBills().size() + " bill(s).\\nIt will be saved and a new day will start.";
        if (active > 0)
            msg += "\\n\\nNote: " + active + " online order(s) are not delivered yet. Their bills will be added to the new day when they arrive.";
        if (JOptionPane.showConfirmDialog(this, msg, "End Day", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        Finance.DaySummary d = Finance.endDay();
        FoodCourtSystem.saveData();
        refreshFinance();
        info("Day ended.\\n\\nIncome saved: " + taka(d.getIncome()) + " (" + d.getOrders() + " bills)\\nA new day has started.");
    }

    private void addFoodItem() {
        JTextField id = new JTextField(14);
        JTextField name = new JTextField(14);
        JTextField price = new JTextField(14);
        JTextField qty = new JTextField(14);
        JPanel f = form(new String[]{"Food Number:", "Food Name:", "Food Price:", "Quantity:"},
                new JComponent[]{id, name, price, qty});
        if (JOptionPane.showConfirmDialog(this, f, "Add New Food Item", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            String fid = id.getText().trim();
            String fname = name.getText().trim();
            double fprice = Double.parseDouble(price.getText().trim());
            int fqty = Integer.parseInt(qty.getText().trim());
            if (fid.isEmpty() || fname.isEmpty() || fid.contains(",") || fname.contains(",") || fprice < 0 || fqty < 0)
                throw new IllegalArgumentException();
            for (FoodItem x : FoodCourtSystem.getMenu())
                if (x.getId().equals(fid)) { error("A food item with this number already exists."); return; }
            FoodCourtSystem.getMenu().add(new FoodItem(fid, fname, fprice, fqty));
            FoodCourtSystem.saveData();
            refreshAdmin();
            info("Food item added successfully");
        } catch (Exception ex) {
            error("Invalid Input !!");
        }
    }

    private void increaseQuantity() {
        int row = adminMenuTable.getSelectedRow();
        if (row < 0) { error("Please select a food item first."); return; }
        FoodItem item = FoodCourtSystem.getMenu().get(row);
        String s = JOptionPane.showInputDialog(this, "Quantity to add to " + item.getName() + ":", "Increase Quantity",
                JOptionPane.PLAIN_MESSAGE);
        if (s == null) return;
        try {
            int q = Integer.parseInt(s.trim());
            if (q <= 0) throw new NumberFormatException();
            item.setQuantity(item.getQuantity() + q);
            FoodCourtSystem.saveData();
            refreshAdmin();
            adminMenuTable.setRowSelectionInterval(row, row);
            info("Quantity updated successfully.");
        } catch (NumberFormatException ex) {
            error("Invalid input !!");
        }
    }

    // =====================================================================
    private JPanel form(String[] labels, JComponent[] fields) {
        JPanel p = new JPanel(new GridLayout(labels.length, 2, 10, 10));
        for (int i = 0; i < labels.length; i++) {
            JLabel l = new JLabel(labels[i]);
            l.setFont(BODY);
            fields[i].setFont(BODY);
            p.add(l);
            p.add(fields[i]);
        }
        p.setBorder(new EmptyBorder(6, 6, 6, 6));
        return p;
    }
}
