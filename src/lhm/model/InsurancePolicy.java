package lhm.model;

import java.time.LocalDate;
import lhm.ocl.Ocl;

/**
 * An insurance policy held by a patient and issued by an insurer.
 *
 * OCL BR11:
 *   context InsurancePolicy
 *   inv validRates: self.coverRate >= 0 and self.coverRate <= 1 and self.surcharge >= 0
 *   context InsurancePolicy::calculateCover(issue : PrescriptionIssue) : Money
 *   post: result >= 0 and result <= issue.charge
 */
public class InsurancePolicy {

    private final String policyNo;
    private final Insurer insurer;      // 0..* -- 1
    private final double coverRate;     // share of the charge the insurer pays, 0..1
    private final double surcharge;     // extra rate added to the patient share
    private final Money claimLimit;     // largest claim the insurer will accept
    private final LocalDate validUntil;

    public InsurancePolicy(String policyNo, Insurer insurer, double coverRate,
                           double surcharge, Money claimLimit, LocalDate validUntil) {
        Ocl.inv(coverRate >= 0 && coverRate <= 1, "BR11", "Cover rate must be between 0 and 1");
        Ocl.inv(surcharge >= 0, "BR11", "Surcharge cannot be negative");
        this.policyNo = policyNo;
        this.insurer = insurer;
        this.coverRate = coverRate;
        this.surcharge = surcharge;
        this.claimLimit = claimLimit;
        this.validUntil = validUntil;
    }

    public boolean isValidOn(LocalDate date) {
        return !date.isAfter(validUntil);
    }

    /** The amount the insurer pays for this issue (zero if cover is refused). */
    public Money calculateCover(PrescriptionIssue issue) {
        Money charge = issue.getCharge();
        Money cover = insurer.confirmCover(this, charge) ? charge.times(coverRate) : Money.ZERO;
        Ocl.post(!cover.isNegative() && !cover.isGreaterThan(charge), "BR11",
                "Cover must be between 0 and the charge");
        return cover;
    }

    /** Surcharge the patient pays on top when the policy is used. */
    public Money calculateSurcharge(PrescriptionIssue issue) {
        return issue.getCharge().times(surcharge);
    }

    public String getPolicyNo() {
        return policyNo;
    }

    public Insurer getInsurer() {
        return insurer;
    }

    public double getCoverRate() {
        return coverRate;
    }

    public double getSurcharge() {
        return surcharge;
    }

    public Money getClaimLimit() {
        return claimLimit;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }
}
