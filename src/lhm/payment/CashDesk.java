package lhm.payment;

import lhm.model.Money;

/** Bridge pattern - ConcreteImplementor. Cash taken at a surgery desk. */
public class CashDesk implements PaymentGateway {

    private final String surgeryName;
    private Money takings = Money.ZERO;

    public CashDesk(String surgeryName) {
        this.surgeryName = surgeryName;
    }

    @Override
    public boolean charge(Money amount, String reference) {
        takings = takings.plus(amount);
        return true;
    }

    @Override
    public boolean refund(Money amount, String reference) {
        if (amount.isGreaterThan(takings)) {
            return false;
        }
        takings = takings.minus(amount);
        return true;
    }

    @Override
    public String getName() {
        return "Cash desk at " + surgeryName;
    }

    public Money getTakings() {
        return takings;
    }
}
