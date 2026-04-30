package com.labr.orderservice.arch;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.labr.orderservice",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class HexagonalArchitectureTest {

    // ── Domain isolation ──────────────────────────────────────────────────────

    @ArchTest
    static final ArchRule ordering_domain_must_not_depend_on_application =
            noClasses().that().resideInAPackage("..ordering.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ordering.application..");

    @ArchTest
    static final ArchRule ordering_domain_must_not_depend_on_infrastructure =
            noClasses().that().resideInAPackage("..ordering.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ordering.infrastructure..");

    @ArchTest
    static final ArchRule ordering_domain_must_not_depend_on_api =
            noClasses().that().resideInAPackage("..ordering.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ordering.api..");

    @ArchTest
    static final ArchRule catalog_domain_must_not_depend_on_infrastructure =
            noClasses().that().resideInAPackage("..catalog.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..catalog.infrastructure..");

    @ArchTest
    static final ArchRule catalog_domain_must_not_depend_on_api =
            noClasses().that().resideInAPackage("..catalog.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..catalog.api..");

    // ── Application layer isolation ───────────────────────────────────────────

    @ArchTest
    static final ArchRule application_must_not_depend_on_infrastructure =
            noClasses().that().resideInAPackage("..ordering.application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ordering.infrastructure..");

    @ArchTest
    static final ArchRule application_must_not_depend_on_api =
            noClasses().that().resideInAPackage("..ordering.application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ordering.api..");

    // ── API layer isolation ───────────────────────────────────────────────────

    @ArchTest
    static final ArchRule api_must_not_depend_on_infrastructure =
            noClasses().that().resideInAPackage("..ordering.api..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ordering.infrastructure..");

    // ── Ports must be interfaces ──────────────────────────────────────────────

    @ArchTest
    static final ArchRule inbound_ports_are_interfaces =
            classes().that().resideInAPackage("..application.port.in..")
                    .and().areNotNestedClasses()
                    .should().beInterfaces();

    @ArchTest
    static final ArchRule outbound_ports_are_interfaces =
            classes().that().resideInAPackage("..application.port.out..")
                    .and().areNotNestedClasses()
                    .should().beInterfaces();

    // ── Domain must not use Spring ────────────────────────────────────────────

    @ArchTest
    static final ArchRule ordering_domain_must_not_use_spring =
            noClasses().that().resideInAPackage("..ordering.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("org.springframework..");

    @ArchTest
    static final ArchRule catalog_domain_must_not_use_spring =
            noClasses().that().resideInAPackage("..catalog.domain..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("org.springframework..");

    // ── Cross-context boundary ────────────────────────────────────────────────

    @ArchTest
    static final ArchRule ordering_must_not_depend_on_catalog_application_internals =
            noClasses().that().resideInAPackage("..ordering..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..catalog.application")
                    .because("ordering must depend on catalog's port.in interface, not its concrete service");

}
