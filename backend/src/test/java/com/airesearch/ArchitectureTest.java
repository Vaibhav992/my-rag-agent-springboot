package com.airesearch;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.airesearch", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule applicationLayerDoesNotDependOnWebLayer = noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..web..");

    @ArchTest
    static final ArchRule domainLayerDoesNotDependOnOuterLayers = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..web..", "..application..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule commonDoesNotDependOnFeatures = classes()
            .that()
            .resideInAPackage("com.airesearch.common..")
            .should()
            .onlyDependOnClassesThat(
                    resideInAPackage("com.airesearch.common..").or(not(resideInAPackage("com.airesearch.."))));

    @ArchTest
    static final ArchRule featuresAreFreeOfCycles =
            slices().matching("com.airesearch.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule dependenciesAreInjectedThroughConstructors = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule loggingGoesThroughTheLogger = NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
}
