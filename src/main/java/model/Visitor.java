package model;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * ENCAPSULATION: all attributes are private; changes go through validated setters
 * and wallet methods so a Visitor can never reach an invalid state.
 */
public class Visitor implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String visitorId;
    private String name;
    private int age;
    private int height; // centimetres
    private double walletBalance;

    public Visitor(String visitorId, String name, int age, int height) {
        if (visitorId == null || visitorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Visitor ID cannot be empty.");
        }
        this.visitorId = visitorId;
        setName(name);
        setAge(age);
        setHeight(height);
        this.walletBalance = 0.0;
    }

    public String getVisitorId() {
        return visitorId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Visitor name cannot be empty.");
        }
        this.name = name.trim();
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        if (age < 1 || age > 120) {
            throw new IllegalArgumentException("Age must be between 1 and 120.");
        }
        this.age = age;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        if (height < 30 || height > 250) {
            throw new IllegalArgumentException("Height must be between 30 and 250 cm.");
        }
        this.height = height;
    }

    public double getWalletBalance() {
        return walletBalance;
    }

    /** Adds money to the wallet. The amount must be a positive number. */
    public void addFunds(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        double balance = BigDecimal.valueOf(walletBalance).add(BigDecimal.valueOf(amount)).doubleValue();
        if (!Double.isFinite(balance)) {
            throw new IllegalArgumentException("This amount exceeds the wallet limit.");
        }
        walletBalance = balance;
    }

    /** Removes money from the wallet. Returns false (and changes nothing) if funds are insufficient. */
    public boolean deductFunds(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        BigDecimal balance = BigDecimal.valueOf(walletBalance).subtract(BigDecimal.valueOf(amount));
        if (balance.signum() < 0) {
            return false;
        }
        walletBalance = balance.doubleValue();
        return true;
    }

    @Override
    public String toString() {
        return String.format("%s - %s (age %d, %d cm)", visitorId, name, age, height);
    }
}
