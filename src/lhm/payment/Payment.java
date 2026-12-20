package lhm.payment;

import lhm.model.Money;
import lhm.ocl.Ocl;

/**
 * Bridge pattern - Abstraction.
 *
 * WHAT is being charged (the subclasses) is kept separate from HOW it is
 * paid (the PaymentGateway it holds). 3 charge types and 3 gateways need
 * 3 + 3 classes instead of 3 x 3.
 *
 * OCL BR14:
 *   context Payment::pay() : Boolean
 *   pre: self.amount > 0 and self.paid = false
 *   post: result = self.paid
 */
public abstract class Payment {

    private final Money amount;
    private final String reference;
    private final PaymentGateway gateway;   // the bridge
    private boolean paid;

    protected Payment(Money amount, String reference, PaymentGateway gateway) {
        if (gateway == null) {
            throw new IllegalArgumentException("A payment needs a gateway");
        }
        this.amount = amount;
        this.reference = reference;
        this.gateway = gateway;
    }

    /** Each refined abstraction describes what is being charged. */
    protected abstract String description();

    /** Template: validate, then delegate across the bridge to the gateway. */
    public boolean pay() {
        Ocl.pre(amount != null && amount.isGreaterThan(Money.ZERO), "BR14", "Payment amount must be greater than 0");
        Ocl.pre(!paid, "BR14", "Payment " + reference + " has already been paid");
        paid = gateway.charge(amount, reference + ": " + description());
        return paid;
    }

    public Money getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }

    /** The UML attribute "method" is the gateway's name. */
    public String getMethod() {
        return gateway.getName();
    }

    public PaymentGateway getGateway() {
        return gateway;
    }

    public boolean isPaid() {
        return paid;
    }

    @Override
    public String toString() {
        return description() + " " + amount + " via " + getMethod() + (paid ? " [PAID]" : " [NOT PAID]");
    }
}
