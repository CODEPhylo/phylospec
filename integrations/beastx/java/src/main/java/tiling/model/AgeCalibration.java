package tiling.model;

/**
 * The interval an age calibration, such as rootAge(tree) or mrca(clade, tree) observed between
 * [lower, upper], allows. The starting tree places the calibrated node inside it, so that the
 * initial posterior is not zero.
 */
public record AgeCalibration(double lower, double upper) {

    /** Two calibrations of the same node both hold only where their intervals overlap. */
    public AgeCalibration intersect(AgeCalibration other) {
        return new AgeCalibration(Math.max(lower, other.lower), Math.min(upper, other.upper));
    }
}
