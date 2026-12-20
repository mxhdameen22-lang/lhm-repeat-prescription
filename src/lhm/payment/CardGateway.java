package lhm.payment;

import lhm.model.Money;

/**
 * Bridge pattern - ConcreteImplementor. Simulates a card terminal.
 * A card with too little available credit is declined.
 */
public class CardGateway implements PaymentGateway {

    private final String cardLast4;
    private Money availableCredit;

    public CardGateway(String cardLast4, Money availableCredit) {
        this.cardLast4 = cardLast4;
        this.availableCredit = availableCredit;
    }

    @Override
    public boolean charge(Money amount, String reference) {
        if (amount.isGreaterThan(availableCredit)) {
            return false; // declined
        }
        availableCredit = availableCredit.minus(amount);
        return true;
    }

    @Override
    public boolean refund(Money amount, String reference) {
        availableCredit = availableCredit.plus(amount);
        return true;
    }

    @Override
    public String getName() {
        return "Card ending " + cardLast4;
    }

    public Money getAvailableCredit() {
        return availableCredit;
    }
}
