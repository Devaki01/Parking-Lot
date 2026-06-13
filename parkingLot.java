import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;

// --- Enums ---
enum VehicleType {
    CAR, MOTORBIKE, TRUCK
}

// --- Domain Models ---
abstract class Vehicle {
    private final String licensePlate;
    private final VehicleType type;

    public Vehicle(String licensePlate, VehicleType type) {
        this.licensePlate = licensePlate;
        this.type = type;
    }

    public String getLicensePlate() { return licensePlate; }
    public VehicleType getType() { return type; }
}

class Car extends Vehicle {
    public Car(String licensePlate) { super(licensePlate, VehicleType.CAR); }
}

class Motorbike extends Vehicle {
    public Motorbike(String licensePlate) { super(licensePlate, VehicleType.MOTORBIKE); }
}

class Truck extends Vehicle {
    public Truck(String licensePlate) { super(licensePlate, VehicleType.TRUCK); }
}

class ParkingSpot {
    private final int spotNumber;
    private final VehicleType supportedType;
    private boolean isAvailable;
    private Vehicle parkedVehicle;

    public ParkingSpot(int spotNumber, VehicleType supportedType) {
        this.spotNumber = spotNumber;
        this.supportedType = supportedType;
        this.isAvailable = true;
    }

    public boolean canFitVehicle(Vehicle vehicle) {
        return isAvailable && this.supportedType == vehicle.getType();
    }

    public void parkVehicle(Vehicle vehicle) {
        this.parkedVehicle = vehicle;
        this.isAvailable = false;
    }

    public void removeVehicle() {
        this.parkedVehicle = null;
        this.isAvailable = true;
    }

    public int getSpotNumber() { return spotNumber; }
    public VehicleType getSupportedType() { return supportedType; }
    public boolean isAvailable() { return isAvailable; }
}

class ParkingFloor {
    private final int floorNumber;
    private final List<ParkingSpot> spots;

    public ParkingFloor(int floorNumber, int numSpotsPerType) {
        this.floorNumber = floorNumber;
        this.spots = new ArrayList<>();
        
        // Initialize spots divided equally among types for demonstration
        int spotId = 1;
        for (int i = 0; i < numSpotsPerType; i++) spots.add(new ParkingSpot(spotId++, VehicleType.MOTORBIKE));
        for (int i = 0; i < numSpotsPerType; i++) spots.add(new ParkingSpot(spotId++, VehicleType.CAR));
        for (int i = 0; i < numSpotsPerType; i++) spots.add(new ParkingSpot(spotId++, VehicleType.TRUCK));
    }

    public ParkingSpot findAvailableSpot(Vehicle vehicle) {
        for (ParkingSpot spot : spots) {
            if (spot.canFitVehicle(vehicle)) {
                return spot;
            }
        }
        return null;
    }

    public Map<VehicleType, Integer> getAvailableCountByType() {
        Map<VehicleType, Integer> counts = new HashMap<>();
        for (VehicleType type : VehicleType.values()) counts.put(type, 0);
        
        for (ParkingSpot spot : spots) {
            if (spot.isAvailable()) {
                counts.put(spot.getSupportedType(), counts.get(spot.getSupportedType()) + 1);
            }
        }
        return counts;
    }

    public int getFloorNumber() { return floorNumber; }
    public List<ParkingSpot> getSpots() { return spots; }
}

class ParkingTicket {
    private final String ticketId;
    private final String licensePlate;
    private final int floorNumber;
    private final int spotNumber;
    private final LocalDateTime entryTime;

    public ParkingTicket(String licensePlate, int floorNumber, int spotNumber) {
        this.ticketId = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.licensePlate = licensePlate;
        this.floorNumber = floorNumber;
        this.spotNumber = spotNumber;
        this.entryTime = LocalDateTime.now();
    }

    public String getTicketId() { return ticketId; }
    public int getFloorNumber() { return floorNumber; }
    public int getSpotNumber() { return spotNumber; }
    public LocalDateTime getEntryTime() { return entryTime; }
}

// --- Pricing Engine ---
class PricingRules {
    // Hourly rates based on vehicle type
    private static final Map<VehicleType, Double> hourlyRates = Map.of(
        VehicleType.MOTORBIKE, 10.0,
        VehicleType.CAR, 20.0,
        VehicleType.TRUCK, 50.0
    );

    public static double calculateFee(VehicleType type, LocalDateTime entryTime, LocalDateTime exitTime) {
        long hours = Duration.between(entryTime, exitTime).toHours();
        if (hours == 0) hours = 1; // Minimum 1-hour charge rule
        return hours * hourlyRates.get(type);
    }
}

// --- System Controller ---
class ParkingService {
    private final List<ParkingFloor> floors;
    private final Map<String, ParkingTicket> activeTickets;
    private final Map<String, Vehicle> activeVehicles;

    public ParkingService(int numFloors, int spotsPerTypePerFloor) {
        this.floors = new ArrayList<>();
        this.activeTickets = new HashMap<>();
        this.activeVehicles = new HashMap<>();

        for (int i = 1; i <= numFloors; i++) {
            floors.add(new ParkingFloor(i, spotsPerTypePerFloor));
        }
    }

    // Operation 1: Park Vehicle
    public synchronized ParkingTicket parkVehicle(Vehicle vehicle) {
        for (ParkingFloor floor : floors) {
            ParkingSpot spot = floor.findAvailableSpot(vehicle);
            if (spot != null) {
                spot.parkVehicle(vehicle);
                ParkingTicket ticket = new ParkingTicket(vehicle.getLicensePlate(), floor.getFloorNumber(), spot.getSpotNumber());
                
                activeTickets.put(ticket.getTicketId(), ticket);
                activeVehicles.put(ticket.getTicketId(), vehicle);
                
                System.out.println("Vehicle [" + vehicle.getLicensePlate() + "] parked successfully.");
                return ticket;
            }
        }
        System.out.println("Parking Full! No available spots for type: " + vehicle.getType());
        return null;
    }

    // Operation 2: Remove Vehicle
    public synchronized double removeVehicle(String ticketId) {
        if (!activeTickets.containsKey(ticketId)) {
            System.out.println("Invalid Ticket ID: " + ticketId);
            return -1.0;
        }

        ParkingTicket ticket = activeTickets.remove(ticketId);
        Vehicle vehicle = activeVehicles.remove(ticketId);
        
        // Locate spot and free it
        ParkingFloor floor = floors.get(ticket.getFloorNumber() - 1);
        ParkingSpot spot = floor.getSpots().stream()
                .filter(s -> s.getSpotNumber() == ticket.getSpotNumber())
                .findFirst()
                .orElse(null);

        if (spot != null) {
            spot.removeVehicle();
        }

        // Simulate an arbitrary exit duration (e.g., 2 hours later) for testing fee calculations
        LocalDateTime dummyExitTime = ticket.getEntryTime().plusHours(3); 
        double fee = PricingRules.calculateFee(vehicle.getType(), ticket.getEntryTime(), dummyExitTime);
        
        System.out.println("Vehicle [" + vehicle.getLicensePlate() + "] removed from Floor " + ticket.getFloorNumber() + ", Spot " + ticket.getSpotNumber());
        return fee;
    }

    // Operation 3: Check Availability
    public void checkAvailability() {
        System.out.println("\n--- Current Parking Availability Status ---");
        for (ParkingFloor floor : floors) {
            System.out.println("Floor " + floor.getFloorNumber() + ":");
            Map<VehicleType, Integer> availableCount = floor.getAvailableCountByType();
            availableCount.forEach((type, count) -> 
                System.out.println("  > " + type + " spots available: " + count)
            );
        }
        System.out.println("-------------------------------------------");
    }
}

// --- Main Application Verification ---
public class ParkingLotSystem {
    public static void main(String[] args) {
        // Create system with 2 Floors, each containing 2 spots per vehicle type
        ParkingService system = new ParkingService(2, 2);

        // Check initial empty availability
        system.checkAvailability();

        // Instantiate test vehicles
        Vehicle myCar = new Car("MH-12-AB-1234");
        Vehicle deliveryTruck = new Truck("DL-01-XX-9999");
        Vehicle bike = new Motorbike("KA-03-HH-5555");

        // 1. Process Parking
        System.out.println("\n--- Attempting to Park Vehicles ---");
        ParkingTicket ticket1 = system.parkVehicle(myCar);
        if(ticket1 != null) {
            System.out.println("Issued Ticket: " + ticket1.getTicketId() + " -> Assigned Floor: " + ticket1.getFloorNumber() + ", Spot: " + ticket1.getSpotNumber());
        }

        ParkingTicket ticket2 = system.parkVehicle(deliveryTruck);
        ParkingTicket ticket3 = system.parkVehicle(bike);

        // Check vacancy tracking mid-session
        system.checkAvailability();

        // 2. Process Exiting & Billing
        System.out.println("\n--- Processing Vehicle Checkout ---");
        if (ticket1 != null) {
            double totalFee = system.removeVehicle(ticket1.getTicketId());
            System.out.println("Calculated Outbound Balance Due: $" + totalFee);
        }

        // Final check to confirm target metrics refreshed
        system.checkAvailability();
    }
}
