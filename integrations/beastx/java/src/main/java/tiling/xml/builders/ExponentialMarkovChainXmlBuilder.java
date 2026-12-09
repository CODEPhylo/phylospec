package tiling.xml.builders;

import dr.inference.model.Parameter;
import tiling.BeastXState;
import tiling.model.ExponentialMarkovChainLikelihood;
import tiling.xml.XmlElement;

/**
 * Builds the XML prior of an ExponentialMarkovChain. The chain is initialMean followed by the
 * values, as in {@link ExponentialMarkovChainLikelihood}:
 *
 * <pre>{@code
 * <exponentialMarkovLikelihood id="x_prior" jeffreys="false" reverse="false">
 *     <chainParameter>
 *         <compoundParameter id="x_prior_chain">
 *             <parameter id="x_prior_initialMean" value="2.0"/>
 *             <parameter idref="x"/>
 *         </compoundParameter>
 *     </chainParameter>
 * </exponentialMarkovLikelihood>
 * }</pre>
 */
public class ExponentialMarkovChainXmlBuilder {

    public XmlElement buildPrior(
            BeastXState state,
            Parameter values,
            ExponentialMarkovChainLikelihood likelihood
    ) {
        String priorId =
                likelihood.getId();

        Parameter initialMean =
                likelihood.getInitialMean();

        // A sampled initial mean is referenced, so the chain follows it; a fixed one is written inline.
        XmlElement initialMeanElement =
                state.stateNodes.containsKey(initialMean)
                        ? XmlElement.ref("parameter", parameterId(initialMean))
                        : XmlElement.element("parameter")
                                .withId(priorId + "_initialMean")
                                .withAttribute("value", format(initialMean.getParameterValue(0)));

        return XmlElement.element("exponentialMarkovLikelihood")
                .withId(priorId)
                .withAttribute("jeffreys", "false")
                .withAttribute("reverse", "false")
                .withChild(
                        XmlElement.element("chainParameter")
                                .withChild(
                                        XmlElement.element("compoundParameter")
                                                .withId(priorId + "_chain")
                                                .withChild(initialMeanElement)
                                                .withChild(XmlElement.ref("parameter", parameterId(values)))
                                )
                );
    }

    private static String parameterId(Parameter parameter) {
        String id =
                parameter.getId();

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Cannot serialize unnamed BEAST X parameter.");
        }

        return id;
    }

    private static String format(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Cannot serialize a non-finite initial mean as a BEAST X XML number.");
        }

        return Double.toString(value);
    }
}
