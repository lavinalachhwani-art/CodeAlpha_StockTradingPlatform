import java.io.*;
import java.util.*;

public class StockTradingPlatform {

    private static final String PORTFOLIO_FILE = "portfolio.txt";
    private static final double STARTING_CASH = 10000.0;

    static class Stock {
        String symbol;
        String name;
        double price;

        Stock(String symbol, String name, double price) {
            this.symbol = symbol;
            this.name = name;
            this.price = price;
        }

        void display() {
            System.out.printf("%-6s | %-18s | $%.2f%n", symbol, name, price);
        }
    }

    static class Transaction {
        String type; // BUY or SELL
        String symbol;
        int shares;
        double pricePerShare;

        Transaction(String type, String symbol, int shares, double pricePerShare) {
            this.type = type;
            this.symbol = symbol;
            this.shares = shares;
            this.pricePerShare = pricePerShare;
        }

        String toCsv() {
            return type + "," + symbol + "," + shares + "," + pricePerShare;
        }

        static Transaction fromCsv(String line) {
            String[] p = line.split(",");
            if (p.length != 4) return null;
            return new Transaction(p[0], p[1], Integer.parseInt(p[2]), Double.parseDouble(p[3]));
        }

        @Override
        public String toString() {
            return String.format("%-4s %d %s @ $%.2f (Total: $%.2f)",
                    type, shares, symbol, pricePerShare, shares * pricePerShare);
        }
    }

    static class User {
        String name;
        double cash;
        Map<String, Integer> holdings = new LinkedHashMap<>();
        List<Transaction> history = new ArrayList<>();

        User(String name, double cash) {
            this.name = name;
            this.cash = cash;
        }
    }

    private final Map<String, Stock> market = new LinkedHashMap<>();
    private final Random random = new Random();
    private final Scanner scanner = new Scanner(System.in);
    private User user;

    public StockTradingPlatform() {
        initMarket();
        user = new User("Beginner Trader", STARTING_CASH);
        loadPortfolio();
    }

    private void initMarket() {
        market.put("AAPL", new Stock("AAPL", "Apple Inc.", 190.00));
        market.put("GOOGL", new Stock("GOOGL", "Alphabet Inc.", 165.00));
        market.put("MSFT", new Stock("MSFT", "Microsoft Corp.", 420.00));
        market.put("TSLA", new Stock("TSLA", "Tesla Inc.", 240.00));
    }

    public void start() {
        while (true) {
            System.out.println("\n=== STOCK TRADING PLATFORM ===");
            System.out.println("1. View Market Prices");
            System.out.println("2. Simulate Next Market Tick (Price Changes)");
            System.out.println("3. Buy Stock");
            System.out.println("4. Sell Stock");
            System.out.println("5. View Portfolio & Performance");
            System.out.println("6. View Transaction History");
            System.out.println("7. Save & Exit");
            System.out.print("Choose an option: ");

            switch (scanner.nextLine().trim()) {
                case "1" -> showMarket();
                case "2" -> simulateMarketTick();
                case "3" -> buyStock();
                case "4" -> sellStock();
                case "5" -> showPortfolio();
                case "6" -> showHistory();
                case "7" -> {
                    savePortfolio();
                    System.out.println("Saved to " + PORTFOLIO_FILE + ". Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private void showMarket() {
        System.out.println("\n--- Market Data ---");
        for (Stock s : market.values()) {
            s.display();
        }
    }

    private void simulateMarketTick() {
        for (Stock s : market.values()) {
            // Random change between -8% and +8%
            double changePercent = (random.nextDouble() * 16.0) - 8.0;
            double newPrice = Math.max(1.0, s.price * (1.0 + changePercent / 100.0));
            s.price = Math.round(newPrice * 100.0) / 100.0;
        }
        System.out.println("Market updated!");
        showMarket();
    }

    private void buyStock() {
        showMarket();
        System.out.print("Enter ticker to BUY: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        Stock stock = market.get(symbol);
        if (stock == null) {
            System.out.println("Unknown stock.");
            return;
        }

        System.out.print("Enter number of shares: ");
        int shares = readPositiveInt();
        if (shares == 0) return;

        double cost = shares * stock.price;
        if (cost > user.cash) {
            System.out.printf("Not enough cash. Need $%.2f, have $%.2f.%n", cost, user.cash);
            return;
        }

        user.cash -= cost;
        user.holdings.put(symbol, user.holdings.getOrDefault(symbol, 0) + shares);
        user.history.add(new Transaction("BUY", symbol, shares, stock.price));
        savePortfolio();
        System.out.printf("Bought %d %s for $%.2f.%n", shares, symbol, cost);
    }

    private void sellStock() {
        System.out.print("Enter ticker to SELL: ");
        String symbol = scanner.nextLine().trim().toUpperCase();
        int owned = user.holdings.getOrDefault(symbol, 0);
        Stock stock = market.get(symbol);

        if (stock == null || owned == 0) {
            System.out.println("You don't own shares of that stock.");
            return;
        }

        System.out.printf("You own %d shares. Enter number to sell: ", owned);
        int shares = readPositiveInt();
        if (shares == 0) return;
        if (shares > owned) {
            System.out.println("You cannot sell more shares than you own.");
            return;
        }

        double proceeds = shares * stock.price;
        user.cash += proceeds;
        int remaining = owned - shares;
        if (remaining == 0) {
            user.holdings.remove(symbol);
        } else {
            user.holdings.put(symbol, remaining);
        }
        user.history.add(new Transaction("SELL", symbol, shares, stock.price));
        savePortfolio();
        System.out.printf("Sold %d %s for $%.2f.%n", shares, symbol, proceeds);
    }

    private void showPortfolio() {
        double holdingsValue = 0.0;
        System.out.println("\n--- Portfolio: " + user.name + " ---");
        System.out.printf("Cash Balance: $%.2f%n", user.cash);

        if (user.holdings.isEmpty()) {
            System.out.println("Holdings: (none)");
        } else {
            for (Map.Entry<String, Integer> entry : user.holdings.entrySet()) {
                String symbol = entry.getKey();
                int shares = entry.getValue();
                double price = market.containsKey(symbol) ? market.get(symbol).price : 0.0;
                double value = shares * price;
                holdingsValue += value;
                System.out.printf("  %-6s | %d shares @ $%.2f = $%.2f%n", symbol, shares, price, value);
            }
        }

        double netWorth = user.cash + holdingsValue;
        double pnl = netWorth - STARTING_CASH;
        double pnlPercent = (pnl / STARTING_CASH) * 100.0;

        System.out.printf("Holdings Value: $%.2f%n", holdingsValue);
        System.out.printf("Net Worth     : $%.2f%n", netWorth);
        System.out.printf("P/L vs Start  : %+.2f (%+.2f%%)%n", pnl, pnlPercent);
    }

    private void showHistory() {
        System.out.println("\n--- Transaction History ---");
        if (user.history.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        for (Transaction t : user.history) {
            System.out.println(t);
        }
    }

    private int readPositiveInt() {
        try {
            int val = Integer.parseInt(scanner.nextLine().trim());
            if (val <= 0) {
                System.out.println("Enter a number greater than 0.");
                return 0;
            }
            return val;
        } catch (NumberFormatException e) {
            System.out.println("Invalid number.");
            return 0;
        }
    }

    private void savePortfolio() {
        try (PrintWriter out = new PrintWriter(new FileWriter(PORTFOLIO_FILE))) {
            out.println("CASH," + user.cash);
            for (Map.Entry<String, Integer> e : user.holdings.entrySet()) {
                out.println("HOLDING," + e.getKey() + "," + e.getValue());
            }
            for (Transaction t : user.history) {
                out.println("TX," + t.toCsv());
            }
        } catch (IOException e) {
            System.out.println("Error saving portfolio: " + e.getMessage());
        }
    }

    private void loadPortfolio() {
        File file = new File(PORTFOLIO_FILE);
        if (!file.exists()) return;

        user.holdings.clear();
        user.history.clear();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts[0].equals("CASH") && parts.length == 2) {
                    user.cash = Double.parseDouble(parts[1]);
                } else if (parts[0].equals("HOLDING") && parts.length == 3) {
                    user.holdings.put(parts[1], Integer.parseInt(parts[2]));
                } else if (parts[0].equals("TX") && parts.length == 5) {
                    String csv = String.join(",", Arrays.copyOfRange(parts, 1, 5));
                    Transaction t = Transaction.fromCsv(csv);
                    if (t != null) user.history.add(t);
                }
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Error loading portfolio: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        new StockTradingPlatform().start();
    }
}