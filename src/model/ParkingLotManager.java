package model;

import storage.DataManager;

public class ParkingLotManager {

    public Vehicle findByPlate(String plate) {
        for (Vehicle vehicle : DataManager.registeredVehicles) {
            if (vehicle.getPlateNumber().equalsIgnoreCase(plate)) {
                return vehicle;
            }
        }
        return null;
    }

    public Ticket findActiveTicketByPlate(String plate) {
        for (Ticket ticket : DataManager.activeTickets) {
            if (ticket.getVehicle().getPlateNumber().equalsIgnoreCase(plate)) {
                return ticket;
            }
        }
        return null;
    }

    public ParkingSlot findAvailableSlotByType(Vehicle vehicle) {
        SlotType[] preferred;

        if (vehicle instanceof Car) {
            preferred = new SlotType[] { SlotType.COMPACT, SlotType.LARGE };
        } else if (vehicle instanceof EV) {
            preferred = new SlotType[] { SlotType.ELECTRIC, SlotType.COMPACT, SlotType.LARGE };
        } else if (vehicle instanceof Bike || vehicle instanceof Scooter) {
            preferred = new SlotType[] { SlotType.BIKE };
        } else if (vehicle instanceof Bicycle) {
            preferred = new SlotType[] { SlotType.Bicycle };
        } else {
            preferred = new SlotType[] { SlotType.LARGE };
        }

        for (SlotType t : preferred) {
            for (ParkingSlot slot : DataManager.parkingSlots) {
                if (slot.getType() == t && slot.isAvailable()) {
                    return slot;
                }
            }
        }
        return null;
    }
}
