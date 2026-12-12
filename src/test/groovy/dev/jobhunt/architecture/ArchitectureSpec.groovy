package dev.jobhunt.architecture

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.ArchRule
import org.springframework.web.bind.annotation.RestController
import spock.lang.Shared
import spock.lang.Specification

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices

/**
 * Executable architecture (ADR-001). These rules are the team's guardrails:
 * a PR from an agent that breaks them does not pass CI. Change a rule only together with an ADR.
 */
class ArchitectureSpec extends Specification {

    @Shared
    JavaClasses productionClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages('dev.jobhunt')

    /** Spring classes other than the ones the application layer is allowed to use (ADR-001). */
    static final DescribedPredicate<JavaClass> SPRING_EXCEPT_SERVICE_AND_TRANSACTIONAL =
            new DescribedPredicate<JavaClass>('Spring classes other than @Service / @Transactional') {
                @Override
                boolean test(JavaClass javaClass) {
                    def pkg = javaClass.packageName
                    pkg.startsWith('org.springframework') &&
                            !pkg.startsWith('org.springframework.stereotype') &&
                            !pkg.startsWith('org.springframework.transaction.annotation')
                }
            }

    static final List<ArchRule> RULES = [
            noClasses().that().resideInAPackage('..domain..')
                    .should().dependOnClassesThat().resideInAnyPackage(
                    'org.springframework..', 'jakarta.persistence..', 'jakarta.validation..', 'org.hibernate..')
                    .because('the domain model is plain Java (ADR-001)'),

            noClasses().that().resideInAPackage('..domain..')
                    .should().dependOnClassesThat().resideInAnyPackage('..application..', '..adapter..')
                    .because('dependencies point inwards: adapter -> application -> domain'),

            noClasses().that().resideInAPackage('..application..')
                    .should().dependOnClassesThat().resideInAPackage('..adapter..')
                    .because('the application talks to the outside world only through ports'),

            noClasses().that().resideInAPackage('..application..')
                    .should().dependOnClassesThat(SPRING_EXCEPT_SERVICE_AND_TRANSACTIONAL)
                    .because('application layer may use only @Service and @Transactional (ADR-001)'),

            noClasses().that().resideInAPackage('..adapter.in..')
                    .should().dependOnClassesThat().resideInAPackage('..adapter.out..')
                    .because('a controller goes through a use case, never straight to persistence'),

            classes().that().areAnnotatedWith(RestController)
                    .should().resideInAPackage('..adapter.in.web..'),

            noClasses().that().resideInAPackage('dev.jobhunt.shared..')
                    .should().dependOnClassesThat().resideInAnyPackage(
                    'dev.jobhunt.profile..', 'dev.jobhunt.offers..', 'dev.jobhunt.alerts..', 'dev.jobhunt.tracker..')
                    .because('shared holds only cross-cutting technical code and must not depend on any module'),

            slices().matching('dev.jobhunt.(*)..')
                    .should().notDependOnEachOther()
                    .because('modules communicate only via a published API or events - ' +
                            'relax this rule only with an ADR that introduces the module API'),
    ]

    def "architecture: #rule.description"() {
        when:
        rule.check(productionClasses)

        then:
        noExceptionThrown()

        where:
        rule << RULES
    }
}
