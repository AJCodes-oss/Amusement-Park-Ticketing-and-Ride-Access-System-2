package model;

/**
 * INHERITANCE: a Ride is an Attraction with height/age restrictions and a queue.
 * ENCAPSULATION: queue numbers can only change through joinQueue()/leaveQueue().
 */
public class Ride extends Attraction {
    private static final long serialVersionUID = 1L;

    private int minHeight;   // cm
    private int maxHeight;   // cm
    private int minAge;
    private int capacity;    // maximum queue size
    private int queueCount;
    private int totalRiders; // visitors who have boarded
    private boolean vipOnly;

    public Ride(String name, int minHeight, int maxHeight, int minAge, int capacity, boolean vipOnly) {
        super(name);
        setHeightLimits(minHeight, maxHeight);
        setMinAge(minAge);
        setCapacity(capacity);
        this.vipOnly = vipOnly;
    }

    // ---- getters / setters (with validation) ----

    public int getMinHeight() {
        return minHeight;
    }

    public int getMaxHeight() {
        return maxHeight;
    }

    public void setHeightLimits(int minHeight, int maxHeight) {
        if (minHeight < 0 || maxHeight < minHeight) {
            throw new IllegalArgumentException("Invalid height limits.");
        }
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
    }

    public int getMinAge() {
        return minAge;
    }

    public void setMinAge(int minAge) {
        if (minAge < 0) {
            throw new IllegalArgumentException("Minimum age cannot be negative.");
        }
        this.minAge = minAge;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be at least 1.");
        }
        if (capacity < queueCount) {
            throw new IllegalArgumentException("Capacity cannot be lower than the current queue.");
        }
        this.capacity = capacity;
    }

    public int getQueueCount() {
        return queueCount;
    }

    public int getTotalRiders() {
        return totalRiders;
    }

    public boolean isVipOnly() {
        return vipOnly;
    }

    public void setVipOnly(boolean vipOnly) {
        this.vipOnly = vipOnly;
    }

    // ---- behaviour ----

    /**
     * Checks ride status, height and age for a visitor.
     * @return null if the visitor meets every restriction, otherwise the reason for denial.
     */
    public String checkRestrictions(Visitor visitor) {
        if (!isOpen()) {
            return getName() + " is currently " + getStatus() + ".";
        }
        if (visitor.getHeight() < minHeight) {
            return "Height " + visitor.getHeight() + " cm is below the minimum of " + minHeight + " cm.";
        }
        if (visitor.getHeight() > maxHeight) {
            return "Height " + visitor.getHeight() + " cm is above the maximum of " + maxHeight + " cm.";
        }
        if (visitor.getAge() < minAge) {
            return "Age " + visitor.getAge() + " is below the minimum age of " + minAge + ".";
        }
        return null;
    }

    /** Adds one visitor to the queue. Fails if the ride is not open or the queue is full. */
    public boolean joinQueue() {
        if (!isOpen() || queueCount >= capacity) {
            return false;
        }
        queueCount++;
        return true;
    }

    /** The next visitor reaches the front and boards the ride (counted as ride usage). */
    public boolean leaveQueue() {
        if (queueCount <= 0) {
            return false;
        }
        queueCount--;
        totalRiders++;
        return true;
    }

    /** Closing a ride or putting it under maintenance empties its queue. */
    @Override
    public void setStatus(RideStatus status) {
        super.setStatus(status);
        if (status != RideStatus.OPEN) {
            queueCount = 0;
        }
    }

    @Override
    public String describe() {
        return String.format("Height %d-%d cm, min age %d, capacity %d%s",
                minHeight, maxHeight, minAge, capacity, vipOnly ? ", VIP only" : "");
    }
}
