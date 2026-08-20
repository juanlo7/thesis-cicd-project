package es.umu.fium.pds.flowboard;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.RestController;

/**
 * Pruebas de arquitectura.
 *
 * <p>Verifican de forma automatica que el codigo respeta las reglas estructurales del proyecto,
 * algo que de otro modo dependeria de revisiones manuales. Cubren tres familias: las dependencias
 * entre capas, que son el fundamento de la arquitectura hexagonal; las convenciones de
 * nomenclatura, que mantienen la coherencia del codigo; y ciertas buenas practicas de
 * implementacion.
 *
 * <p>Responden ademas al problema que el propio Cockburn anticipo al formular el patron: crear una
 * capa con la promesa de mantener fuera la logica de negocio no sirve de nada si no existe ningun
 * mecanismo que detecte cuando esa promesa deja de cumplirse.
 */
// Solo codigo de produccion: las reglas describen la estructura de la aplicacion, y las clases
// de prueba siguen convenciones propias (dobles, controladores de mentira, sufijo Test). La
// version anterior intentaba excluirlas con resideOutsideOfPackage("..test.."), que no excluia
// nada porque no existe ningun paquete llamado `test`.
@AnalyzeClasses(
        packages = "es.umu.fium.pds.flowboard",
        importOptions = ImportOption.DoNotIncludeTests.class)
class FlowBoardArchitectureTest {

    // =================================================================================
    // 1. Dependencias entre capas
    // =================================================================================

    /**
     * En una arquitectura hexagonal las dependencias solo pueden apuntar hacia el interior.
     * Depender de una capa mas externa rompe la arquitectura.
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

    /**
     * El dominio debe permanecer libre de tecnologia: es lo que permite verificarlo con pruebas
     * unitarias sin levantar infraestructura, y lo que evita que quede atado a un framework.
     *
     * <p>Excepcion consciente: {@code org.springframework.data.domain} (Page y Pageable) aparece en
     * los puertos {@code HistoryService} y {@code GlobalHistoryRepository}. Corregirlo obligaria a
     * definir un tipo de paginacion propio del dominio y a modificar dos puertos, lo que queda
     * fuera del alcance actual. Queda documentado aqui como deuda conocida en lugar de silenciado.
     */
    @ArchTest
    static final ArchRule domain_is_free_of_framework_dependencies = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "org.springframework.web..",
                    "org.springframework.stereotype..",
                    "org.springframework.context..",
                    "org.springframework.beans..",
                    "org.springframework.security..",
                    "com.fasterxml.jackson..")
            .because("el modelo de negocio debe poder verificarse y evolucionar sin depender de "
                    + "la tecnologia que lo rodea");

    /** La persistencia no puede filtrarse fuera de su adaptador. */
    @ArchTest
    static final ArchRule jpa_stays_inside_its_adapter = noClasses()
            .that().resideOutsideOfPackage("..adapters.jpa..")
            .should().dependOnClassesThat().resideInAPackage("jakarta.persistence..")
            .because("las entidades y anotaciones de JPA son un detalle del adaptador de persistencia");

    // =================================================================================
    // 2. Convenciones de nomenclatura
    // =================================================================================

    @ArchTest
    static final ArchRule rest_controllers_are_named_endpoint = classes()
            .that().areAnnotatedWith(RestController.class)
            .should().haveSimpleNameEndingWith("Endpoint")
            .andShould().resideInAPackage("..adapters.rest..");

    @ArchTest
    static final ArchRule jpa_entities_are_named_entity = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().haveSimpleNameEndingWith("Entity")
            .andShould().resideInAPackage("..adapters.jpa.entity..");

    @ArchTest
    static final ArchRule spring_data_repositories_are_named_jpa_repository = classes()
            .that().areAssignableTo(JpaRepository.class)
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith("JpaRepository")
            .andShould().resideInAPackage("..adapters.jpa.repository..");

    /** Los adaptadores de salida que implementan un puerto de persistencia llevan sufijo Impl. */
    @ArchTest
    static final ArchRule persistence_adapters_are_named_impl = classes()
            .that().resideInAPackage("es.umu.fium.pds.flowboard.adapters.jpa")
            .and().areNotInterfaces()
            .should().haveSimpleNameEndingWith("RepositoryImpl");

    @ArchTest
    static final ArchRule use_cases_are_named_service_impl = classes()
            .that().resideInAPackage("..application.usecases..")
            .should().haveSimpleNameEndingWith("ServiceImpl");

    @ArchTest
    static final ArchRule commands_are_named_command = classes()
            .that().resideInAPackage("..ports.input..commands..")
            .should().haveSimpleNameEndingWith("Command")
            .andShould().beRecords()
            .because("un comando es un dato inmutable de entrada a un caso de uso");

    @ArchTest
    static final ArchRule domain_exceptions_are_named_exception = classes()
            .that().resideInAPackage("..domain.exceptions..")
            .should().haveSimpleNameEndingWith("Exception")
            .andShould().beAssignableTo(RuntimeException.class);

    // =================================================================================
    // 3. Buenas practicas de implementacion
    // =================================================================================

    /** La traza de un programa va al registro, no a la salida estandar. */
    @ArchTest
    static final ArchRule no_system_out = noClasses()
            .should().accessField(System.class, "out")
            .because("la traza debe emitirse por el registro de la aplicacion, no por consola");

    /** Una excepcion impresa y no gestionada es un fallo que nadie ve. */
    @ArchTest
    static final ArchRule no_print_stacktrace = noClasses()
            .should().callMethod(Throwable.class, "printStackTrace")
            .because("una excepcion debe registrarse o propagarse, nunca imprimirse y olvidarse");

    /** Los ciclos entre paquetes impiden razonar sobre las dependencias y probar por partes. */
    @ArchTest
    static final ArchRule no_package_cycles = slices()
            .matching("es.umu.fium.pds.flowboard.(*)..")
            .should().beFreeOfCycles();
}
