package lhm;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/** Runs every test class in one go (right-click -> Test File in NetBeans). */
@RunWith(Suite.class)
@Suite.SuiteClasses({
    RepeatPrescriptionTest.class,
    LHMSystemUseCaseTest.class,
    OclConstraintsTest.class,
    PaymentBridgeTest.class,
    ObserverAndPolymorphismTest.class
})
public class AllTestsSuite {
}
