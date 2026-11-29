# Contributing to pdf-ua-inspector

Thank you for contributing to open-source digital document accessibility (`ISO 14289-1 PDF/UA-1`, `EN 301 549`, `BITV 2.0`, and `WCAG 2.1`)!

## Guidelines

1. **Zero Runtime Dependencies:** Core parsers and validators must remain free of third-party runtime dependencies so public-sector and air-gapped deployments can audit every line directly.
2. **Standards Traceability:** Every new validation rule must cite its exact clause in `ISO 14289-1`, `ISO 32000-1/2`, the **Matterhorn Protocol 1.1**, or `EN 301 549`.
3. **Testing:** Run `node --test` prior to opening a Pull Request to verify deterministic pass/fail behavior across synthetic PDF fixtures.

## License

By contributing, you agree that your contributions will be licensed under the **MIT License**.
