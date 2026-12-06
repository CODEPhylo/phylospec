package tiling.model;

/**
 * The interval a root-age calibration, rootAge(tree) observed between [lower, upper], allows.
 * The starting tree's root is placed inside it, so that the initial posterior is not zero.
 */
public record RootCalibration(double lower, double upper) {

    /** Two calibrations of the same root both hold only where their intervals overlap. */
    public RootCalibration intersect(RootCalibration other) {
        return new RootCalibration(Math.max(lower, other.lower), Math.min(upper, other.upper));
    }
}
