package es.umu.fium.pds.flowboard;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.metrics.ArchitectureMetrics;
import com.tngtech.archunit.library.metrics.ComponentDependencyMetrics;
import com.tngtech.archunit.library.metrics.MetricsComponents;
import jakarta.persistence.Entity;
import jakarta.annotation.Resource;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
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

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(FlowBoardArchitectureTest.class);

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
            .andShould().resideInAPackage("..adapters.rest..")
            .because("un controlador es un adaptador de entrada, y su nombre debe decirlo");

    @ArchTest
    static final ArchRule jpa_entities_are_named_entity = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().haveSimpleNameEndingWith("Entity")
            .andShould().resideInAPackage("..adapters.jpa.entity..")
            .because("una entidad JPA no es un objeto de dominio y no debe confundirse con el");

    @ArchTest
    static final ArchRule spring_data_repositories_are_named_jpa_repository = classes()
            .that().areAssignableTo(JpaRepository.class)
            .and().areInterfaces()
            .should().haveSimpleNameEndingWith("JpaRepository")
            .andShould().resideInAPackage("..adapters.jpa.repository..")
            .because("hay que distinguir el repositorio de Spring Data del puerto de salida que implementa");

    /** Los adaptadores de salida que implementan un puerto de persistencia llevan sufijo Impl. */
    @ArchTest
    static final ArchRule persistence_adapters_are_named_impl = classes()
            .that().resideInAPackage("es.umu.fium.pds.flowboard.adapters.jpa")
            .and().areNotInterfaces()
            .should().haveSimpleNameEndingWith("RepositoryImpl")
            .because("el sufijo distingue el adaptador del puerto de dominio al que da servicio");

    @ArchTest
    static final ArchRule use_cases_are_named_service_impl = classes()
            .that().resideInAPackage("..application.usecases..")
            .should().haveSimpleNameEndingWith("ServiceImpl")
            .because("un caso de uso implementa un puerto de entrada y su nombre debe reflejarlo");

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
            .andShould().beAssignableTo(RuntimeException.class)
            .because("una excepcion de dominio no debe obligar al llamante a declararla");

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
            .should().beFreeOfCycles()
            .because("un ciclo entre paquetes impide razonar sobre las dependencias y probar por partes");

    /**
     * Las dependencias entran por el constructor, no por reflexion sobre campos. Un constructor
     * hace explicito de que depende la clase, permite declararlas {@code final} y --lo que importa
     * aqui-- permite construirla en una prueba sin levantar ningun contenedor. Cubre {@code
     * @Autowired}, {@code @Inject} y {@code @Resource} sobre campos.
     *
     * <p>No cubre {@code @Value}, y es deliberado: la regla que ArchUnit trae de serie
     * ({@code NO_CLASSES_SHOULD_USE_FIELD_INJECTION}) tambien lo marca, pero un valor de
     * configuracion --la clave de firma, la caducidad de un token-- no es un colaborador del que la
     * clase dependa, sino un dato que le llega del entorno. Meterlos en el mismo saco convertiria la
     * regla en ruido. Queda anotado que pasar esos {@code @Value} al constructor haria ademas
     * instanciable {@code JwtServiceImpl} en una prueba, que hoy no lo es.
     */
    @ArchTest
    static final ArchRule no_field_injection = noFields()
            .should().beAnnotatedWith(Autowired.class)
            .orShould().beAnnotatedWith(Inject.class)
            .orShould().beAnnotatedWith(Resource.class)
            .because("la inyeccion por constructor hace explicitas las dependencias y permite "
                    + "instanciar la clase en una prueba sin contenedor");

    /**
     * Cualquier cuerpo de peticion que entra por la API tiene que estar validado.
     *
     * ArchUnit no trae una regla para esto, asi que se escribe la condicion: para cada metodo
     * publico de un controlador, si alguno de sus parametros lleva {@code @RequestBody}, ese
     * parametro debe llevar {@code @Valid} o {@code @Validated}, o bien la clase entera debe estar
     * anotada con {@code @Validated}.
     *
     * <p>Merece la pena decir que esta regla <strong>fallo al escribirse</strong>: BoardEndpoint
     * llevaba {@code @Validated} a nivel de clase, pero AuthEndpoint no llevaba nada, de modo que
     * los tres cuerpos de peticion de registro, validacion e inicio de sesion entraban sin pasar
     * por ninguna comprobacion. Se corrigio el codigo, no la regla.
     */
    private static final ArchCondition<JavaMethod> VALIDA_SU_CUERPO_DE_PETICION =
            new ArchCondition<>("validar los parametros anotados con @RequestBody") {
                @Override
                public void check(JavaMethod metodo, ConditionEvents eventos) {
                    for (JavaParameter parametro : metodo.getParameters()) {
                        if (!parametro.isAnnotatedWith(RequestBody.class)) continue;

                        boolean validado = parametro.isAnnotatedWith(Valid.class)
                                || parametro.isAnnotatedWith(Validated.class)
                                || metodo.getOwner().isAnnotatedWith(Validated.class);

                        if (!validado) {
                            eventos.add(SimpleConditionEvent.violated(metodo, String.format(
                                    "%s recibe un @RequestBody sin validar", metodo.getFullName())));
                        }
                    }
                }
            };

    @ArchTest
    static final ArchRule rest_input_is_validated = methods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
            .and().arePublic()
            .should(VALIDA_SU_CUERPO_DE_PETICION)
            .because("un cuerpo de peticion sin validar llega al dominio tal como lo mando el cliente");

    // =================================================================================
    // 4. Metricas de la arquitectura
    // =================================================================================

    private static final String DOMINIO = "es.umu.fium.pds.flowboard.domain";
    private static final String APLICACION = "es.umu.fium.pds.flowboard.application";
    private static final String ADAPTADORES = "es.umu.fium.pds.flowboard.adapters";

    /**
     * Imprime el acoplamiento de cada capa en la traza de la construccion.
     *
     * No falla nunca a proposito: no hay un valor "correcto" universal para estas metricas, y poner
     * un umbral inventado seria justo lo que este proyecto evita en el resto. Lo que aporta es
     * poder observar la evolucion, y una lectura concreta: en una arquitectura hexagonal el dominio
     * debe salir <strong>estable</strong> --inestabilidad cercana a 0, porque muchos dependen de el
     * y el no depende de nadie-- y los adaptadores, <strong>inestables</strong>. Si algun dia se
     * invierte, la arquitectura se ha dado la vuelta aunque las reglas de capas sigan en verde.
     */
    @ArchTest
    static void metricas_de_acoplamiento_por_capa(JavaClasses clases) {
        List<JavaPackage> paquetes = List.of(
                clases.getPackage(DOMINIO), clases.getPackage(APLICACION), clases.getPackage(ADAPTADORES));
        ComponentDependencyMetrics metricas = ArchitectureMetrics.componentDependencyMetrics(
                MetricsComponents.fromPackages(paquetes));

        String separador = "+" + "-".repeat(14) + "+" + "-".repeat(6) + "+" + "-".repeat(6)
                + "+" + "-".repeat(7) + "+" + "-".repeat(7) + "+";
        StringBuilder tabla = new StringBuilder("\n").append(separador).append("\n");
        tabla.append(String.format("| %-12s | %-4s | %-4s | %-5s | %-5s |%n",
                "Capa", "Ca", "Ce", "A", "I"));
        tabla.append(separador).append("\n");

        for (String paquete : List.of(DOMINIO, APLICACION, ADAPTADORES)) {
            tabla.append(String.format("| %-12s | %-4d | %-4d | %5.2f | %5.2f |%n",
                    paquete.substring(paquete.lastIndexOf('.') + 1),
                    metricas.getAfferentCoupling(paquete),
                    metricas.getEfferentCoupling(paquete),
                    metricas.getAbstractness(paquete),
                    metricas.getInstability(paquete)));
        }
        tabla.append(separador).append("\n")
                .append("  Ca = cuantos dependen de esta capa\n")
                .append("  Ce = de cuantos depende esta capa\n")
                .append("  A  = proporcion de tipos abstractos (0 = solo implementaciones)\n")
                .append("  I  = inestabilidad, Ce/(Ca+Ce) (0 = estable, 1 = inestable)\n");

        LOG.info(tabla.toString());

        // Lo unico que se exige: que el dominio sea mas estable que los adaptadores. Es la forma
        // numerica de decir que las dependencias apuntan hacia dentro.
        assertTrue(metricas.getInstability(DOMINIO) <= metricas.getInstability(ADAPTADORES),
                "El dominio deberia ser mas estable que los adaptadores; si no lo es, las "
                        + "dependencias han dejado de apuntar hacia dentro");
    }

    /**
     * Vigila el tamano de las clases. El umbral esta puesto <strong>en el valor medido</strong> y no
     * en uno de manual, y eso merece explicacion: Board tiene 48 metodos publicos y BoardServiceImpl
     * 40, muy por encima de las 20 que suele recomendarse. Bajar el umbral haria fallar la
     * construccion desde el primer dia sin decir nada sobre si algo ha empeorado, que es lo unico
     * que un reten puede vigilar. Queda como deuda conocida y medida: lo que impide es que crezca.
     */
    @ArchTest
    static void ninguna_clase_deberia_crecer_por_encima_de_lo_medido(JavaClasses clases) {
        int umbral = 48;

        List<String> excedidas = clases.stream()
                .filter(clase -> !clase.isInterface() && !clase.isEnum() && !clase.isRecord())
                .filter(clase -> !clase.getSimpleName().endsWith("Entity")
                        && !clase.getSimpleName().endsWith("DTO"))
                .filter(clase -> metodosPublicos(clase) > umbral)
                .map(clase -> String.format("%s (%d metodos publicos)",
                        clase.getSimpleName(), metodosPublicos(clase)))
                .toList();

        assertTrue(excedidas.isEmpty(), String.format(
                "Clases por encima de %d metodos publicos, que es el maximo medido hoy: %s",
                umbral, String.join(", ", excedidas)));
    }

    private static long metodosPublicos(JavaClass clase) {
        return clase.getMethods().stream()
                .filter(metodo -> metodo.getModifiers().toString().contains("PUBLIC"))
                .count();
    }
}
