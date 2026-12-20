# OCL statements - Issue Repeat Prescription (BR01 - BR15)

-- BR01
context RepeatPrescription
inv ValidSchedule: self.intervalDays >= 1 and self.repeatsRemaining >= 0

-- BR02 (Prescription 1 -- 1..* PrescriptionLine)
context Prescription
inv AtLeastOneLine: self.lines->notEmpty()

-- BR03 (navigation to the authorising practitioner)
context RepeatPrescription
inv WithinPractitionerLimit:
    self.authorisedBy->notEmpty() and
    self.repeatsRemaining <= self.authorisedBy.maxRepeatsAllowed()

-- BR09 (PrescriptionLine 0..* -- 1 Medicine)
context PrescriptionLine
inv ValidLine: self.quantity > 0 and self.medicine->size() = 1

-- BR11
context InsurancePolicy
inv ValidRates: self.coverRate >= 0 and self.coverRate <= 1 and self.surcharge >= 0

-- BR13
context RepeatPrescription
inv OneIssuePerDay: self.issues->isUnique(i | i.issuedOn)

-- BR15 (Notification 0..* -- 1..* Person)
context Notification
inv HasRecipient: self.recipients->size() >= 1

-- BR04, BR05, BR13
context RepeatPrescription::issueNext(date : Date) : PrescriptionIssue
pre Eligible:  self.status = PrescriptionStatus::ACTIVE
               and self.repeatsRemaining > 0
               and self.course.isActive()
               and self.nextDueDate <= date
pre NotToday:  not self.issues->exists(i | i.issuedOn = date)
post ScheduleMoved:
               self.repeatsRemaining = self.repeatsRemaining@pre - 1
           and self.nextDueDate = self.nextDueDate@pre + self.intervalDays
           and self.issues->size() = self.issues@pre->size() + 1
           and result.oclIsNew() and result.issuedOn = date
           and (self.repeatsRemaining = 0
                implies self.status = PrescriptionStatus::COMPLETED)

-- BR06 (navigation patient -> allergies, patient -> courses -> items)
context LHMSystem::issueRepeatPrescription(rp : RepeatPrescription, date : Date)
        : PrescriptionIssue
pre NoAllergyConflict:
    rp.course.patient.allergies->forAll(a |
        rp.lines->forAll(l | l.medicine.activeIngredient <> a.substance))
pre NoHistoryConflict:
    rp.course.patient.courses.items
        ->select(i | i.oclIsKindOf(ClinicalReport))
        ->forAll(r | rp.lines->forAll(l |
            l.medicine.activeIngredient
                <> r.oclAsType(ClinicalReport).adverseReactionTo))

-- BR07, BR08
context RepeatPrescription::suspend(by : Practitioner, reason : String)
pre ReasonGiven: by <> null and reason.size() > 0
pre IsActive:    self.status = PrescriptionStatus::ACTIVE
post Suspended:  self.status = PrescriptionStatus::SUSPENDED
             and self.history->size() = self.history@pre->size() + 1
             and self.history->last().changedBy = by

context RepeatPrescription::cancel(by : Practitioner, reason : String)
pre ReasonGiven: by <> null and reason.size() > 0
pre NotFinal:    self.status = PrescriptionStatus::ACTIVE
              or self.status = PrescriptionStatus::SUSPENDED
post Cancelled:  self.status = PrescriptionStatus::CANCELLED

context RepeatPrescription::resume(by : Practitioner)
pre IsSuspended: by <> null and self.status = PrescriptionStatus::SUSPENDED
post Resumed:    self.status = PrescriptionStatus::ACTIVE

-- BR10 (collection operation over navigated lines)
context LHMSystem::calculateCharge(issue : PrescriptionIssue) : Money
post ChargeIsSum: result = issue.prescription.lines
                    ->collect(l | l.medicine.unitCost * l.quantity)->sum()
              and result >= 0

-- BR11
context InsurancePolicy::calculateCover(issue : PrescriptionIssue) : Money
post CoverInRange: result >= 0 and result <= issue.charge

-- BR12 (PrescriptionIssue 0..* -- 0..1 Surgery becomes exactly 1)
context PrescriptionIssue::markCollected(surgery : Surgery, idChecked : Boolean)
pre ReadyAndChecked: self.status = IssueStatus::READY
                 and surgery <> null and idChecked = true
post Collected:      self.status = IssueStatus::COLLECTED
                 and self.collectedAt = surgery

-- BR14
context Payment::pay() : Boolean
pre NotYetPaid: self.amount > 0 and self.paid = false
post PaidFlag:  result = self.paid
