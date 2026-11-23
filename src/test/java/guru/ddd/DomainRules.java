//: guru.ddd.DomainRules.java

package guru.ddd;


import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;


class DomainRules {

    @ArchTest
    public static final ArchRule DOMAIN_MODEL_MUST_NOT_DEPEND_ON_OUTER_LAYERS = noClasses()
            .that()
            .resideInAnyPackage("guru.ddd.*.domain.model..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "guru.ddd.*.application..",
                    "guru.ddd.*.port..")
            .because("the domain model is the core; package-based, so it also covers unannotated "
                    + "and sub-package types that ensureHexagonal skips.");

}
