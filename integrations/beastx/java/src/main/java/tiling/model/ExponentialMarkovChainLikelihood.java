package tiling.model;

import dr.inference.distribution.AbstractDistributionLikelihood;
import dr.inference.distribution.ExponentialMarkovModel;
import dr.inference.model.CompoundParameter;
import dr.inference.model.Parameter;

/**
 * PhyloSpec's ExponentialMarkovChain as a prior: x[1] ~ Exp(mean = initialMean) and
 * x[i] ~ Exp(mean = x[i-1]).
 *
 * <p>BEAST X's {@link ExponentialMarkovModel} gives the first value of its chain no density, so
 * its chain is initialMean followed by the values. The density is computed by that model, and the
 * XML writes the same chain to {@code exponentialMarkovLikelihood}. This class only lets the
 * model be registered as the prior of the values.</p>
 */
public class ExponentialMarkovChainLikelihood extends AbstractDistributionLikelihood {

    private final ExponentialMarkovModel model;
    private final Parameter initialMean;

    public ExponentialMarkovChainLikelihood(Parameter initialMean, Parameter values) {
        this(
                new ExponentialMarkovModel(
                        new CompoundParameter(null, new Parameter[] {initialMean, values}),
                        false,
                        false,
                        1.0
                ),
                initialMean
        );
    }

    private ExponentialMarkovChainLikelihood(ExponentialMarkovModel model, Parameter initialMean) {
        super(model);
        this.model = model;
        this.initialMean = initialMean;
    }

    public Parameter getInitialMean() {
        return this.initialMean;
    }

    @Override
    public double calculateLogLikelihood() {
        return this.model.getLogLikelihood();
    }
}
