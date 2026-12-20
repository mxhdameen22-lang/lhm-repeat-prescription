package lhm.payment;

import lhm.model.Money;
import lhm.model.TreatmentCourse;

/**
 * Bridge pattern - RefinedAbstraction. The case study says an additional
 * fee applies to re-start an existing treatment.
 */
public class RestartFeePayment extends Payment {

    public static final Money RESTART_FEE = Money.of("25.00");

    private final TreatmentCourse course;

    public RestartFeePayment(TreatmentCourse course, PaymentGateway gateway) {
        super(RESTART_FEE, "RST-" + course.getCourseId(), gateway);
        this.course = course;
    }

    @Override
    protected String description() {
        return "Re-start fee for course " + course.getCourseId();
    }
}
