package lhm.payment;

import lhm.model.Money;

/**
 * Bridge pattern - Implementor.
 * How money is taken: card, cash at the surgery or direct billing to an insurer.
 */
public interface PaymentGateway {

    boolean charge(Money amount, String reference);

    boolean refund(Money amount, String reference);

    String getName();
}
