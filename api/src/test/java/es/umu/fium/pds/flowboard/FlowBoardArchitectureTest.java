package es.umu.fium.pds.flowboard;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "es.umu.fium.pds.flowboard")
class FlowBoardArchitectureTest {

    /*
     * Regla para detectar que no haya System.out.println dentro del codigo (se excluye el paquete de los test)
     */
    @ArchTest
    static final ArchRule no_system_out = noClasses().that()
            .resideOutsideOfPackage("..test..").should()
            .accessField(System.class, "out");

    /*
     * Regla para detectar que no se dejen exception.printStackTrace()
     */
    @ArchTest
    static final ArchRule no_print_stacktrace =
            noClasses()
                    .should()
                    .callMethod(Throwable.class, "printStackTrace");

    /*
     * En una arquitectura hexagonal los imports solo pueden ser de capas inferiores
     * Si hacemos import de una capa superior estamos rompiendo la arquitectura
     */
    @ArchTest
    static final ArchRule check_hexagonal_architecture = layeredArchitecture()
            .consideringAllDependencies()
            .layer("Domain").definedBy("..domain..")
            .layer("Application").definedBy("..application..")
            .layer("Adapters").definedBy("..adapters..")
            .layer("Config").definedBy("..config..")
            .layer("Main").definedBy("es.umu.fium.pds.flowboard")
            
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Adapters", "Config", "Main")
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Adapters", "Config", "Main")
            .whereLayer("Adapters").mayOnlyBeAccessedByLayers("Config", "Main");
}
