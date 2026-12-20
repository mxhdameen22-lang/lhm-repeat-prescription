package lhm.payment;

import lhm.model.TreatmentCourse;

/** Bridge pattern - RefinedAbstraction: the agreed fee for a treatment course. */
public class TreatmentFeePayment extends Payment {

    private final TreatmentCourse course;

    public TreatmentFeePayment(TreatmentCourse course, PaymentGateway gateway) {
        super(course.totalCost(), "FEE-" + course.getCourseId(), gateway);
        this.course = course;
    }

    @Override
    protected String description() {
        return "Treatment fee for course " + course.getCourseId();
    }
}
