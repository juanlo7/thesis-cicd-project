package es.umu.fium.pds.flowboard.domain.model.shared;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//Clase base para todos los Aggregate Roots del dominio cuya responsabilidad es gestionar el ciclo
//de vida de los DomainEvents generados por las mutaciones de estado del agregado.

public abstract class AggregateRoot {

    private final List<DomainEvent> domainEvents = new ArrayList<>();

    //Método que se llama en cada al final de cada método que modifique el estado de un agregado
    protected void registerEvent(DomainEvent event) {
        if (event == null) throw new IllegalArgumentException("El evento no puede ser null");
        this.domainEvents.add(event);
    }

    //Tras persistir el agregado, se llama a este método para limpiar los eventos registrados hasta
    //el momento y persistirlos
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = new ArrayList<>(domainEvents);
        domainEvents.clear();
        return Collections.unmodifiableList(events);
    }

    //Devuelve los métodos registrados hasta el momento sin limpiarlos
    public List<DomainEvent> peekDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    //Indica si hay eventos pendientes de registrar
    public boolean hasPendingEvents() {
        return !domainEvents.isEmpty();
    }
}