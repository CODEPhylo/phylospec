import dr.inference.mcmc.MCMC;
import dr.inference.operators.OperatorSchedule;
import org.junit.jupiter.api.Test;
import tiling.BeastXModel;
import tiling.mcmc.MCMCBuilder;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Operator tuning must settle during the run. With BEAST X's default schedule (log) the tuning
 * keeps following the recent state, and a sampled Gamma shape with its Gamma-distributed child
 * came out 3.6% too low; the linear schedule is used in memory and in the exported XML.
 */
class BeastXOperatorScheduleTest {

    private static final String SOURCE = """
            PositiveReal k ~ Gamma(shape=10.0, rate=5.0)
            PositiveReal x ~ Gamma(shape=k, rate=2.0)
            """;

    @Test
    void inMemoryScheduleUsesLinearTuning() throws Exception {
        BeastXModel model = XmlTestSupport.buildModel("operatorSchedule", SOURCE);

        MCMC mcmc = new MCMCBuilder(1).build(model);

        assertEquals(OperatorSchedule.OptimizationTransform.LINEAR,
                mcmc.getOperatorSchedule().getOptimizationTransform());
    }

    @Test
    void xmlScheduleUsesLinearTuning() throws Exception {
        Path xmlPath = XmlTestSupport.xmlPath("operatorSchedule");
        Path logPath = XmlTestSupport.logPath("operatorSchedule");
        XmlTestSupport.prepare(xmlPath, logPath);

        String xml = XmlTestSupport.buildAndWriteXml("operatorSchedule", SOURCE + """
                mcmc {
                    Sampler sampler = mcmc(chainLength=10)
                    Logger fileLogger = fileLogger(logEvery=1, file="%s", parameters=[k, x])
                }
                """.formatted(XmlTestSupport.unixPath(logPath)), xmlPath);

        assertTrue(xml.contains("<operators id=\"operators\" optimizationSchedule=\"linear\">"), xml);

        // BEAST X must accept the schedule when it parses and runs the XML.
        XmlTestSupport.runXml(xmlPath);
    }
}
