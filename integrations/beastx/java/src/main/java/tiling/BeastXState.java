package tiling;

import dr.evomodel.branchratemodel.BranchRateModel;
import dr.evomodel.tree.TreeModel;
import dr.inference.distribution.AbstractDistributionLikelihood;
import dr.inference.distribution.ParametricDistributionModel;
import dr.inference.loggers.Logger;
import dr.inference.model.AbstractModelLikelihood;
import dr.inference.model.Likelihood;
import dr.inference.model.Parameter;
import dr.inference.model.Statistic;
import org.phylospec.tiling.TypeToken;
import tiling.model.AgeCalibration;
import tiling.model.StartingTreeSpec;
import tiling.params.BeastXParam;
import tiling.xml.XmlPlan;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Intermediate state produced while evaluating BEAST X tiles.
 *
 * <p>Each tile adds the BEAST X objects or export metadata it creates, such as
 * state nodes, priors, tree priors, likelihoods, operators, loggers, and XML
 * generation information.</p>
 *
 * <p>This state is later consumed by {@link BeastXModel}, {@link tiling.mcmc.MCMCBuilder}, or
 * {@link tiling.xml.StateXmlGenerator}.</p>
 */
public class BeastXState {

    public final String runName;
    private final Path inputDirectory;
    private final Consumer<Path> inputObserver;

    // BEAST X parameters that are part of the MCMC state.
    public final Map<Parameter, TypeToken<?>> stateNodes;
    public final Map<String, Parameter> stateNodesByPhyloSpecName;

    // Deterministic or derived calculation nodes created by helper tiles.
    public final Map<Statistic, TypeToken<?>> calculationNodes;
    public final Map<String, Statistic> calculationNodesByPhyloSpecName;

    // Tree models keyed by their original PhyloSpec variable names.
    public final Map<String, TreeModel> treeModelsByPhyloSpecName;
    public final Map<Parameter, AbstractDistributionLikelihood> priorDistributions;
    public final Map<TreeModel, AbstractModelLikelihood> treePriorDistributions;
    public final Map<TreeModel, AbstractModelLikelihood> observedTreeDistributions;
    public final Map<TreeModel, StartingTreeSpec> startingTreeSpecs;

    /** Trees whose prior is conditioned on a fixed rootAge: their root must not move. */
    public final Set<TreeModel> rootConditionedTrees;

    /**
     * Trees whose prior is conditioned on a sampled rootAge, with that rootAge variable. The tree's
     * root height takes its place (see tiles.trees.RootAge).
     */
    public final Map<TreeModel, Parameter> sampledRootAges;
    public final List<AbstractDistributionLikelihood> calibrationPriorDistributions;

    /** Root-age calibrations by tree: the starting tree's root is placed inside them. */
    public final Map<TreeModel, AgeCalibration> rootCalibrations;

    /**
     * Clade-age calibrations by tree, keyed by the names of the clade's tips: the starting tree
     * makes each clade monophyletic and places its common ancestor inside the calibration.
     */
    public final Map<TreeModel, Map<Set<String>, AgeCalibration>> cladeCalibrations;
    public final List<Likelihood> likelihoodDistributions;

    // Clock models associated with each tree.
    public final Map<TreeModel, List<Parameter>> treeClockRateParameters;
    public final Map<TreeModel, List<Parameter>> treeStrictClockRateParameters;
    public final Map<TreeModel, RelaxedClockSpec> treeRelaxedClockModels;

    // Logger configuration collected from MCMC logger tiles.
    public final List<Logger> mcmcLoggers;
    public final List<ScreenLoggerSpec> screenLoggerSpecs;
    public final List<FileLoggerSpec> fileLoggerSpecs;
    public final List<TreeLoggerSpec> treeLoggerSpecs;

    public final OperatorConfig operatorConfig;
    public final XmlPlan xmlPlan;

    public long chainLength = 1_000_000;
    public Long randomSeed = null;
    public String outputPrefix = null;
    public long defaultLogEvery = 1000;

    private final Set<String> ids;

    public BeastXState(String runName) {
        this(runName, Path.of(""), path -> {});
    }

    public BeastXState(String runName, Path inputDirectory, Consumer<Path> inputObserver) {
        this.runName = runName;
        this.inputDirectory = inputDirectory;
        this.inputObserver = inputObserver;
        this.stateNodes = new HashMap<>();
        this.stateNodesByPhyloSpecName = new HashMap<>();
        this.calculationNodes = new HashMap<>();
        this.calculationNodesByPhyloSpecName = new HashMap<>();
        this.treeModelsByPhyloSpecName = new HashMap<>();
        this.priorDistributions = new HashMap<>();
        this.treePriorDistributions = new HashMap<>();
        this.observedTreeDistributions = new HashMap<>();
        this.startingTreeSpecs = new HashMap<>();
        this.rootConditionedTrees = Collections.newSetFromMap(new IdentityHashMap<>());
        this.sampledRootAges = new IdentityHashMap<>();
        this.calibrationPriorDistributions = new ArrayList<>();
        this.rootCalibrations = new IdentityHashMap<>();
        this.cladeCalibrations = new IdentityHashMap<>();
        this.likelihoodDistributions = new ArrayList<>();
        this.treeClockRateParameters = new HashMap<>();
        this.treeStrictClockRateParameters = new HashMap<>();
        this.treeRelaxedClockModels = new HashMap<>();
        this.mcmcLoggers = new ArrayList<>();
        this.screenLoggerSpecs = new ArrayList<>();
        this.fileLoggerSpecs = new ArrayList<>();
        this.treeLoggerSpecs = new ArrayList<>();
        this.operatorConfig = new OperatorConfig();
        this.xmlPlan = new XmlPlan();
        this.ids = new HashSet<>();
    }

    /*
    * Returns a unique BEAST X object ID based on the proposed name.
    *
    * If the proposed ID has already been used, a numeric suffix is appended,
    * */
    public String getAvailableID(String proposal) {
        if (!this.ids.contains(proposal)) {
            this.ids.add(proposal);
            return proposal;
        }

        int prefix = 2;
        while (this.ids.contains(proposal + "_" + prefix)) {
            prefix++;
        }

        proposal = proposal + "_" + prefix;
        this.ids.add(proposal);
        return proposal;
    }

    /*
    * Registers a BEAST X parameter as an MCMC state node.
    *
    * The parameter is stored both by BEAST X object identity and by its original
    * PhyloSpec variable name, so later tiles can refer back to it.
    * */
    public void addStateNode(BeastXParam stateNode, TypeToken<?> typeToken, String id) {
        Parameter parameter = stateNode.getParameter();
        parameter.setId(this.getAvailableID(id));
        this.stateNodes.put(parameter, typeToken);
        this.stateNodesByPhyloSpecName.put(id, parameter);
    }

    /** The id of a tree's root height parameter: the name of its sampled rootAge, if it has one. */
    public String rootHeightId(TreeModel tree) {
        Parameter rootAge = this.sampledRootAges.get(tree);
        return rootAge != null ? rootAge.getId() : tree.getId() + ".rootHeight";
    }

    // Registers a deterministic or derived statistic created during tiling.
    public void addCalculationNode(
            Statistic statistic,
            TypeToken<?> typeToken,
            String id
    ) {
        statistic.setId(this.getAvailableID(id));
        this.calculationNodes.put(statistic, typeToken);
        this.calculationNodesByPhyloSpecName.put(id, statistic);
    }

    /**
     * Sampled parameters whose prior is not a BEAST X model, such as a custom Distribution or a
     * truncated likelihood. BEAST X restores the value after a rejected proposal only for
     * parameters registered with a model, so the MCMC (in memory and in XML) registers these
     * through a dummy likelihood, which adds 0 to the posterior.
     */
    public List<Parameter> sampledParametersWithoutPriorModel() {
        List<Parameter> parameters = new ArrayList<>();

        for (Map.Entry<Parameter, AbstractDistributionLikelihood> entry : this.priorDistributions.entrySet()) {
            if (this.stateNodes.containsKey(entry.getKey()) && entry.getValue().getModel() == null) {
                parameters.add(entry.getKey());
            }
        }

        parameters.sort(Comparator.comparing(Parameter::getId));

        return parameters;
    }

    // Associates a parameter state node with its prior distribution.
    public void addPriorDistribution(
            BeastXParam stateNode,
            AbstractDistributionLikelihood distribution,
            String id
    ) {
        Parameter parameter = stateNode.getParameter();
        distribution.setId(this.getAvailableID(id));
        this.priorDistributions.put(parameter, distribution);
    }

    // Registers a tree model and its tree prior likelihood.
    public TreeModel addTreePriorDistribution(
            TreeModel treeModel,
            AbstractModelLikelihood likelihood,
            String id
    ) {
        return addTreePriorDistribution(
                treeModel,
                likelihood,
                StartingTreeSpec.fixedNewick(),
                id
        );
    }

    public TreeModel addTreePriorDistribution(
            TreeModel treeModel,
            AbstractModelLikelihood likelihood,
            StartingTreeSpec startingTreeSpec,
            String id
    ) {
        if (this.treeModelsByPhyloSpecName.containsKey(id)) {
            throw new IllegalArgumentException(
                    "Tree model already registered for PhyloSpec name: " + id
            );
        }

        treeModel.setId(this.getAvailableID(id));
        likelihood.setId(this.getAvailableID(id + "_prior"));
        this.treePriorDistributions.put(treeModel, likelihood);
        this.startingTreeSpecs.put(treeModel, startingTreeSpec);
        this.treeModelsByPhyloSpecName.put(id, treeModel);

        return treeModel;
    }

    /**
     * Registers a density evaluated on a fixed observed tree.
     *
     * <p>The tree is deliberately kept out of {@link #treePriorDistributions}:
     * that collection represents sampled trees and drives automatic tree
     * operator construction. The density still belongs to the model likelihood
     * and therefore contributes to the posterior.</p>
     */
    public TreeModel addObservedTreeDistribution(
            TreeModel treeModel,
            AbstractModelLikelihood likelihood,
            String treeId,
            String likelihoodId
    ) {
        if (this.treeModelsByPhyloSpecName.containsKey(treeId)) {
            throw new IllegalArgumentException(
                    "Tree model already registered for PhyloSpec name: " + treeId
            );
        }

        treeModel.setId(this.getAvailableID(treeId));
        likelihood.setId(this.getAvailableID(likelihoodId));

        this.observedTreeDistributions.put(treeModel, likelihood);
        this.treeModelsByPhyloSpecName.put(treeId, treeModel);
        this.startingTreeSpecs.put(treeModel, StartingTreeSpec.fixedNewick());

        return treeModel;
    }

    // Adds a calibration prior, such as an MRCA or root-age calibration.
    public void addCalibrationPriorDistribution(
            AbstractDistributionLikelihood likelihood,
            String id
    ) {
        likelihood.setId(this.getAvailableID(id));
        this.calibrationPriorDistributions.add(likelihood);
    }

    /** Records a root-age calibration; several calibrations of one root keep their overlap. */
    public void addRootCalibration(TreeModel treeModel, AgeCalibration calibration) {
        this.rootCalibrations.merge(treeModel, calibration, AgeCalibration::intersect);
    }

    /** Records a clade-age calibration; several calibrations of one clade keep their overlap. */
    public void addCladeCalibration(TreeModel treeModel, Set<String> clade, AgeCalibration calibration) {
        this.cladeCalibrations
                .computeIfAbsent(treeModel, tree -> new LinkedHashMap<>())
                .merge(Set.copyOf(clade), calibration, AgeCalibration::intersect);
    }

    // Adds a data likelihood component to the model.
    public void addLikelihoodDistribution(
            Likelihood likelihood,
            String id
    ) {
        likelihood.setId(this.getAvailableID(id));
        this.likelihoodDistributions.add(likelihood);
    }

    // Records a clock-rate parameter associated with a tree.
    public void addTreeClockRateParameter(
            TreeModel treeModel,
            Parameter clockRateParameter
    ) {
        this.treeClockRateParameters
                .computeIfAbsent(treeModel, ignored -> new ArrayList<>())
                .add(clockRateParameter);
    }

    // Records a strict-clock rate parameter and its general tree/clock association.
    public void addTreeStrictClockRateParameter(
            TreeModel treeModel,
            Parameter clockRateParameter
    ) {
        addTreeClockRateParameter(treeModel, clockRateParameter);
        this.treeStrictClockRateParameters
                .computeIfAbsent(treeModel, ignored -> new ArrayList<>())
                .add(clockRateParameter);
    }

    // Records the relaxed-clock model associated with a tree.
    public void addTreeRelaxedClockModel(
            TreeModel treeModel,
            BranchRateModel relativeRelaxedClock,
            Parameter rateCategoriesParameter,
            ParametricDistributionModel distributionModel,
            Parameter clockRateParameter
    ) {
        this.treeRelaxedClockModels.put(
                treeModel,
                new RelaxedClockSpec(
                        treeModel,
                        relativeRelaxedClock,
                        rateCategoriesParameter,
                        distributionModel,
                        clockRateParameter
                )
        );
    }
    
    /** A relative input belongs to the source file; the CLI also protects that file during export. */
    public Path resolveInput(String file) {
        Path path = inputDirectory.resolve(file);
        inputObserver.accept(path);
        return path;
    }

    /** Fill only missing logger kinds on the freshly built export state, before XML planning. */
    public void configureDefaultXmlLoggers(String fallbackPrefix) {
        String prefix = outputPrefix == null ? fallbackPrefix : outputPrefix;
        if (screenLoggerSpecs.isEmpty() || fileLoggerSpecs.isEmpty()) {
            List<String> columns = new ArrayList<>();
            boolean hasLikelihood = !likelihoodDistributions.isEmpty() || !observedTreeDistributions.isEmpty();
            if (hasLikelihood) columns.add("posterior");
            columns.add("prior");
            if (hasLikelihood) columns.add("likelihood");
            for (String tree : treeModelsByPhyloSpecName.keySet().stream().sorted().toList()) {
                columns.add(tree + ".height");
                columns.add(tree + ".treeLength");
            }
            columns.addAll(stateNodesByPhyloSpecName.keySet().stream().sorted().toList());
            if (screenLoggerSpecs.isEmpty()) addScreenLoggerSpec(defaultLogEvery, columns);
            if (fileLoggerSpecs.isEmpty()) addFileLoggerSpec(defaultLogEvery, prefix + ".log", columns);
        }
        if (treeLoggerSpecs.isEmpty() && !treePriorDistributions.isEmpty()) {
            addTreeLoggerSpec(defaultLogEvery, prefix + ".trees",
                    treeModelsByPhyloSpecName.keySet().stream().sorted().toList());
        }
    }

    public void addScreenLoggerSpec(long logEvery, List<String> parameterNames) {
        this.screenLoggerSpecs.add(new ScreenLoggerSpec(logEvery, parameterNames));
    }

    public void addFileLoggerSpec(long logEvery, String fileName, List<String> parameterNames) {
        this.fileLoggerSpecs.add(new FileLoggerSpec(logEvery, fileName, parameterNames));
    }

    public void addTreeLoggerSpec(long logEvery, String fileName, List<String> treeNames) {
        this.treeLoggerSpecs.addAll(treeLoggerSpecs(logEvery, fileName, treeNames));
    }

    /**
     * A BEAST X tree logger holds one tree, so several trees get one spec each, written to
     * the file name with the tree's name before its extension (out.trees becomes out.t1.trees).
     */
    public static List<TreeLoggerSpec> treeLoggerSpecs(long logEvery, String fileName, List<String> treeNames) {
        if (treeNames == null || treeNames.size() <= 1) {
            return List.of(new TreeLoggerSpec(logEvery, fileName, treeNames));
        }

        List<TreeLoggerSpec> specs = new ArrayList<>();
        for (String treeName : treeNames) {
            specs.add(new TreeLoggerSpec(logEvery, treeFileName(fileName, treeName), List.of(treeName)));
        }
        return specs;
    }

    static String treeFileName(String fileName, String treeName) {
        int dot = fileName.lastIndexOf('.');
        // A dot before the last path separator belongs to a directory, not to an extension.
        if (dot <= Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'))) {
            return fileName + "." + treeName;
        }
        return fileName.substring(0, dot) + "." + treeName + fileName.substring(dot);
    }

    // Complete BEAST X object bundle needed to represent a relaxed clock model.
    public record RelaxedClockSpec(
            TreeModel treeModel,
            BranchRateModel relativeRelaxedClock,
            Parameter rateCategoriesParameter,
            ParametricDistributionModel distributionModel,
            Parameter clockRateParameter
    ) {
    }
    /*
    * Default operator settings used when constructing BEAST X MCMC operators.
    *
    * These values can be overridden by operator-configuration tiles.
    * */
    public static class OperatorConfig {
        public double treeScaleFactor = 0.75;
        public double treeUniformNodeHeightWeight = 15.0;
        public double treeRandomWalkNodeHeightWeight = 15.0;
        public double treeRandomWalkNodeHeightSize = 0.05;

        public double parameterOperatorWeight = 1.0;
        public double parameterScaleFactor = 0.75;
        public double randomWalkWindowSize = 1.0;

        public double treeScaleWeight = 5.0;
        public double treeRootScaleWeight = 5.0;
        public double treeRootScaleFactor = 0.75;
        public double treeSubtreeSlideSize = 15.0;
        public double treeSubtreeSlideWeight = 15.0;
        public double treeNarrowExchangeWeight = 15.0;
        public double treeWideExchangeWeight = 5.0;
        public double treeWilsonBaldingWeight = 5.0;

        public double treeClockUpDownWeight = 5.0;
        public double treeClockUpDownScaleFactor = 0.75;

        // Updates one supported operator setting by name.
        public void set(String settingName, double value) {
            switch (settingName) {
                case "parameterOperatorWeight" -> this.parameterOperatorWeight = value;
                case "parameterScaleFactor" -> this.parameterScaleFactor = value;
                case "randomWalkWindowSize" -> this.randomWalkWindowSize = value;
                case "treeScaleWeight" -> this.treeScaleWeight = value;
                case "treeRootScaleWeight" -> this.treeRootScaleWeight = value;
                case "treeRootScaleFactor" -> this.treeRootScaleFactor = value;
                case "treeSubtreeSlideSize" -> this.treeSubtreeSlideSize = value;
                case "treeSubtreeSlideWeight" -> this.treeSubtreeSlideWeight = value;
                case "treeNarrowExchangeWeight" -> this.treeNarrowExchangeWeight = value;
                case "treeWideExchangeWeight" -> this.treeWideExchangeWeight = value;
                case "treeWilsonBaldingWeight" -> this.treeWilsonBaldingWeight = value;
                case "treeClockUpDownWeight" -> this.treeClockUpDownWeight = value;
                case "treeClockUpDownScaleFactor" -> this.treeClockUpDownScaleFactor = value;
                case "treeScaleFactor" -> this.treeScaleFactor = value;
                case "treeNodeHeightWeight" -> {
                    this.treeUniformNodeHeightWeight = value / 2.0;
                    this.treeRandomWalkNodeHeightWeight = value / 2.0;
                }
                case "treeUniformNodeHeightWeight" -> this.treeUniformNodeHeightWeight = value;
                case "treeRandomWalkNodeHeightWeight" -> this.treeRandomWalkNodeHeightWeight = value;
                case "treeRandomWalkNodeHeightSize" -> this.treeRandomWalkNodeHeightSize = value;
                default -> throw new IllegalArgumentException("Unsupported BEAST X operator setting: " + settingName);
            }
        }

        // Returns whether the given setting name is recognized by this config.
        public static boolean isSupportedSetting(String settingName) {
            return isWeight(settingName)
                    || isScaleFactor(settingName)
                    || isPositiveSetting(settingName);
        }

        public static boolean isWeight(String settingName) {
            return Set.of(
                    "parameterOperatorWeight",
                    "treeScaleWeight",
                    "treeRootScaleWeight",
                    "treeSubtreeSlideWeight",
                    "treeNarrowExchangeWeight",
                    "treeWideExchangeWeight",
                    "treeWilsonBaldingWeight",
                    "treeClockUpDownWeight",
                    "treeNodeHeightWeight",
                    "treeUniformNodeHeightWeight",
                    "treeRandomWalkNodeHeightWeight"
            ).contains(settingName);
        }

        public static boolean isScaleFactor(String settingName) {
            return Set.of(
                    "parameterScaleFactor",
                    "treeClockUpDownScaleFactor",
                    "treeScaleFactor",
                    "treeRootScaleFactor"
            ).contains(settingName);
        }

        public static boolean isPositiveSetting(String settingName) {
            return Set.of(
                    "randomWalkWindowSize",
                    "treeSubtreeSlideSize",
                    "treeRandomWalkNodeHeightSize"
            ).contains(settingName);
        }
    }

    public record ScreenLoggerSpec(long logEvery, List<String> parameterNames) {
    }

    public record FileLoggerSpec(long logEvery, String fileName, List<String> parameterNames) {
    }

    public record TreeLoggerSpec(long logEvery, String fileName, List<String> treeNames) {
    }
}
