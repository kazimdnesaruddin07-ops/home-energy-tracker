import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class HomeEnergyTracker {
    private static final DecimalFormat df = new DecimalFormat("#,##0.00");
    // kg CO2 per kWh
    private static final double CO2_EMISSION_FACTOR = 0.758;


    static class Appliance {
        String name;
        double powerWatts;
        double hoursPerDay;
        int quantity;

        Appliance(String name, double powerWatts, double hoursPerDay, int quantity) {
            this.name = name;
            this.powerWatts = powerWatts;
            this.hoursPerDay = hoursPerDay;
            this.quantity = quantity;
        }

        double dailyKWh() {
            return (powerWatts * hoursPerDay * quantity) / 1000.0;
        }

        double monthlyKWh(int daysInMonth) {
            return dailyKWh() * daysInMonth;
        }

        double monthlyCost(double tariffPerKWh, int daysInMonth) {
            return monthlyKWh(daysInMonth) * tariffPerKWh;
        }

        double monthlyCO2(int daysInMonth) {
            return monthlyKWh(daysInMonth) * CO2_EMISSION_FACTOR;
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("Welcome To Home Energy Consumption & CO2 Tracker (Console)");
        System.out.println("---------------------------------------------------\n");

        List<Appliance> list = new ArrayList<>();

        // 1. Tariff input
        double tariff = 0.609;
        System.out.print("Enter Electricity Tariff (RM per kWh) [default 0.609]: ");
        String tariffLine = sc.nextLine().trim();
        if (!tariffLine.isEmpty()) {
            try {
                double t = Double.parseDouble(tariffLine);
                if (t > 0) tariff = t;
                else System.out.println("Tariff must be positive. Using default 0.609.");
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number. Using default tariff 0.609.");
            }
        }

        // 2. Appliance entry loop
        boolean adding = true;
        while (adding) {
            System.out.print("Do you want to add an Appliance? (y/n): ");
            String yn = sc.nextLine().trim().toLowerCase();
            if (yn.equals("y") || yn.equals("yes")) {
                System.out.print("Please Enter The Name Of The Appliance: ");
                String name = sc.nextLine().trim();
                if (name.isEmpty()) {
                    System.out.println("Name cannot be empty. Skipping.");
                    continue;
                }

                Double power = readDouble(sc, "Please Enter The Rated Power (Watts)");
                if (power == null || power <= 0) continue;

                Double hours = readDouble(sc, "Please Enter the number of hours the appliance is used each day");
                if (hours == null || hours < 0 || hours > 24) continue;

                Integer quantity = readInt(sc, "Enter The Quantity of each Appliance being used");

                if (quantity == null || quantity <= 0) continue;

                list.add(new Appliance(name, power, hours, quantity));
                System.out.println("Added: " + name + " (" + quantity + " units)\n");
            } else {
                adding = false;
            }
        }

        if (list.isEmpty()) {
            System.out.println("No appliances added. Exiting.");
            return;
        }

        // 3. Year and month input

        int year = readYear(sc);
        int daysInMonth = getDaysInMonth(sc, year);
        System.out.println("Using " + daysInMonth + " days for calculations.\n");

        // 4. Report generation

        System.out.println("\n========= ENERGY CONSUMPTION & CO₂ REPORT =========");
        double totalMonthlyKWh = 0.0, totalMonthlyCost = 0.0, totalCO2 = 0.0;

        System.out.printf("%-25s %8s %12s %12s %12s %12s %12s\n",
                "Appliance", "Qty", "Power(W)", "Hours", "Monthly(kWh)", "Cost(RM)", "CO2(kg)");

        for (Appliance a : list) {
            double mkwh = a.monthlyKWh(daysInMonth);
            double cost = a.monthlyCost(tariff, daysInMonth);
            double co2 = a.monthlyCO2(daysInMonth);

            totalMonthlyKWh += mkwh;
            totalMonthlyCost += cost;
            totalCO2 += co2;

            System.out.printf("%-25s %8d %12s %12s %12s %12s %12s\n",
                    truncate(a.name, 25), a.quantity, df.format(a.powerWatts),
                    df.format(a.hoursPerDay), df.format(mkwh),
                    df.format(cost), df.format(co2));
        }

        System.out.println("\nTotals:");
        System.out.println("- Total monthly energy (kWh): " + df.format(totalMonthlyKWh));
        System.out.println("- Total cost (RM): " + df.format(totalMonthlyCost));
        System.out.println("- Total CO₂ emissions (kg): " + df.format(totalCO2));

        // 5. ASCII Charts

        System.out.println("\n========= ENERGY CONSUMPTION CHART =========");
        printAsciiChart(list, true, daysInMonth);

        System.out.println("\n========= CO₂ EMISSIONS CHART =========");
        printAsciiChart(list, false, daysInMonth);

        // 6. Custom reduction simulation
        System.out.println("\n========= HOUR-BASED REDUCTION SIMULATION =========");
        System.out.print("Do you want to simulate reducing usage hours? (y/n): ");
        String simulateChoice = sc.nextLine().trim().toLowerCase();

        if (simulateChoice.equals("y") || simulateChoice.equals("yes")) {
            double simTotalKWh = 0.0, simTotalCost = 0.0, simTotalCO2 = 0.0;

            System.out.printf("%-20s %12s %12s %12s %12s %12s %12s\n",
                    "Appliance", "Orig kWh", "Orig Cost", "Orig CO₂",
                    "New kWh", "New Cost", "New CO₂");

            for (Appliance a : list) {
                double origKWh = a.monthlyKWh(daysInMonth);
                double origCost = a.monthlyCost(tariff, daysInMonth);
                double origCO2 = a.monthlyCO2(daysInMonth);

                Double reduceHours = readDouble(sc,
                        "Reduce how many hours for " + a.name + " (0 = no change)");
                if (reduceHours == null || reduceHours < 0) reduceHours = 0.0;

                double reducedHours = Math.max(0, a.hoursPerDay - reduceHours);
                double newKWh = (a.powerWatts * reducedHours * a.quantity) / 1000.0 * daysInMonth;
                double newCost = newKWh * tariff;
                double newCO2 = newKWh * CO2_EMISSION_FACTOR;

                simTotalKWh += newKWh;
                simTotalCost += newCost;
                simTotalCO2 += newCO2;

                System.out.printf("%-20s %12s %12s %12s %12s %12s %12s\n",
                        truncate(a.name, 20),
                        df.format(origKWh), df.format(origCost), df.format(origCO2),
                        df.format(newKWh), df.format(newCost), df.format(newCO2));
            }

            System.out.println("\nAfter simulation:");
            System.out.println("- Energy (kWh): " + df.format(simTotalKWh));
            System.out.println("- Cost (RM): " + df.format(simTotalCost));
            System.out.println("- CO₂ (kg): " + df.format(simTotalCO2));
        }

        // Advice based on CO2 threshold
        if (totalCO2 > 200) {
            System.out.println("\n⚠ Warning: High CO₂ emissions detected!");
            System.out.println("To reduce your carbon footprint, consider these steps:");
            System.out.println("  • Limit the usage time of high-energy appliances such as air conditioners and lighting.");
            System.out.println("  • Turn off appliances completely when not in use, instead of leaving them on standby.");
            System.out.println("  • Switch to energy-efficient appliances (e.g., LED bulbs, Energy Star-rated devices).");
            System.out.println("  • Improve home insulation to reduce heating and cooling needs.");
            System.out.println("  • Explore renewable energy options, such as solar panels, if feasible.");
            System.out.println("\nBy adopting these measures, you can significantly lower your CO₂ emissions and save on energy costs.");
        } else {
            System.out.println("\n Great job! Your energy usage and CO₂ emissions are within a safe and reasonable range.");
            System.out.println("Keep up the good work by maintaining these energy-saving habits.");
            System.out.println("To further improve, consider:");
            System.out.println("  • Regular maintenance of appliances for optimal efficiency.");
            System.out.println("  • Using programmable timers or smart plugs to reduce unnecessary appliance use.");
            System.out.println("  • Continuing to monitor your energy consumption regularly.");
        }


        // 8. CSV export
        System.out.print("\nSave report to CSV file? (y/n): ");
        String save = sc.nextLine().trim().toLowerCase();
        if (save.equals("y") || save.equals("yes")) {
            System.out.print("Enter filename (e.g., report.csv): ");
            String filename = sc.nextLine().trim();
            if (filename.isEmpty()) filename = "energy_report.csv";
            try {
                saveCsv(filename, list, tariff, totalMonthlyKWh, totalMonthlyCost, totalCO2, daysInMonth);
                System.out.println("Saved to " + filename);
            } catch (IOException ex) {
                System.out.println("Error saving file: " + ex.getMessage());
            }
        }

        System.out.println("\nThank you for using the Home Energy Consumption & CO₂ Tracker.");
    }

    private static Double readDouble(Scanner sc, String prompt) {
        System.out.print(prompt + ": ");
        try {
            return Double.parseDouble(sc.nextLine().trim());
        } catch (NumberFormatException ex) {
            System.out.println("Invalid number. Try again.");
            return null;
        }
    }

    private static Integer readInt(Scanner sc, String prompt) {
        System.out.print(prompt + ": ");
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException ex) {
            System.out.println("Invalid number. Try again.");
            return null;
        }
    }

    private static int readYear(Scanner sc) {
        Integer year = null;
        while (year == null || year <= 0) {
            year = readInt(sc, "Enter year (e.g., 2025)");
            if (year == null || year <= 0) System.out.println("Invalid year. Try again.");
        }
        return year;
    }

    private static int getDaysInMonth(Scanner sc, int year) {
        System.out.print("Enter month name (e.g., January, February): ");
        String month = sc.nextLine().trim().toLowerCase();

        switch (month) {
            case "january": return 31;
            case "february": return isLeapYear(year) ? 29 : 28;
            case "march": return 31;
            case "april": return 30;
            case "may": return 31;
            case "june": return 30;
            case "july": return 31;
            case "august": return 31;
            case "september": return 30;
            case "october": return 31;
            case "november": return 30;
            case "december": return 31;
            default:
                System.out.println("Invalid month. Defaulting to 30 days.");
                return 30;
        }
    }
    // Leap year
    private static boolean isLeapYear(int year) {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0);
    }

    private static void saveCsv(String filename, List<Appliance> list,
                                double tariff, double totalKWh,
                                double totalCost, double totalCO2,
                                int daysInMonth) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            bw.write("Appliance,Quantity,Hours/Day,Monthly(kWh),Cost(RM),CO2(kg)\n");
            for (Appliance a : list) {
                bw.write(String.format("%s,%d,%.2f,%.2f,%.2f,%.2f\n",
                        escapeCsv(a.name), a.quantity, a.hoursPerDay,
                        a.monthlyKWh(daysInMonth),
                        a.monthlyCost(tariff, daysInMonth),
                        a.monthlyCO2(daysInMonth)));
            }
            bw.write(String.format("Total,,,%s,%.2f,%.2f\n",
                    "", totalKWh, totalCost, totalCO2));
        }
    }

    private static String escapeCsv(String s) {
        if (s.contains(",") || s.contains("\n") || s.contains("\r") || s.contains("\""))
            return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    private static String truncate(String s, int max) {
        return (s.length() <= max) ? s : s.substring(0, max - 3) + "...";
    }

    private static void printAsciiChart(List<Appliance> list, boolean energy, int daysInMonth) {
        double maxVal = 0.0;
        for (Appliance a : list) {
            double val = energy ? a.monthlyKWh(daysInMonth) : a.monthlyCO2(daysInMonth);
            if (val > maxVal) maxVal = val;
        }

        int chartWidth = 40;
        for (Appliance a : list) {
            double val = energy ? a.monthlyKWh(daysInMonth) : a.monthlyCO2(daysInMonth);
            int barLength = (int) ((val / maxVal) * chartWidth);
            String bar = new String(new char[barLength]).replace('\0', '█');
            System.out.printf("%-15s | %-40s %s %s\n",
                    truncate(a.name, 15),
                    bar,
                    df.format(val),
                    energy ? "kWh" : "kg CO₂");
        }
    }
}
