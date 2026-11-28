package com.airesearch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Service;

@AnalyzeClasses(packages = "com.airesearch", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule entryPointsGoThroughServices = noClasses()
            .that()
            .resideInAnyPackage("com.airesearch.controller..", "com.airesearch.listener..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.airesearch.repository..");

    @ArchTest
    static final ArchRule servicesDoNotKnowTheirCallers = noClasses()
            .that()
            .resideInAPackage("com.airesearch.service..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.airesearch.controller..", "com.airesearch.listener..", "com.airesearch.security..");

    @ArchTest
    static final ArchRule serviceImplementationsAreUsedOnlyThroughTheirInterfaces = noClasses()
            .that()
            .resideOutsideOfPackage("com.airesearch.service.impl..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.airesearch.service.impl..");

    @ArchTest
    static final ArchRule theServicePackageHoldsOnlyContracts = classes()
            .that()
            .resideInAPackage("com.airesearch.service")
            .should()
            .beInterfaces();

    @ArchTest
    static final ArchRule serviceClassesAreNamedAsImplementations = classes()
            .that()
            .areAnnotatedWith(Service.class)
            .should()
            .resideInAPackage("com.airesearch.service.impl")
            .andShould()
            .haveSimpleNameEndingWith("Impl");

    @ArchTest
    static final ArchRule repositoriesDoNotDependOnUpperLayers = noClasses()
            .that()
            .resideInAPackage("com.airesearch.repository..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("com.airesearch.controller..", "com.airesearch.service..");

    @ArchTest
    static final ArchRule packagesAreFreeOfCycles = slices().matching("com.airesearch.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule dependenciesAreInjectedThroughConstructors = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule loggingGoesThroughTheLogger = NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
}
