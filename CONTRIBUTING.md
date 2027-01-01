# Contributing to PhyloSpec

Thank you for your interest in contributing to PhyloSpec! This document provides guidelines and instructions for contributing to the project.

## Code of Conduct

By participating in this project, you agree to abide by our Code of Conduct. Please be respectful and considerate of others.

## Ways to Contribute

There are several ways you can contribute to PhyloSpec:

1. **Specification Improvements**: Suggest changes or additions to the specification
2. **Documentation**: Improve existing documentation or add new examples
3. **Bug Reports**: Report issues with the specification or examples
4. **Implementation Adapters**: Develop adapters for new languages or platforms
5. **Validation Tools**: Create tools to validate compliance with the specification

## Proposing Changes to the Specification

The PhyloSpec specification is the core of the project. Changes to the specification should be carefully considered and follow these steps:

1. **Open an Issue**: First, open an issue to discuss the proposed change
2. **Specification Change Proposal (SCP)**: For significant changes, prepare a formal SCP document:
   - Description of the change
   - Rationale and use cases
   - Impact on existing implementations
   - Proposed specification text

3. **Community Review**: The proposal will be reviewed by the community
4. **Implementation**: Once approved, update the specification documents and schema

## Pull Request Process

1. Fork the repository
2. Create a new branch for your changes
3. Make your changes, following the guidelines below
4. Submit a pull request

### Pull Request Guidelines

- Follow the existing style and formatting
- Update all relevant documentation
- Include tests if applicable
- Reference any related issues
- Describe your changes in detail

## Building and Testing

You need Java 25 and Maven. Run the commands from the repository root.

- Core and BEAST 3: `mvn -pl core/java,integrations/beast3/java -am test`
- BEAST X: its tests need the BEAST X jar and the native BEAGLE library. See the
  [BEAST X README](integrations/beastx/README.md) for the setup and the test command.
- Formatting: `sh scripts/format.sh` (see [Code Formatting](README.md#code-formatting)).
- Core component library: edit `core/java/src/main/resources/phylospec-core-component-library.json` only.
  The website and the template GUI each keep a copy, written by `sh scripts/sync-component-library.sh`;
  the pull request checks fail when a copy differs.

Limitations that are already known are listed in [docs/known-issues.md](docs/known-issues.md).

## Documentation Standards

When contributing to documentation:

- Use clear, concise language
- Follow Markdown best practices
- Keep examples simple and focused
- Maintain consistent formatting
- Ensure accuracy and completeness

## Schema Updates

When modifying schema files:

- Validate schema files against the JSON Schema standard
- Ensure backward compatibility when possible
- Update version numbers according to semantic versioning
- Update all affected examples and documentation

## Versioning Policy

PhyloSpec follows [Semantic Versioning](https://semver.org/):

- MAJOR version for incompatible changes to the specification
- MINOR version for backward-compatible additions
- PATCH version for clarifications and documentation improvements

## Review Process

All contributions will be reviewed by project maintainers. The review process includes:

1. Checking for adherence to the contribution guidelines
2. Validating technical accuracy
3. Ensuring documentation is complete
4. Verifying backward compatibility (when applicable)

## Getting Help

If you need help with your contribution, you can:

- Open an issue with questions
- Join the community discussions
- Contact the project maintainers

Thank you for contributing to PhyloSpec!
