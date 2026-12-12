# Smart-Food-Court-Management-System
Daffodil International University - Smart Food Court Management System (Swing GUI)

## Run
```
javac *.java
java FoodCourtSystem
```
Run it from the project folder, because the data files are read from the current directory.

- Admin password: `kader123` (set in `Admin.java`)
- Customer: enter Student ID + Name, add items, then **Checkout** (pay here) or **Order Online** (delivery).

## Online orders (Admin > Online Orders)
1. A customer presses **Order Online** and gives a delivery address. The order goes to the admin as **Pending**.
2. The admin selects it and presses **Finish Order**. A free driver (**Karim** or **Rahim**) takes it, and the panel shows the distance left and the arrival time live.
3. When the driver arrives the order becomes **Delivered**, is added to the order history, and its bill goes to Finance.
   - A driver can carry one order at a time. If both are busy, the admin has to wait for one to arrive.
   - A pending order can be cancelled; its items go back to the menu.

## Finance (Admin > Finance)
- Every paid bill (walk-in checkout and delivered online orders) is added to **Today's Bills**.
- **End Day & Save Income** saves the day's total to **Daily Income History** and starts a new day.

## Data files
| File | Content |
|---|---|
| `menu.txt` | food items |
| `orders.txt` | order history |
| `online_orders.txt` | pending / on-the-way online orders |
| `bills_today.txt` | bills of the current day |
| `daily_income.txt` | income of every finished day |
