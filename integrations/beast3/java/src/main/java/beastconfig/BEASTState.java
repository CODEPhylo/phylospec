package beastconfig;

import beast.base.core.*;
import beast.base.evolution.alignment.Taxon;
import beast.base.evolution.tree.Tree;
import beast.base.inference.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;
import org.phylospec.tiling.TypeToken;
import org.phylospec.tiling.mcmc.FileLoggerSpec;
import org.phylospec.tiling.mcmc.McmcSamplerSpec;
import org.phylospec.tiling.mcmc.OutputPaths;
import org.phylospec.tiling.mcmc.ScreenLoggerSpec;
import org.phylospec.tiling.mcmc.TreeLoggerSpec;

/// Manages the BEAST state that is built up incrementally during tiling.
///
/// Tracks state nodes, calculation nodes, distributions, operators, and loggers.
/// Provides utilities for assigning unique IDs, wiring inputs, and initializing
/// BEAST objects in the correct order.
public class BEASTState {

    public final String runName;
    private final Path sourceDirectory;
    private final OutputPaths outputPaths;
    private final boolean xmlExport;
    private BiConsumer<String, Path> inputObserver = (reference, path) -> {};
    public String outputPrefix;
    public Long randomSeed;
    /** Optional adapter preparation of the initialized graph immediately before XML serialization. */
    public java.lang.Runnable prepareXml;

    private final List<BEASTObject> beastObjects;
    private final Set<BEASTObject> initializedBeastObjects;
    private final Set<String> ids;
    private final Map<String, Taxon> taxa = new HashMap<>();

    public final HashMap<StateNode, TypeToken<?>> stateNodes;
    public final HashMap<CalculationNode, TypeToken<?>> calculationNodes;

    public final HashMap<StateNode, Distribution> priorDistributions;
    public final List<Distribution> likelihoodDistributions;

    public final List<Operator> operators;

    private McmcSamplerSpec samplerSpec;
    public final List<ScreenLoggerSpec<BEASTObject>> screenLoggerSpecs;
    public final List<FileLoggerSpec<BEASTObject>> fileLoggerSpecs;
    public final List<TreeLoggerSpec<Tree>> treeLoggerSpecs;
    private final List<Integer> defaultFileTreeLoggerIndices = new ArrayList<>();

    /// The loggers built from the specs, cached so that they are only built once.
    private List<beast.base.inference.Logger> builtLoggers;

    /**
     * Creates a new BEAST state with the given run name.
     */
    public BEASTState(String runName) {
        this(runName, Path.of("").toAbsolutePath().normalize());
    }

    /**
     * Creates a state whose relative input paths are resolved from the directory containing the
     * PhyloSpec source file.
     */
    public BEASTState(String runName, Path sourceDirectory) {
        this(runName, sourceDirectory, (OutputPaths) null);
    }

    /** Creates a managed state when outputDirectory is supplied; null preserves legacy behavior. */
    public BEASTState(String runName, Path sourceDirectory, Path outputDirectory) {
        this(runName, sourceDirectory, outputDirectory == null ? null : new OutputPaths(outputDirectory));
    }

    /** Creates a managed state writing to the given outputs; null preserves legacy behavior. */
    public BEASTState(String runName, Path sourceDirectory, OutputPaths outputPaths) {
        this(runName, sourceDirectory, outputPaths, false);
    }

    public static BEASTState forXmlExport(String runName, Path sourceDirectory) {
        return new BEASTState(runName, sourceDirectory, null, true);
    }

    public boolean isXmlExport() {
        return xmlExport;
    }

    private BEASTState(String runName, Path sourceDirectory, OutputPaths outputPaths, boolean xmlExport) {
        this.runName = runName;
        this.xmlExport = xmlExport;
        this.outputPaths = outputPaths;
        this.outputPrefix = resolveOutputPath(runName);
        this.sourceDirectory = Objects.requireNonNull(sourceDirectory, "sourceDirectory")
                .toAbsolutePath()
                .normalize();
        this.stateNodes = new HashMap<>();
        this.calculationNodes = new HashMap<>();
        this.priorDistributions = new HashMap<>();
        this.likelihoodDistributions = new ArrayList<>();
        this.operators = new ArrayList<>();
        this.beastObjects = new ArrayList<>();
        this.ids = new HashSet<>();
        this.initializedBeastObjects = new HashSet<>();
        this.screenLoggerSpecs = new ArrayList<>();
        this.fileLoggerSpecs = new ArrayList<>();
        this.treeLoggerSpecs = new ArrayList<>();
    }

    /**
     * The taxon with this name, the same object every time. Exported XML identifies a taxon by its
     * name, so two taxa of the same name would be written as two IDs and the second one renamed.
     */
    public Taxon taxon(String name) {
        return taxa.computeIfAbsent(name, Taxon::new);
    }

    /** Resolves a file named by the model, preserving absolute paths. */
    public Path resolvePath(String path) {
        Path requested = Path.of(path);
        Path resolved = requested.isAbsolute()
                ? requested.normalize()
                : sourceDirectory.resolve(requested).normalize();
        inputObserver.accept(path, resolved);
        return resolved;
    }

    /** Observes actual runtime file references, including computed filenames. */
    public void setInputObserver(BiConsumer<String, Path> inputObserver) {
        this.inputObserver = Objects.requireNonNull(inputObserver, "inputObserver");
    }

    /**
     * Resolves output names against the working directory of a managed run. BEAST replaces
     * {@code $(tree)} in a logger's file name only when it opens the file, so such names are rejected:
     * the checked and recorded name would differ from the written file.
     */
    public String resolveOutputPath(String path) {
        if (outputPaths == null) return path;
        if (path != null && path.contains("$(tree)")) {
            throw new IllegalArgumentException(
                    "BEAST file name templates like $(tree) are not supported in output names: " + path
                            + ". Give every tree logger its own file name instead.");
        }
        return outputPaths.resolve(path);
    }

    /**
     * Checks logger and state destinations together before native output begins. BEAST writes the
     * state to {@code <stateFile>.new} before moving it into place, so that file is reserved too. No
     * destination may lie inside the record folder of the run.
     */
    public void prepareOutputFiles(List<Logger> loggers, String stateFile, Path recordDirectory)
            throws java.io.IOException {
        if (outputPaths == null) return;
        List<String> files = new ArrayList<>(loggers.stream()
                .map(logger -> logger.fileNameInput.get())
                .filter(name -> name != null && !name.isEmpty())
                .toList());
        files.add(stateFile + ".new");
        outputPaths.prepare(files, stateFile, recordDirectory);
    }

    /**
     * Gets the next available ID based on the proposed ID.
     */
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

    /**
     * Adds a new object to the BEAST object store and wraps it into a VirtualBEASTObject if necessary.
     */
    private BEASTObject addBEASTObject(Object object) {
        BEASTObject beastObject = BEASTObjectStore.INSTANCE.getBEASTObject(object);
        this.beastObjects.add(beastObject);
        return beastObject;
    }

    /**
     * Discards an intermediate object that was wired while constructing a larger BEAST object but
     * must not itself be initialized or included in the final analysis graph.
     *
     * <p>This is intentionally limited to objects that have not been registered as state nodes,
     * distributions, calculation nodes, or operators. It is primarily used when one unbound
     * distribution is consumed as the structural input of another distribution.
     */
    public void discardIntermediateObject(Object object) {
        BEASTObject beastObject = BEASTObjectStore.INSTANCE.getBEASTObject(object);
        if (this.stateNodes.containsKey(beastObject)
                || this.calculationNodes.containsKey(beastObject)
                || this.priorDistributions.containsKey(beastObject)
                || this.priorDistributions.containsValue(beastObject)
                || this.likelihoodDistributions.contains(beastObject)
                || this.operators.contains(beastObject)) {
            throw new IllegalArgumentException(
                    "Cannot discard a BEAST object after it has been registered in the analysis graph.");
        }

        for (BEASTInterface inputObject : beastObject.listActiveBEASTObjects()) {
            inputObject.getOutputs().remove(beastObject);
        }
        this.beastObjects.removeIf(candidate -> candidate == beastObject);
        this.initializedBeastObjects.remove(beastObject);
    }

    /**
     * Initializes a BEAST object.
     */
    public void initBEASTObject(Object object) {
        BEASTObject beastObject = BEASTObjectStore.INSTANCE.getBEASTObject(object);

        if (this.initializedBeastObjects.contains(beastObject)) return;

        beastObject.determindClassOfInputs();
        beastObject.validateInputs();
        beastObject.initAndValidate();
        this.initializedBeastObjects.add(beastObject);
    }

    /**
     * Sets the given input of the beast object to the value.
     * If value does not have an ID yet, it is tried to construct one based on the beastObject ID if possible.
     * Furthermore, value is initialized.
     */
    public <T> void setInput(BEASTObject beastObject, Input<T> input, T value) {
        input.setValue(value, beastObject);

        // set id
        if (beastObject.getID() != null && value instanceof BEASTObject beastValue && beastValue.getID() == null) {
            String valueId = beastObject.getID() + "_" + input.getName();
            beastValue.setID(this.getAvailableID(valueId));
        }

        // add beast object to outputs of input
        this.addBEASTObject(value).getOutputs().add(beastObject);
        this.addBEASTObject(beastObject);

        // initialize the input
        this.initBEASTObject(value);
    }

    /**
     * Adds a given state node to the BEAST state without registering any operators for it. The
     * caller is responsible for adding operators via {@link #addOperators}.
     */
    public void addStateNodeWithoutOperators(StateNode stateNode, TypeToken<?> typeToken, String id) {
        stateNode.setID(this.getAvailableID(id));
        this.addBEASTObject(stateNode);
        this.stateNodes.put(stateNode, typeToken);
    }

    /**
     * Adds a given calculation node to the BEAST state.
     */
    public void addCalculationNode(CalculationNode calculationNode, TypeToken<?> typeToken, String id) {
        calculationNode.setID(this.getAvailableID(id));
        this.addBEASTObject(calculationNode);
        this.calculationNodes.put(calculationNode, typeToken);
    }

    /**
     * Adds a given prior distribution to the BEAST state.
     */
    public void addPriorDistribution(StateNode stateNode, Distribution distribution, String id) {
        distribution.setID(this.getAvailableID(id));
        this.addBEASTObject(stateNode);
        this.addBEASTObject(distribution);
        this.priorDistributions.put(stateNode, distribution);
    }

    /**
     * Adds a given likelihood to the BEAST state.
     */
    public void addLikelihoodDistribution(Distribution distribution, String id) {
        distribution.setID(this.getAvailableID(id));
        this.addBEASTObject(distribution);
        this.likelihoodDistributions.add(distribution);
    }

    /**
     * Adds all given operators to the BEAST state, naming each of them after the given state node.
     */
    public void addOperators(StateNode stateNode, List<Operator> operators) {
        this.addOperators(List.of(stateNode), operators);
    }

    /**
     * Adds all given operators to the BEAST state, naming each of them after the given state nodes.
     */
    public void addOperators(List<StateNode> stateNodes, List<Operator> operators) {
        for (Operator operator : operators) {
            this.addOperator(operator, stateNodes);
        }
    }

    /**
     * Adds a given operator to the BEAST state, naming it after the given state node if it has no
     * ID yet.
     */
    public void addOperator(Operator operator, StateNode stateNode) {
        this.addOperator(operator, List.of(stateNode));
    }

    /**
     * Adds a given operator to the BEAST state, naming it after the given state nodes if it has no
     * ID yet.
     */
    public void addOperator(Operator operator, List<StateNode> stateNodes) {
        // set id
        if (operator.getID() == null) {
            StringBuilder id = new StringBuilder();
            for (StateNode stateNode : stateNodes) {
                id.append(stateNode.getID()).append("_");
            }
            id.append("operator");
            operator.setID(this.getAvailableID(id.toString()));
        }

        this.addBEASTObject(operator);
        this.operators.add(operator);
    }

    /**
     * Sets the sampler of the analysis.
     */
    public void setSamplerSpec(McmcSamplerSpec samplerSpec) {
        this.samplerSpec = samplerSpec;
    }

    /**
     * Returns the sampler of the analysis. This is the default sampler if none has been set.
     */
    public McmcSamplerSpec getSamplerSpec() {
        return this.samplerSpec != null ? this.samplerSpec : new McmcSamplerSpec();
    }

    /**
     * Adds a given screen logger to the BEAST state.
     */
    public void addScreenLoggerSpec(ScreenLoggerSpec<BEASTObject> logger) {
        this.screenLoggerSpecs.add(logger);
    }

    /**
     * Adds a given file logger to the BEAST state.
     */
    public void addFileLoggerSpec(FileLoggerSpec<BEASTObject> logger) {
        this.fileLoggerSpecs.add(logger);
    }

    /**
     * Adds a given tree logger to the BEAST state.
     */
    public void addTreeLoggerSpec(TreeLoggerSpec<Tree> logger) {
        this.treeLoggerSpecs.add(logger);
    }

    /**
     * Adds a tree logger which writes to the default tree file. As soon as several loggers use
     * the default, each of them writes to the file of its tree instead, so that they do not clash.
     */
    public void addTreeLoggerSpecWithDefaultFile(int logEvery, Tree tree) {
        this.defaultFileTreeLoggerIndices.add(this.treeLoggerSpecs.size());
        this.treeLoggerSpecs.add(new TreeLoggerSpec<>(
                logEvery, this.resolveOutputPath(OutputPaths.getTreeFile(this.outputPrefix)), tree));

        int count = this.defaultFileTreeLoggerIndices.size();
        for (int index : this.defaultFileTreeLoggerIndices) {
            TreeLoggerSpec<Tree> spec = this.treeLoggerSpecs.get(index);
            String fileName =
                    OutputPaths.getTreeFile(this.outputPrefix, spec.tree().getID(), count);
            this.treeLoggerSpecs.set(
                    index, new TreeLoggerSpec<>(spec.logEvery(), this.resolveOutputPath(fileName), spec.tree()));
        }
    }

    /**
     * Constructs loggers from the registered logger specs, filling in the default loggers that
     * the specs do not already cover. The loggers are built once and cached, so repeated calls
     * return the same logger instances rather than duplicates.
     */
    public List<beast.base.inference.Logger> buildLoggers(
            CompoundDistribution posterior, CompoundDistribution prior, CompoundDistribution likelihood) {
        if (this.builtLoggers != null) {
            return this.builtLoggers;
        }

        // add missing loggers

        LoggerSelector.addMissingLoggerSpecs(this);

        // build loggers from specs

        List<beast.base.inference.Logger> loggers = new ArrayList<>();

        for (ScreenLoggerSpec<BEASTObject> spec : this.screenLoggerSpecs) {
            loggers.add(LoggerSelector.buildScreenLogger(spec, this, posterior, prior, likelihood));
        }

        for (FileLoggerSpec<BEASTObject> spec : this.fileLoggerSpecs) {
            loggers.add(LoggerSelector.buildFileLogger(spec, this, posterior, prior, likelihood));
        }

        for (TreeLoggerSpec<Tree> spec : this.treeLoggerSpecs) {
            loggers.add(LoggerSelector.buildTreeLogger(spec, this));
        }

        this.builtLoggers = loggers;

        return loggers;
    }

    /**
     * Initialized all BEAST objects that have not yet been registered.
     */
    public void initializeBEASTObjects() {
        for (BEASTObject object : this.beastObjects) {
            this.initBEASTObject(object);
        }

        for (BEASTObject beastObject : this.beastObjects) {
            if (beastObject instanceof StateNodeInitialiser stateNodeInitialiser) {
                stateNodeInitialiser.initStateNodes();
            }
        }
    }
}
