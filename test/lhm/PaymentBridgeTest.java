package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import lhm.model.Consultant;
import lhm.model.Insurer;
import lhm.model.Money;
import lhm.model.TreatmentCourse;
import lhm.model.Consultation;
import lhm.payment.CardGateway;
import lhm.payment.CashDesk;
import lhm.payment.InsurerDirectBilling;
import lhm.payment.Payment;
import lhm.payment.PaymentGateway;
import lhm.payment.RestartFeePayment;
import lhm.payment.TreatmentFeePayment;
import org.junit.Before;
import org.junit.Test;

/** Tests for the Bridge pattern: any charge type works with any gateway. */
public class PaymentBridgeTest {

    private TreatmentCourse course;

    @Before
    public void setUp() {
        Consultant c = Fixtures.consultant();
        course = Fixtures.course(Fixtures.patient("P1"), c);
        course.addItem(new Consultation("Review", Money.of("120.00")));
    }

    @Test
    public void everyChargeTypeWorksWithEveryGateway() {
        PaymentGateway[] gateways = {
            new CardGateway("1111", Money.of("1000.00")),
            new CashDesk("Kensington"),
            new InsurerDirectBilling(new Insurer("Thames"))
        };
        for (PaymentGateway g : gateways) {
            Payment fee = new TreatmentFeePayment(course, g);
            Payment restart = new RestartFeePayment(course, g);
            assertTrue(fee.pay());
            assertTrue(restart.pay());
            assertEquals(g.getName(), fee.getMethod());
        }
    }

    @Test
    public void restartFeeIsTheFixedAdditionalFee() {
        Payment restart = new RestartFeePayment(course, new CashDesk("S1"));
        assertEquals(RestartFeePayment.RESTART_FEE, restart.getAmount());
    }

    @Test
    public void cardDeclinedWhenCreditTooLow() {
        CardGateway card = new CardGateway("2222", Money.of("50.00"));
        Payment fee = new TreatmentFeePayment(course, card);   // 120.00
        assertFalse(fee.pay());
        assertFalse(fee.isPaid());
        assertEquals(Money.of("50.00"), card.getAvailableCredit());
    }

    @Test
    public void cashDeskKeepsTakings() {
        CashDesk desk = new CashDesk("S1");
        new TreatmentFeePayment(course, desk).pay();
        new RestartFeePayment(course, desk).pay();
        assertEquals(Money.of("145.00"), desk.getTakings());
    }

    @Test
    public void insurerBillingRecordsTheClaim() {
        InsurerDirectBilling billing = new InsurerDirectBilling(new Insurer("Thames"));
        new TreatmentFeePayment(course, billing).pay();
        assertEquals(1, billing.getClaims().size());
        assertTrue(billing.getClaims().get(0).contains(course.getCourseId()));
    }
}
