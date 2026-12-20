package lhm.payment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.model.Insurer;
import lhm.model.Money;

/** Bridge pattern - ConcreteImplementor. The amount is billed straight to an insurer. */
public class InsurerDirectBilling implements PaymentGateway {

    private final Insurer insurer;
    private final List<String> claims = new ArrayList<>();

    public InsurerDirectBilling(Insurer insurer) {
        this.insurer = insurer;
    }

    @Override
    public boolean charge(Money amount, String reference) {
        claims.add(reference + " " + amount);
        return true;
    }

    @Override
    public boolean refund(Money amount, String reference) {
        claims.add("REFUND " + reference + " " + amount);
        return true;
    }

    @Override
    public String getName() {
        return "Direct billing to " + insurer.getName();
    }

    public List<String> getClaims() {
        return Collections.unmodifiableList(claims);
    }
}
