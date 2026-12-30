// sealed -> non-sealed classes and interfaces -> freely extensible subclasses.
sealed interface Vehicle permits Car, Bike {
    int wheels();
    String kind();
}

non-sealed class Car implements Vehicle {
    private final int seats;
    Car(int seats) { this.seats = seats; }
    public int wheels() { return 4; }
    public String kind() { return "car with " + seats + " seats"; }
    int seats() { return seats; }
}

final class SportsCar extends Car {
    SportsCar() { super(2); }
    @Override public String kind() { return "sports car with " + seats() + " seats"; }
}

final class Truck extends Car {
    Truck() { super(3); }
    @Override public String kind() { return "truck with " + seats() + " seats"; }
}

non-sealed interface Bike extends Vehicle {
    default String kind() { return "bike"; }
}

final class RoadBike implements Bike {
    public int wheels() { return 2; }
}

final class CargoBike implements Bike {
    public int wheels() { return 2; }
    @Override public String kind() { return "cargo bike"; }
}

class NonSealedChain {
    static String describe(Vehicle vehicle) {
        if (vehicle instanceof Bike bike) return "opens " + bike.kind();
        if (vehicle instanceof SportsCar sports) return "fast " + sports.seats();
        if (vehicle instanceof Truck truck) return "haul " + truck.seats();
        if (vehicle instanceof Car car) return "plain " + car.seats();
        return "vehicle " + vehicle.wheels();
    }

    public static void main(String[] args) {
        Vehicle[] all = { new SportsCar(), new Truck(), new RoadBike(), new CargoBike(), new Car(5) };
        for (Vehicle vehicle : all) {
            System.out.println(vehicle.getClass().getSimpleName() + " wheels=" + vehicle.wheels() + " " + vehicle.kind());
            System.out.println("  " + describe(vehicle));
        }
        Vehicle first = all[0];
        Car car = (Car) first;
        System.out.println("cast seats=" + car.seats());
        System.out.println("first is Bike=" + (first instanceof Bike));
        System.out.println("bike is Car=" + (all[2] instanceof Car));
        System.out.println("sports is Car=" + (all[0] instanceof Car));
    }
}
