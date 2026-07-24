import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

enum CarType {
    PRIVATE, TRUCK, BUS
}

final class CarObservation {
    private final String plateNumber;
    private final LocalDate date;
    private final CarType carType;
    private final double speed;
    private final boolean seatbeltFastened;

    public CarObservation(String plateNumber, LocalDate date, CarType carType,
                           double speed, boolean seatbeltFastened) {
        this.plateNumber = plateNumber;
        this.date = date;
        this.carType = carType;
        this.speed = speed;
        this.seatbeltFastened = seatbeltFastened;
    }

    public String getPlateNumber() { return plateNumber; }
    public LocalDate getDate() { return date; }
    public CarType getCarType() { return carType; }
    public double getSpeed() { return speed; }
    public boolean isSeatbeltFastened() { return seatbeltFastened; }
}

final class Violation {
    private final String ruleName;
    private final String description;
    private final double fee;

    public Violation(String ruleName, String description, double fee) {
        this.ruleName = ruleName;
        this.description = description;
        this.fee = fee;
    }

    public String getRuleName() { return ruleName; }
    public String getDescription() { return description; }
    public double getFee() { return fee; }
}

interface Rule {
    String getName();
    Optional<Violation> evaluate(CarObservation observation);
}

final class SeatbeltRule implements Rule {
    private final double fee;

    public SeatbeltRule(double fee) {
        this.fee = fee;
    }

    @Override
    public String getName() { return "SeatbeltRule"; }

    @Override
    public Optional<Violation> evaluate(CarObservation observation) {
        if (!observation.isSeatbeltFastened()) {
            return Optional.of(new Violation(getName(), "Seatbelt not fastened", fee));
        }
        return Optional.empty();
    }
}

final class SpeedLimitRule implements Rule {
    private final Map<CarType, Double> speedLimits;
    private final double fee;

    public SpeedLimitRule(Map<CarType, Double> speedLimits, double fee) {
        this.speedLimits = speedLimits;
        this.fee = fee;
    }

    @Override
    public String getName() { return "SpeedLimitRule"; }

    @Override
    public Optional<Violation> evaluate(CarObservation observation) {
        Double max = speedLimits.get(observation.getCarType());
        if (max != null && observation.getSpeed() > max) {
            String description = "speed of " + trim(observation.getSpeed())
                    + " exceeded max allowed " + trim(max);
            return Optional.of(new Violation(getName(), description, fee));
        }
        return Optional.empty();
    }

    private static String trim(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}

final class Fine {
    private final String plateNumber;
    private final List<Violation> violations;
    private final double totalAmount;

    public Fine(String plateNumber, List<Violation> violations, double totalAmount) {
        this.plateNumber = plateNumber;
        this.violations = violations;
        this.totalAmount = totalAmount;
    }

    public String getPlateNumber() { return plateNumber; }
    public List<Violation> getViolations() { return violations; }
    public double getTotalAmount() { return totalAmount; }

    public String print() {
        StringBuilder sb = new StringBuilder();
        sb.append("Traffic fine for car ").append(plateNumber).append("\n");
        sb.append("Total amount: ").append(fmt(totalAmount)).append(" EGP\n");
        sb.append("Violations:");
        for (Violation v : violations) {
            sb.append("\n- ").append(v.getDescription()).append(" : ")
              .append(fmt(v.getFee())).append(" EGP");
        }
        return sb.toString();
    }

    private static String fmt(double value) {
        return value == Math.floor(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}

/**
 * QuRadar - Automated Traffic Violation Radar System.
 *
 * System description:
 * This class is the main engine of the system. It takes a car observation
 * (CarObservation) containing the plate number, car type, speed, and seatbelt
 * status, and runs it through a set of rules (Rule), such as:
 *   - SeatbeltRule: checks that the seatbelt is fastened.
 *   - SpeedLimitRule: checks that the speed does not exceed the allowed limit
 *     for the given car type.
 *
 * If any violation occurs, a Fine is created containing the details of all
 * violations and the total amount, and it is stored in the internal
 * issuedFines list.
 *
 * The system is designed using the Strategy Pattern via the Rule interface,
 * which allows new rules to be added easily without modifying the logic
 * inside QuRadar itself.
 *
 * Important note: This system is entirely rule-based and deterministic.
 * No AI/ML model is used. All decisions are made based on manually written
 * logical conditions inside each Rule implementation.
 */
final class QuRadar {
    private final List<Rule> rules;
    private final List<Fine> issuedFines = new ArrayList<>();

    public QuRadar(List<Rule> rules) {
        this.rules = new ArrayList<>(rules);
    }

    public void addRule(Rule rule) {
        rules.add(rule);
    }

    public Optional<Fine> observe(CarObservation observation) {
        List<Violation> violations = new ArrayList<>();
        for (Rule rule : rules) {
            rule.evaluate(observation).ifPresent(violations::add);
        }

        if (violations.isEmpty()) {
            return Optional.empty();
        }

        double total = 0;
        for (Violation v : violations) {
            total += v.getFee();
        }

        Fine fine = new Fine(observation.getPlateNumber(), violations, total);
        issuedFines.add(fine);
        System.out.println(fine.print());
        return Optional.of(fine);
    }

    public Map<String, Double> getAllPossibleFines() {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (Fine fine : issuedFines) {
            totals.merge(fine.getPlateNumber(), fine.getTotalAmount(), Double::sum);
        }
        return totals;
    }

    public Map<String, Integer> getAllViolatedRules() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Fine fine : issuedFines) {
            for (Violation v : fine.getViolations()) {
                counts.merge(v.getRuleName(), 1, Integer::sum);
            }
        }
        return counts;
    }
}

public class Main {
    public static void main(String[] args) {
        Map<CarType, Double> speedLimits = new LinkedHashMap<>();
        speedLimits.put(CarType.PRIVATE, 80.0);
        speedLimits.put(CarType.TRUCK, 60.0);
        speedLimits.put(CarType.BUS, 70.0);

        List<Rule> rules = new ArrayList<>();
        rules.add(new SeatbeltRule(100));
        rules.add(new SpeedLimitRule(speedLimits, 300));

        QuRadar radar = new QuRadar(rules);

        List<CarObservation> observations = new ArrayList<>();
        observations.add(new CarObservation("ABC1234", LocalDate.now(), CarType.PRIVATE, 94, false));
        observations.add(new CarObservation("XYZ777", LocalDate.now(), CarType.TRUCK, 55, true));
        observations.add(new CarObservation("TRK555", LocalDate.now(), CarType.TRUCK, 72, true));
        observations.add(new CarObservation("BUS900", LocalDate.now(), CarType.BUS, 65, false));

        for (CarObservation obs : observations) {
            radar.observe(obs);
            System.out.println();
        }

        System.out.println("=== All fines (plate -> total amount) ===");
        for (Map.Entry<String, Double> e : radar.getAllPossibleFines().entrySet()) {
            System.out.println(e.getKey() + " -> " + e.getValue() + " EGP");
        }

        System.out.println();
        System.out.println("=== Violated rules (rule -> count) ===");
        for (Map.Entry<String, Integer> e : radar.getAllViolatedRules().entrySet()) {
            System.out.println(e.getKey() + " -> " + e.getValue());
        }
    }
}
