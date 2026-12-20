package lhm.payment;

import lhm.model.PrescriptionIssue;

/** Bridge pattern - RefinedAbstraction: the patient's share for one prescription issue. */
public class RepeatPrescriptionPayment extends Payment {

    private final PrescriptionIssue issue;

    public RepeatPrescriptionPayment(PrescriptionIssue issue, PaymentGateway gateway) {
        super(issue.getPatientShare(), "PAY-" + issue.getIssueId(), gateway);
        this.issue = issue;
    }

    @Override
    protected String description() {
        return "Repeat prescription " + issue.getIssueId();
    }

    public PrescriptionIssue getIssue() {
        return issue;
    }
}
