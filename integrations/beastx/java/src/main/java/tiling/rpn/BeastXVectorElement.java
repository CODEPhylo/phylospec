package tiling.rpn;

import dr.inference.model.MaskedParameter;
import dr.inference.model.Parameter;

/**
 * A live, one-element view of a sampled vector parameter, written to XML as a BEAST X
 * maskedParameter. It keeps the vector and the element so the XML can be written from them.
 */
public class BeastXVectorElement extends MaskedParameter {

    private final Parameter vector;
    private final int index;

    /**
     * @param index the zero-based element of {@code vector}
     */
    public BeastXVectorElement(Parameter vector, int index) {
        super(vector, mask(vector.getDimension(), index), true);
        this.vector = vector;
        this.index = index;
    }

    public Parameter getVector() {
        return this.vector;
    }

    /** The zero-based element of the vector. */
    public int getIndex() {
        return this.index;
    }

    /** The mask that keeps only the element: 1 at {@code index}, 0 elsewhere. */
    public static Parameter mask(int dimension, int index) {
        Parameter mask = new Parameter.Default(dimension, 0.0);
        mask.setParameterValue(index, 1.0);
        return mask;
    }
}
